package com.jpetrydesign.pyng.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Recording
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.camera.view.video.AudioConfig
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import com.jpetrydesign.pyng.data.Pending
import com.jpetrydesign.pyng.data.Repo
import com.jpetrydesign.pyng.ui.kit.Ico
import com.jpetrydesign.pyng.ui.kit.Icons
import com.jpetrydesign.pyng.ui.kit.LocalRepo
import com.jpetrydesign.pyng.ui.kit.T
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MAX_CLIP_MS = 30_000L
private const val BOLT = "M13 2.5L5 13.5h6l-1 8 8-11h-6z"
private const val BOLT_OFF = "M13 2.5L9.6 7.2M7.4 10.2L5 13.5h6l-1 8 3.2-4.4M15.4 13.6L18 10.5h-6M3.5 3.5l17 17"
private const val FLIP = "M4 9h2.5l1.8-2.5h7.4L17.5 9H20v10H4zM9 14.5a3 3 0 0 0 5.4 1.6M15 13.5a3 3 0 0 0-5.4-1.6M14.6 17.8l-.2-1.7 1.7-.2M9.4 10.2l.2 1.7-1.7.2"

/**
 * Pyng's own camera: tap the shutter for a photo, hold it for a clip of up to 30 seconds. Flash, flip,
 * zoom, and pinch or tap on the picture to zoom and focus. Shots are kept at full quality. The button on
 * the left opens the phone's own camera app instead, and whatever you shoot there comes back with you.
 */
