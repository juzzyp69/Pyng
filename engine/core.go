// Package core is the messaging engine behind Pyng. It links to Google Messages
// the same way Messages for Web does, and exposes a small API that the Android
// app calls through gomobile. Everything crossing the boundary is a string,
// number, bool or JSON, so the generated Java/Kotlin bindings stay simple.
package core

import (
	"context"
	"crypto/aes"
	"crypto/cipher"
	"crypto/rand"
	"encoding/base64"
	"encoding/json"
	"errors"
	"fmt"
	"net/http"
	"os"
	"path/filepath"
	"runtime/debug"
	"sync"
	"sync/atomic"
	"time"

	"github.com/rs/zerolog"
	"go.mau.fi/util/exhttp"

	"go.mau.fi/mautrix-gmessages/pkg/libgm"
	"go.mau.fi/mautrix-gmessages/pkg/libgm/events"
	"go.mau.fi/mautrix-gmessages/pkg/libgm/gmproto"
)

// Listener receives everything that happens asynchronously. kind is a short
// event name and payload is a JSON object (or an empty object).
type Listener interface {
	OnEvent(kind string, payload string)
}

// Messenger owns one paired Google Messages session.
type Messenger struct {
	dir      string
	listener Listener
	log      zerolog.Logger
	logFile  *os.File

	mu        sync.Mutex
	connectMu sync.Mutex
	auth      *libgm.AuthData
	client    *libgm.Client
	convs     map[string]*gmproto.Conversation
	forceRCS  map[string]bool // RCS chats the app wants kept on RCS (see SetForceRCS)
	sims      []*gmproto.SIMCard
	pairing   context.CancelFunc

	// Keeping Pyng the active session with Google Messages on the phone.
	fg         atomic.Bool  // the app is on screen
	lastActive atomic.Int64 // when the phone last said this session is the active one (unix ms)
	nudging    atomic.Bool
	heard      atomic.Int64 // when anything last arrived from the phone (unix ms)

	// The key the saved session is sealed with (kept by the phone's secure hardware on the app's side).
	key []byte
	// When we last asked Google whether the linked phone is still on the account (unix ms).
	phoneChecked atomic.Int64
}

// NewMessenger creates the engine. dataDir is a private app folder where the
// session and a rolling debug log are kept.
func NewMessenger(dataDir string, listener Listener) *Messenger {
	return NewSecureMessenger(dataDir, "", listener)
}

// NewSecureMessenger is NewMessenger with a key (base64, 32 bytes) that the saved session is sealed
// with, so a copy of the app's files alone can't be used to read your texts. An older, unsealed
// session is read once and sealed. With no key it works as before.
func NewSecureMessenger(dataDir string, keyB64 string, listener Listener) *Messenger {
	_ = os.MkdirAll(dataDir, 0o700)
	m := &Messenger{dir: dataDir, listener: listener, convs: map[string]*gmproto.Conversation{}}
	if k, err := base64.StdEncoding.DecodeString(keyB64); err == nil && len(k) == 32 {
		m.key = k
	}
	inlineDir = m.cacheDir("media")
	logPath := filepath.Join(dataDir, "engine.log")
	if st, err := os.Stat(logPath); err == nil && st.Size() > 2<<20 {
		_ = os.Rename(logPath, logPath+".old")
	}
	if f, err := os.OpenFile(logPath, os.O_CREATE|os.O_APPEND|os.O_WRONLY, 0o600); err == nil {
		m.logFile = f
		m.log = zerolog.New(f).With().Timestamp().Logger().Level(zerolog.InfoLevel)
	} else {
		m.log = zerolog.Nop()
	}
	probeLog = m.log.With().Str("component", "voice-probe").Logger()
	// Fatal Go crashes (which would otherwise only reach logcat) are written to
	// crash.txt. A crash from the previous run is kept as crash-last.txt.
	crashPath := filepath.Join(dataDir, "crash.txt")
	if st, err := os.Stat(crashPath); err == nil && st.Size() > 0 {
		_ = os.Rename(crashPath, filepath.Join(dataDir, "crash-last.txt"))
	}
	if f, err := os.OpenFile(crashPath, os.O_CREATE|os.O_TRUNC|os.O_WRONLY, 0o600); err == nil {
		_ = debug.SetCrashOutput(f, debug.CrashOptions{})
		_ = f.Close()
	}
	m.auth = m.loadSession()
	m.log.Info().Bool("paired", m.auth != nil).Bool("sealed", m.key != nil).Msg("Engine started")
	if m.auth != nil && m.key != nil {
		if _, err := os.Stat(m.sessionPath()); err == nil {
			// Seal an older plain session now.
			m.saveSession()
		}
	}
	return m
}

// LastCrash returns the report of a crash from the previous run, if any.
func (m *Messenger) LastCrash() string {
	data, err := os.ReadFile(filepath.Join(m.dir, "crash-last.txt"))
	if err != nil {
		return ""
	}
	return string(data)
}

// ClearCrash forgets the previous crash report.
func (m *Messenger) ClearCrash() {
	_ = os.Remove(filepath.Join(m.dir, "crash-last.txt"))
}

// guard turns a panic inside an exported call into an error instead of a crash.
func (m *Messenger) guard(name string, err *error) {
	if r := recover(); r != nil {
		m.log.Error().Any("panic", r).Str("call", name).Bytes("stack", debug.Stack()).Msg("Recovered panic")
		if err != nil {
			*err = fmt.Errorf("internal error in %s: %v", name, r)
		}
	}
}

// ---------- session storage ----------

func (m *Messenger) sessionPath() string { return filepath.Join(m.dir, "session.json") }
func (m *Messenger) sealedPath() string  { return filepath.Join(m.dir, "session.sealed") }

func (m *Messenger) seal(plain []byte) ([]byte, error) {
	block, err := aes.NewCipher(m.key)
	if err != nil {
		return nil, err
	}
	gcm, err := cipher.NewGCM(block)
	if err != nil {
		return nil, err
	}
	nonce := make([]byte, gcm.NonceSize())
	if _, err = rand.Read(nonce); err != nil {
		return nil, err
	}
	return gcm.Seal(nonce, nonce, plain, []byte("pyng-session")), nil
}

func (m *Messenger) open(sealed []byte) ([]byte, error) {
	block, err := aes.NewCipher(m.key)
	if err != nil {
		return nil, err
	}
	gcm, err := cipher.NewGCM(block)
	if err != nil {
		return nil, err
	}
	if len(sealed) < gcm.NonceSize() {
		return nil, errors.New("sealed session is too short")
	}
	return gcm.Open(nil, sealed[:gcm.NonceSize()], sealed[gcm.NonceSize():], []byte("pyng-session"))
}

func (m *Messenger) loadSession() *libgm.AuthData {
	var data []byte
	var err error
	if m.key != nil {
		if sealed, rerr := os.ReadFile(m.sealedPath()); rerr == nil {
			if data, err = m.open(sealed); err != nil {
				m.log.Err(err).Msg("Saved session couldn't be unsealed")
				data = nil
			}
		}
	}
	if data == nil {
		// An older plain session (or no key on this phone).
		if data, err = os.ReadFile(m.sessionPath()); err != nil {
			return nil
		}
	}
	ad := libgm.NewAuthData()
	if err = json.Unmarshal(data, ad); err != nil {
		m.log.Err(err).Msg("Saved session is unreadable")
		return nil
	}
	return ad
}

func (m *Messenger) saveSession() {
	m.mu.Lock()
	ad := m.auth
	m.mu.Unlock()
	if ad == nil {
		return
	}
	data, err := json.Marshal(ad)
	if err != nil {
		m.log.Err(err).Msg("Failed to encode session")
		return
	}
	path := m.sessionPath()
	if m.key != nil {
		sealed, serr := m.seal(data)
		if serr != nil {
			m.log.Err(serr).Msg("Failed to seal session; keeping it plain")
		} else {
			data, path = sealed, m.sealedPath()
		}
	}
	tmp := path + ".tmp"
	if err = os.WriteFile(tmp, data, 0o600); err == nil {
		err = os.Rename(tmp, path)
	}
	if err != nil {
		m.log.Err(err).Msg("Failed to save session")
		return
	}
	if path == m.sealedPath() {
		// Sealed safely: the plain copy goes.
		_ = os.Remove(m.sessionPath())
	}
}

// IsPaired reports whether a usable session is stored on this device.
func (m *Messenger) IsPaired() bool {
	m.mu.Lock()
	defer m.mu.Unlock()
	return m.auth != nil && m.auth.Mobile != nil && len(m.auth.TachyonAuthToken) > 0
}

// IsConnected reports whether the live connection is up.
func (m *Messenger) IsConnected() bool {
	m.mu.Lock()
	defer m.mu.Unlock()
	return m.client != nil && m.client.IsConnected()
}

// ---------- client lifecycle ----------