@SuppressLint("MissingPermission")
@Composable
fun CameraScreen(onShot: (Pending) -> Unit, onPhoneCamera: () -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val repo = LocalRepo.current
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val controller = remember {
        LifecycleCameraController(ctx).apply {
            setEnabledUseCases(CameraController.IMAGE_CAPTURE or CameraController.VIDEO_CAPTURE)
            imageCaptureMode = ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY
        }
    }
    var flash by remember { mutableStateOf(ImageCapture.FLASH_MODE_OFF) }
    var front by remember { mutableStateOf(false) }
    var recording by remember { mutableStateOf<Recording?>(null) }
    var recMs by remember { mutableLongStateOf(0L) }
    var zoomNow by remember { mutableFloatStateOf(1f) }
    var zoomMin by remember { mutableFloatStateOf(1f) }
    var zoomMax by remember { mutableFloatStateOf(1f) }
    var hint by remember { mutableStateOf(true) }
    val blink = remember { Animatable(0f) }
    DisposableEffect(owner) {
        controller.bindToLifecycle(owner)
        val obs = androidx.lifecycle.Observer<androidx.camera.core.ZoomState> { z -> zoomNow = z.zoomRatio; zoomMin = z.minZoomRatio; zoomMax = z.maxZoomRatio }
        controller.zoomState.observe(owner, obs)
        onDispose { recording?.stop(); controller.zoomState.removeObserver(obs); controller.unbind() }
    }
    LaunchedEffect(Unit) { delay(3500); hint = false }
    BackHandler { if (recording != null) recording?.stop() else onClose() }

    fun takePhoto() {
        val f = repo.newFile("jpg")
        val meta = ImageCapture.Metadata().apply { isReversedHorizontal = front }
        scope.launch { blink.snapTo(1f); blink.animateTo(0f, tween(260)) }
        controller.takePicture(
            ImageCapture.OutputFileOptions.Builder(f).setMetadata(meta).build(), ContextCompat.getMainExecutor(ctx),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(o: ImageCapture.OutputFileResults) { onShot(Pending(f.path, "image/jpeg", "Photo.jpg")) }
                override fun onError(e: ImageCaptureException) { repo.toast("Couldn't take the photo") }
            },
        )
    }

    fun startClip() {
        if (recording != null) return
        val f = repo.newFile("mp4")
        val mic = ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (flash == ImageCapture.FLASH_MODE_ON && !front) controller.enableTorch(true)
        recMs = 0L
        recording = controller.startRecording(
            FileOutputOptions.Builder(f).setDurationLimitMillis(MAX_CLIP_MS).build(), AudioConfig.create(mic), ContextCompat.getMainExecutor(ctx),
        ) { ev ->
            when (ev) {
                is VideoRecordEvent.Status -> recMs = ev.recordingStats.recordedDurationNanos / 1_000_000
                is VideoRecordEvent.Finalize -> {
                    recording = null
                    controller.enableTorch(false)
                    val ok = !ev.hasError() || ev.error == VideoRecordEvent.Finalize.ERROR_DURATION_LIMIT_REACHED
                    if (ok && f.length() > 0) onShot(Pending(f.path, "video/mp4", "Video.mp4")) else repo.toast("Couldn't record the clip")
                }
                else -> {}
            }
        }
    }

    Box(Modifier.fillMaxSize().zIndex(60f).background(Color.Black).pointerInput(Unit) { detectTapGestures { } }) {
        // The picture, edge to edge. Pinch to zoom and tap to focus come with the preview.
        AndroidView(
            factory = { c -> PreviewView(c).apply { this.controller = controller; scaleType = PreviewView.ScaleType.FILL_CENTER } },
            modifier = Modifier.fillMaxSize().statusBarsPadding().padding(bottom = 150.dp).clip(RoundedCornerShape(28.dp)),
        )
        // The little white blink when a photo is taken.
        if (blink.value > 0f) Box(Modifier.fillMaxSize().graphicsLayer { alpha = blink.value * 0.85f }.background(Color.White))

        // Top: close, recording time, flash.
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            FrostCircle(Icons.close, "Close") { if (recording == null) onClose() }
            Spacer(Modifier.weight(1f))
            AnimatedVisibility(recording != null, enter = fadeIn(tween(160)), exit = fadeOut(tween(160))) {
                Row(
                    Modifier.clip(RoundedCornerShape(18.dp)).background(Color.Black.copy(alpha = 0.35f)).border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(18.dp))
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val pulse by animateFloatAsState(if ((recMs / 500) % 2 == 0L) 1f else 0.35f, tween(250), label = "recDot")
                    Box(Modifier.size(9.dp).graphicsLayer { alpha = pulse }.clip(CircleShape).background(Color(0xFFFF4D4D)))
                    Spacer(Modifier.width(8.dp))
                    T("0:%02d".format(recMs / 1000) + " / 0:30", size = 14.sp, weight = FontWeight.SemiBold, color = Color.White)
                }
            }
            Spacer(Modifier.weight(1f))
            Box {
                FrostCircle(if (flash == ImageCapture.FLASH_MODE_OFF) BOLT_OFF else BOLT, "Flash") {
                    flash = when (flash) { ImageCapture.FLASH_MODE_OFF -> ImageCapture.FLASH_MODE_AUTO; ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON; else -> ImageCapture.FLASH_MODE_OFF }
                    controller.imageCaptureFlashMode = flash
                }
                if (flash == ImageCapture.FLASH_MODE_AUTO) T("A", size = 10.sp, weight = FontWeight.Bold, color = Color.White, modifier = Modifier.align(Alignment.BottomEnd).padding(end = 9.dp, bottom = 7.dp))
            }
        }

        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(bottom = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // Zoom steps, on the lens's frosted pills.
            val steps = buildList {
                if (zoomMin < 0.95f) add(zoomMin)
                add(1f)
                if (zoomMax >= 2f) add(2f)
                if (zoomMax >= 5f) add(5f)
            }
            if (steps.size > 1) Row(
                Modifier.padding(bottom = 16.dp).clip(RoundedCornerShape(22.dp)).background(Color.Black.copy(alpha = 0.3f)).border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp)).padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val cur = steps.minByOrNull { kotlin.math.abs(it - zoomNow) }
                steps.forEach { z ->
                    val on = z == cur
                    val sz by animateDpAsState(if (on) 40.dp else 34.dp, spring(dampingRatio = 0.6f, stiffness = 500f), label = "zoomPill")
                    Box(
                        Modifier.size(sz).clip(CircleShape).background(if (on) Color.White.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.14f)).clickable { controller.setZoomRatio(z) },
                        contentAlignment = Alignment.Center,
                    ) {
                        val label = if (on && kotlin.math.abs(zoomNow - z) > 0.05f) "%.1f".format(zoomNow) else if (z < 1f) ".5" else z.toInt().toString()
                        T(label + if (on) "×" else "", size = if (on) 12.5.sp else 11.5.sp, weight = FontWeight.Bold, color = if (on) Color.Black else Color.White)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 30.dp), verticalAlignment = Alignment.CenterVertically) {
                // The phone's own camera app (Samsung Camera and the like), with all its processing.
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                    FrostCircle(Icons.camera, "Phone camera", size = 52) { if (recording == null) onPhoneCamera() }
                }
                Shutter(recording != null, recMs, onTap = { takePhoto() }, onHoldStart = { hint = false; startClip() }, onHoldEnd = { recording?.stop() })
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    FrostCircle(FLIP, "Flip camera", size = 52) {
                        if (recording != null) return@FrostCircle
                        val want = if (front) CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA
                        if (controller.hasCamera(want)) { controller.cameraSelector = want; front = !front }
                    }
                }
            }
            AnimatedVisibility(hint, enter = fadeIn(), exit = fadeOut(tween(400))) {
                T("Tap for a photo, hold for video", size = 13.sp, weight = FontWeight.Medium, color = Color.White.copy(alpha = 0.8f), modifier = Modifier.padding(top = 14.dp))
            }
        }
    }
}