// clientSettings is the usual HTTP setup plus a health check on each connection to Google. When the
// phone's network drops for a moment (Wi-Fi to mobile, a weak signal), the old connection can go dead
// without closing; every request then waits on it and times out, though the request may already have
// reached Google. A ping after a few quiet seconds finds a dead connection and drops it, so the next
// request opens a fresh one instead of piling up behind it.
func clientSettings() exhttp.ClientSettings {
	cs := exhttp.SensibleClientSettings
	cs.TransportOverride = func(cs exhttp.ClientSettings) http.RoundTripper {
		t := cs.Configure(&http.Transport{})
		t.HTTP2 = &http.HTTP2Config{
			SendPingTimeout: 8 * time.Second,
			PingTimeout:     5 * time.Second,
		}
		return t
	}
	return cs
}

func (m *Messenger) newClient(ad *libgm.AuthData) *libgm.Client {
	cli := libgm.NewClient(ad, nil, m.log.With().Str("component", "libgm").Logger(), clientSettings())
	cli.SetEventHandler(m.handleEvent)
	return cli
}

// Start connects using the stored session. Safe to call repeatedly.
func (m *Messenger) Start() (err error) {
	defer m.guard("Start", &err)
	m.connectMu.Lock()
	defer m.connectMu.Unlock()
	if !m.IsPaired() {
		return errors.New("not paired")
	}
	m.mu.Lock()
	if m.client == nil {
		m.client = m.newClient(m.auth)
	}
	cli := m.client
	m.mu.Unlock()
	if cli.IsConnected() {
		if m.fg.Load() {
			go m.nudge("opened while connected")
		}
		return nil
	}
	m.emit("connection", map[string]any{"state": "connecting"})
	m.log.Info().Msg("Connecting")
	if err := cli.Connect(context.Background()); err != nil {
		m.log.Err(err).Msg("Connect failed")
		m.emit("connection", map[string]any{"state": "error", "error": err.Error()})
		return err
	}
	m.saveSession()
	return nil
}

// Stop drops the live connection but keeps the pairing.
func (m *Messenger) Stop() {
	m.mu.Lock()
	cli := m.client
	m.mu.Unlock()
	if cli != nil {
		cli.Disconnect()
	}
}

// ---------- pairing ----------

// StartGooglePairing begins pairing with a Google account. cookiesJSON is a
// JSON object of cookie name to value taken from a signed-in session at
// messages.google.com. It returns the emoji the person must tap in Google
// Messages; the result arrives later as a "paired" or "pair_error" event.
func (m *Messenger) StartGooglePairing(cookiesJSON string) (emoji string, err error) {
	defer m.guard("StartGooglePairing", &err)
	cookies := map[string]string{}
	if err = json.Unmarshal([]byte(cookiesJSON), &cookies); err != nil {
		return "", fmt.Errorf("bad cookies: %w", err)
	}
	for _, k := range []string{"SID", "HSID", "SSID", "APISID", "SAPISID", "OSID"} {
		if cookies[k] == "" {
			return "", fmt.Errorf("missing sign-in cookie %s", k)
		}
	}
	m.cancelPairing()
	m.log.Info().Int("cookies", len(cookies)).Msg("Starting Google account pairing")
	ad := libgm.NewAuthData()
	ad.SetCookies(cookies)
	var (
		cli      *libgm.Client
		sess     *libgm.PairingSession
		bgCtx    context.Context
		bgCancel context.CancelFunc
	)
	// An account that has used Google Messages on more than one phone lists all of them. If the
	// newest one doesn't answer, try the next, the way the Google Messages bridge lets you retry.
	// A phone that's asleep often misses the first knock but wakes for the next, so a plain
	// "didn't answer" is retried too.
	for attempt := 0; attempt < 4; attempt++ {
		cli = m.newClient(ad)
		cli.GaiaHackyDeviceSwitcher = attempt
		ctx, cancel := context.WithTimeout(context.Background(), 35*time.Second)
		if err = cli.FetchConfig(ctx); err != nil {
			cancel()
			m.log.Err(err).Msg("FetchConfig failed")
			return "", fmt.Errorf("could not reach Google Messages: %w", err)
		}
		bgCtx, bgCancel = context.WithCancel(context.Background())
		emoji, sess, err = cli.StartGaiaPairing(ctx, bgCtx)
		cancel()
		if err == nil {
			break
		}
		m.log.Err(err).Int("attempt", attempt).Msg("StartGaiaPairing failed")
		bgCancel()
		cli.Disconnect()
		if !errors.Is(err, libgm.ErrPairingInitTimeout) || attempt == 3 {
			return "", friendlyPairError(err)
		}
		if errors.Is(err, libgm.ErrHadMultipleDevices) {
			m.log.Info().Msg("Trying the next phone listed on this Google account")
		} else {
			m.log.Info().Int("attempt", attempt+1).Msg("Phone didn't answer, knocking again")
		}
		m.emit("pair_retry", map[string]any{"attempt": attempt + 1})
	}
	m.mu.Lock()
	m.pairing = bgCancel
	m.mu.Unlock()

	m.log.Info().Str("emoji", emoji).Msg("Waiting for emoji confirmation")
	go func() {
		defer m.guard("FinishGaiaPairing", nil)
		phoneID, err := cli.FinishGaiaPairing(bgCtx, sess)
		bgCancel()
		if err != nil {
			m.log.Err(err).Msg("FinishGaiaPairing failed")
			cli.Disconnect()
			m.emit("pair_error", map[string]any{"error": friendlyPairError(err).Error()})
			return
		}
		m.log.Info().Str("phone", phoneID).Msg("Paired")
		// Reconnect with the new keys before anything else uses the client.
		m.connectMu.Lock()
		m.mu.Lock()
		old := m.client
		m.client = cli
		m.auth = ad
		m.mu.Unlock()
		if old != nil && old != cli {
			old.Disconnect()
		}
		m.saveSession()
		if err := cli.Reconnect(context.Background()); err != nil {
			m.log.Err(err).Msg("Reconnect after pairing failed")
		}
		m.connectMu.Unlock()
		m.emit("paired", map[string]any{"phone": phoneID})
	}()
	return emoji, nil
}

// StartQRPairing returns a URL to show as a QR code. Google Messages on a phone
// scans it from Settings > Device pairing. Success arrives as a "paired" event.
func (m *Messenger) StartQRPairing() (string, error) {
	m.cancelPairing()
	ad := libgm.NewAuthData()
	cli := m.newClient(ad)
	ctx, cancel := context.WithCancel(context.Background())
	m.mu.Lock()
	m.pairing = cancel
	m.client = cli
	m.auth = ad
	m.mu.Unlock()
	qr, err := cli.StartLogin(ctx)
	if err != nil {
		cancel()
		return "", fmt.Errorf("could not start QR pairing: %w", err)
	}
	return qr, nil
}

// CancelPairing stops any pairing attempt in progress.
func (m *Messenger) CancelPairing() { m.cancelPairing() }

func (m *Messenger) cancelPairing() {
	m.mu.Lock()
	c := m.pairing
	m.pairing = nil
	m.mu.Unlock()
	if c != nil {
		c()
	}
}

func (m *Messenger) adopt(cli *libgm.Client, ad *libgm.AuthData, phoneID string) {
	m.mu.Lock()
	old := m.client
	m.client = cli
	m.auth = ad
	m.mu.Unlock()
	if old != nil && old != cli {
		old.Disconnect()
	}
	m.saveSession()
	m.emit("paired", map[string]any{"phone": phoneID})
}

func friendlyPairError(err error) error {
	switch {
	case errors.Is(err, libgm.ErrNoDevicesFound):
		return errors.New("Google Messages on your phone isn't signed in to this Google account. In Google Messages, tap your profile picture › Device pairing, sign in with the same account, then try again")
	case errors.Is(err, libgm.ErrPhoneInactive):
		return errors.New("Google Messages on your phone hasn't connected to this Google account recently. In Google Messages, tap your profile picture › Device pairing and check it's the same account, then try again")
	case errors.Is(err, libgm.ErrPhoneNotFound):
		return errors.New("your phone isn't ready yet. Open Google Messages once, then try again")
	case errors.Is(err, libgm.ErrPairingInitTimeout):
		return errors.New("your phone didn't answer. Open Google Messages, tap your profile picture › Device pairing and make sure it's signed in with this same Google account. Then keep Google Messages open and try again")
	case errors.Is(err, events.ErrCallerNoPermission):
		return errors.New("this Google account can't use Google Messages for web")
	case errors.Is(err, libgm.ErrIncorrectEmoji):
		return errors.New("the wrong emoji was tapped")
	case errors.Is(err, libgm.ErrPairingCancelled):
		return errors.New("pairing was cancelled on the phone")
	case errors.Is(err, libgm.ErrPairingTimeout):
		return errors.New("pairing timed out")
	}
	return err
}

// Unpair signs this device out of Google Messages and forgets the session.
func (m *Messenger) Unpair() error {
	m.cancelPairing()
	m.mu.Lock()
	cli := m.client
	m.client = nil
	m.auth = nil
	m.mu.Unlock()
	var err error
	if cli != nil {
		ctx, cancel := context.WithTimeout(context.Background(), 20*time.Second)
		err = cli.Unpair(ctx)
		cancel()
		cli.Disconnect()
	}
	_ = os.Remove(m.sessionPath())
	_ = os.Remove(m.sealedPath())
	m.emit("unpaired", map[string]any{})
	return err
}