/** A round frosted button over the camera picture. */
@Composable
private fun FrostCircle(icon: String, label: String, size: Int = 44, onClick: () -> Unit) {
    Box(
        Modifier.size(size.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f)).border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
            .clickable(onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Ico(icon, Color.White, (size * 0.45f).dp, 2f) }
}

/**
 * The shutter: a white ring around a white button. Tap for a photo. Hold and it turns red and shrinks to a
 * rounded square while a red ring runs around it for the 30 seconds; let go to stop.
 */
@Composable
private fun Shutter(recording: Boolean, recMs: Long, onTap: () -> Unit, onHoldStart: () -> Unit, onHoldEnd: () -> Unit) {
    val scope = rememberCoroutineScope()
    var pressed by remember { mutableStateOf(false) }
    val inner by animateDpAsState(if (recording) 34.dp else if (pressed) 56.dp else 64.dp, spring(dampingRatio = 0.55f, stiffness = 520f), label = "shutterIn")
    val corner by animateDpAsState(if (recording) 10.dp else 32.dp, spring(dampingRatio = 0.7f, stiffness = 500f), label = "shutterCorner")
    val outer by animateDpAsState(if (recording) 92.dp else 80.dp, spring(dampingRatio = 0.6f, stiffness = 420f), label = "shutterOut")
    val progress = (recMs.toFloat() / MAX_CLIP_MS).coerceIn(0f, 1f)
    Box(
        Modifier.size(96.dp).pointerInput(Unit) {
            detectTapGestures(onPress = {
                pressed = true
                var held = false
                val timer = scope.launch { delay(320); held = true; onHoldStart() }
                tryAwaitRelease()
                pressed = false
                if (held) onHoldEnd() else { timer.cancel(); onTap() }
            })
        },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(outer).drawBehind {
                val w = 4.dp.toPx()
                drawCircle(Color.White.copy(alpha = if (recording) 0.35f else 1f), radius = size.minDimension / 2 - w / 2, style = Stroke(w))
                if (recording) drawArc(
                    Color(0xFFFF4D4D), -90f, 360f * progress, false,
                    topLeft = Offset(w / 2, w / 2), size = Size(size.width - w, size.height - w), style = Stroke(w, cap = androidx.compose.ui.graphics.StrokeCap.Round),
                )
            },
        )
        Box(Modifier.size(inner).clip(RoundedCornerShape(corner)).background(if (recording) Color(0xFFFF4D4D) else Color.White))
    }
}

/** Opens the phone's own camera app as usual (not its quick capture mode), so photos and videos get its full processing. */
fun phoneCameraIntent() = android.content.Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)

/** Photos and videos added since [sinceMs] (what you just shot in the phone's camera), oldest first. */
suspend fun Repo.newestShots(ctx: Context, sinceMs: Long): List<Uri> = withContext(Dispatchers.IO) {
    val out = mutableListOf<Pair<Long, Uri>>()
    val since = (sinceMs / 1000 - 3).toString()
    listOf(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, MediaStore.Video.Media.EXTERNAL_CONTENT_URI).forEach { base ->
        runCatching {
            ctx.contentResolver.query(base, arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DATE_ADDED), "${MediaStore.MediaColumns.DATE_ADDED} >= ?", arrayOf(since), "${MediaStore.MediaColumns.DATE_ADDED} DESC")
                ?.use { c -> while (c.moveToNext()) out += c.getLong(1) to ContentUris.withAppendedId(base, c.getLong(0)) }
        }
    }
    out.sortedByDescending { it.first }.take(10).reversed().map { it.second }
}