// ---------- reading ----------

func (m *Messenger) ready() (*libgm.Client, error) {
	m.mu.Lock()
	cli := m.client
	m.mu.Unlock()
	if cli == nil {
		return nil, errors.New("not connected")
	}
	return cli, nil
}

func ctx20() (context.Context, context.CancelFunc) {
	return context.WithTimeout(context.Background(), 20*time.Second)
}

func ctx60() (context.Context, context.CancelFunc) {
	return context.WithTimeout(context.Background(), 60*time.Second)
}

func ctx120() (context.Context, context.CancelFunc) {
	return context.WithTimeout(context.Background(), 120*time.Second)
}

// SetForeground tells the engine whether the app is on screen. Coming back on screen makes sure
// Google Messages on the phone is talking to Pyng (it only serves one web session at a time).
func (m *Messenger) SetForeground(on bool) {
	m.fg.Store(on)
}

// WakePhone is called when you open a chat or start typing. If the phone has been quiet for a while,
// Google Messages on it may be asleep with its RCS link down; asking it now gives RCS the few seconds
// it needs to reconnect before you tap send, so the text doesn't drop to SMS.
func (m *Messenger) WakePhone() {
	if time.Now().UnixMilli()-m.heard.Load() < 45_000 {
		return
	}
	go m.nudge("about to send")
}

// warm runs just before a send. It reconnects if the link to the phone has dropped, and if the phone
// has been quiet, wakes it and waits briefly for it to answer, then gives its RCS a moment to come
// back. All of it is capped at about ten seconds, so a send is never held long.
func (m *Messenger) warm() {
	defer m.guard("warm", nil)
	deadline := time.Now().Add(10 * time.Second)
	m.mu.Lock()
	cli := m.client
	m.mu.Unlock()
	if cli == nil {
		return
	}
	if !cli.IsConnected() {
		m.log.Info().Msg("Link to the phone dropped, reconnecting before sending")
		m.connectMu.Lock()
		err := cli.Reconnect(context.Background())
		m.connectMu.Unlock()
		if err != nil {
			m.log.Err(err).Msg("Reconnect before sending failed")
			return
		}
	}
	quiet := time.Now().UnixMilli()-m.heard.Load() > 60_000
	if !quiet {
		return
	}
	mark := time.Now().UnixMilli()
	go m.nudge("sending after a quiet spell")
	for time.Now().Before(deadline) {
		time.Sleep(250 * time.Millisecond)
		if m.heard.Load() >= mark || m.lastActive.Load() >= mark {
			// The phone is awake; its RCS usually needs a moment longer to sign back in.
			wait := time.Until(deadline)
			if wait > 1800*time.Millisecond {
				wait = 1800 * time.Millisecond
			}
			time.Sleep(wait)
			m.log.Info().Int64("waited_ms", time.Now().UnixMilli()-mark).Msg("Phone woke before sending")
			return
		}
	}
	m.log.Warn().Msg("Phone didn't answer before sending; sending anyway")
}

// nudge asks the phone to treat Pyng as the active session. If the phone doesn't confirm within a
// few seconds it asks again, then reconnects, the way Google Messages for web recovers.
func (m *Messenger) nudge(why string) {
	defer m.guard("nudge", nil)
	if !m.nudging.CompareAndSwap(false, true) {
		return
	}
	defer m.nudging.Store(false)
	for attempt := 0; attempt < 3; attempt++ {
		m.mu.Lock()
		cli := m.client
		m.mu.Unlock()
		if cli == nil || !cli.IsConnected() {
			return
		}
		mark := time.Now().UnixMilli()
		if attempt < 2 {
			m.log.Info().Str("why", why).Int("attempt", attempt).Msg("Asking the phone to make this the active session")
			ctx, cancel := context.WithTimeout(context.Background(), 15*time.Second)
			err := cli.SetActiveSession(ctx)
			cancel()
			if err != nil {
				m.log.Warn().Err(err).Msg("Set active session failed")
			}
		} else {
			m.log.Warn().Str("why", why).Msg("Phone still quiet, reconnecting")
			m.emit("connection", map[string]any{"state": "reconnecting"})
			m.connectMu.Lock()
			err := cli.Reconnect(context.Background())
			m.connectMu.Unlock()
			if err != nil {
				m.log.Err(err).Msg("Reconnect failed")
			}
			return
		}
		for i := 0; i < 16; i++ {
			time.Sleep(500 * time.Millisecond)
			if m.lastActive.Load() >= mark {
				return
			}
		}
		if !m.fg.Load() && why != "no data" {
			return
		}
	}
}
