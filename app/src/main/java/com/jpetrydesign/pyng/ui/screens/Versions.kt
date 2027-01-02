package com.jpetrydesign.pyng.ui.screens

import com.jpetrydesign.pyng.ui.kit.pane
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jpetrydesign.pyng.BuildConfig
import com.jpetrydesign.pyng.ui.theme.LocalTok
import com.jpetrydesign.pyng.ui.kit.Ico
import com.jpetrydesign.pyng.ui.kit.Icons
import com.jpetrydesign.pyng.ui.kit.T

/** One update: its version, when it went out, what's new and what got fixed. */
data class Release(val version: String, val date: String, val added: List<String>, val fixed: List<String> = emptyList(), val highlights: List<Highlight> = emptyList())

/**
 * Every Pyng update, newest first. Each line is a short headline; anything after a line break is
 * a sentence of detail shown underneath.
 */
val RELEASES = listOf(
    Release(
        "0.9.10", "Jan 2, 2027",
        highlights = listOf(
            Highlight("Links that look good", "The picture melts into a color of its own, with just the caption and who it's from. Want another look? There are four under Appearance, Chat, Links.", "linkcards"),
        ),
        added = listOf(
            "Four looks for link previews: Melt, Full photo, Post and Compact",
            "Tall pictures and videos keep more of their shape",
        ),
        fixed = listOf(
            "Amazon and other store links show the product\nIf a store won't share it, the card uses the name from the link",
            "Captions show once, without the hashtags",
        ),
    ),
    Release(
        "0.9.9.11", "Jan 1, 2027",
        highlights = listOf(
            Highlight("A new look for Messages", "Your pinned people and your chats each sit on their own card, like Today. The title floats on the page and frosts over as you scroll.", "home"),
        ),
        added = listOf(
            "Dark mode is a dark grey instead of black\nPrefer black? Turn on Pure black in App appearance",
            "Link previews get ready as soon as a text from someone you know arrives",
        ),
        fixed = listOf(
            "Link previews no longer get stuck on gray bars\nA slow site shows its name first and fills in when it answers",
            "The chat list says TikTok link instead of the whole address",
            "A year in a text, like 2027, isn't mistaken for a code",
        ),
    ),
    Release(
        "0.9.9.10", "Dec 29, 2026",
        highlights = listOf(
            Highlight("Slide through your messages", "One person at a time, big in the middle, with what they said filling the card. Swipe to the next, or reply, mark it read or dismiss it right there. Nothing is marked read until you do something with it.", "today", covers = listOf(0, 1)),
        ),
        added = listOf(
            "Who reached out shows one person at a time, with a dot for each\nReply, Mark read and Dismiss sit right under the message, with Snooze under the three dots",
            "Looking never marks anything read\nOnly answering, reacting, Mark read or opening the chat does",
            "When you're all caught up, the same card shows who to get back to: questions you haven't answered, then people you haven't talked to in a while",
            "Dismiss takes someone off Today and leaves them unread in Messages\nThey come back if they write again",
            "The new message button is tinted frosted glass",
        ),
        fixed = listOf(
            "The bubble with the star and search stands out on plain backgrounds",
            "A message that's only a link says where it goes, like TikTok link",
            "People without a name show the end of their number too",
            "More kinds of sales are recognized in From companies",
            "A countdown on its own is one slim line",
        ),
    ),
    Release(
        "0.9.9.9", "Dec 28, 2026",
        highlights = listOf(
            Highlight("Today is a hub", "People float in as bubbles, and more waiting makes a bigger one. Tap someone to read and answer right there, then swipe to the next person.", "today", covers = listOf(0)),
            Highlight("Scenes", "Ocean, Mountain and City change through the day with your phone's clock. Ocean rolls in slowly, with a little light on the water.", "scenes", covers = listOf(1)),
        ),
        added = listOf(
            "Who reached out: people as bubbles on Today\nTap one for their messages, quick replies and a reply box. Dots show when someone's typing",
            "Ocean, Mountain and City backgrounds for Today, each with a morning, midday, evening and night\nTint them any color, or turn off Follow the time of day to keep one",
            "Photos people sent play as a slow slideshow\nTap the heart to love one",
            "From companies: deals with their codes and end dates, orders and how far along they are, and everything else",
            "Waiting on you: questions you've read but haven't answered\nSwipe one away when it's done",
            "A countdown to the next birthday, holiday or date you saved",
            "Say hi: people you haven't talked to in a while, when you're all caught up",
            "Eight new app icons: Buddy, Buddy night, Besties, Kitty, Pup, Dozy, Jelly and Ink",
            "What's unread now lives in Today, so Messages opens straight to your chats\nA dot on the star says something's waiting",
        ),
        fixed = listOf(
            "Frosted pieces have no light edges or outlines anymore, just the blur and a very light shadow",
            "Names under reactions are no longer cut off",
            "Chat previews always show the whole conversation, status included",
            "The Reactions preview shows a few people at a comfortable size, with your message above",
            "Sheets no longer let the page's words show through",
        ),
    ),
    Release(
        "0.9.9.8", "Dec 28, 2026",
        highlights = listOf(
            Highlight("Reply from Today", "Tap someone in Missed to see their last few messages and reply right there, or open the chat. Swipe them right to mark read, left to snooze them until later.", "icon", covers = listOf(0, 1)),
            Highlight("Your Today", "Hold a card to hide it for today, turn it off or rearrange. Coming up can show your calendar, and dates you save from a message.", "icon", covers = listOf(2, 3, 4)),
        ),
        added = listOf(
            "Tap someone in Missed to peek at their last messages, reply, or hold a message to react\nSwipe right to mark read, or left to snooze: an hour, this evening, tomorrow, next week, or any time you pick",
            "Hold a Today card to hide it for today, turn it off, or rearrange your cards",
            "Coming up can show your calendar's events; turn it on in Appearance, then Today",
            "Hold a message and tap Remember this date to save it to Coming up",
            "Swipe away anything in Coming up that isn't a plan, and it won't come back\nAdd to calendar shows Added, and Text on a birthday starts with Happy birthday!",
            "Today's colors use the same picker as App appearance, with + for a second color",
            "Today's greeting shrinks into a slim bar as you scroll, and says good morning before noon",
            "Swipe left on Today to go to your chats",
            "When Pyng opens, new messages glow softly in turn",
            "Camera opens in quick capture: take the photo, tap the check, and it's in your message at full quality",
            "Photos and videos you've opened stay saved, so they don't load again every time\nPick how much to keep in Settings, then Storage: 1 GB, 5 GB or no limit. The oldest clear first",
            "Photos go over RCS at their original quality\nPick Data saver in Settings to send smaller ones. SMS chats still get a smaller copy so they go through",
        ),
        fixed = listOf(
            "Texts no longer drop to SMS for one message while your phone's RCS wakes up\nPyng wakes Google Messages when you start typing, and reconnects first if the link dropped",
            "A quick SMS-and-back no longer leaves two notes in the chat",
            "Today now uses your app's own background color, so dark navy stays navy",
            "Codes leave Today after 10 minutes",
            "Missed reads numbers as numbers, not names",
            "The photo strip in the viewer shows sharp photos instead of blurry squares",
            "Edited photos keep more detail",
            "Today opens and closes with a quicker, softer spring, and Coming up no longer holds up opening it",
            "Swipes on Today and its cards spring back instead of sliding",
            "The moving background uses less battery",
        ),
    ),
    Release(
        "0.9.9.7", "Dec 17, 2026",
        highlights = listOf(
            Highlight("Today", "A new home view: your missed messages, what's coming up, photos shared with you and your latest code, on frosted cards. Tap the house or star by Search to switch between Today and your chats.", "icon", covers = listOf(0, 1, 2)),
            Highlight("A background that moves", "Today's background drifts slowly in your app color. Make it Duotone, Shifting, Time of day or your own photo in Appearance, then Today.", "icon", covers = listOf(3)),
            Highlight("One look, everywhere", "Settings and every other page now sit on the same calm ground as your chats, with quiet solid cards. Frosted glass is kept for what floats over something, like the top bar and sheets.", "icon"),
        ),
        added = listOf(
            "Today: missed messages, what's coming up, photos shared with you and your latest code\nTap Missed to read them or mark them all read",
            "Coming up finds plans in your texts, birthdays in your contacts and holidays, for the next two weeks\nAdd a plan to your calendar or text the birthday person in one tap",
            "Pick where Pyng opens: Today or Chats\nYou're asked once; change it anytime in Appearance, then Today",
            "Today's background moves slowly in your app color, or in Duotone, Shifting, Time of day or your own photo\nPhotos can be softened with a little blur and grain, and the cards stay frosted",
            "Search and the Today switch share one bubble beside +",
        ),
        fixed = listOf(
            "The top bar no longer flashes white as bright chats scroll under it",
            "The chat preview in App appearance shows your bubble gradient and bubble shape, with three of your messages",
            "Every page uses Home's flat background instead of a colored glow",
            "Cards are solid and quiet, without the shine or outline, and rows inside them are split by small gaps instead of lines",
            "Settings rows have plain line icons and lighter labels, and page titles match Home's big title",
        ),
    ),
    Release(
        "0.9.9.6", "Dec 15, 2026",
        highlights = listOf(
            Highlight("Your phone's camera", "Camera opens Samsung Camera (or your phone's own), with Night mode, every lens and all its processing. Swipe back and everything you shot is in your message, at full quality.", "icon", covers = listOf(0)),
        ),
        added = listOf(
            "Camera opens your phone's camera app, then brings back every photo and video you took\nWith full photo access they come back on their own; otherwise the photo picker opens so you can choose them",
        ),
        fixed = listOf(
            "Picking chats looks right: a picked chat's photo turns into a check, the others wear an empty ring on the photo's corner, and the whole row lights up\nThe check no longer sits on top of the message preview, and tapping anywhere on a row picks it",
            "Deleting several chats shows one message, with one Undo for all of them",
            "Photos open a touch smaller, with soft corners and room around them, and the clock steps away while you look\nScreenshots no longer have the phone's clock sitting on top of their own. Swipe down from the top to see it",
            "Smart replies arrive before their close button, so the × is never there on its own, and they read as buttons on a light chat",
            "Archived, Spam and Snoozed share one quiet line under your chats, and the swipe tip shows only your first two visits",
            "Settings opens with one slim row for Archived, Starred, Scheduled and Trash, with a count only when there's something in it",
            "Holding a message puts Reply, Copy, Forward and Star up top as icons, with Delete on its own at the bottom",
            "Wallpapers show two little bubbles on each tile and stand out more in dark mode",
            "Setup opens with Pyng's own icon and a tighter list of what it does",
            "What's New no longer lists a highlight twice",
            "Frost is clearer: lighter tint, a little more blur, so the glass actually looks like glass",
            "Search in Settings: type part of a name and jump straight to that setting",
            "Text size shows a live \"Aa\" that grows and shrinks as you pick",
            "Small touches: picking a color sends a soft wave across the page, the send button glows once when it's ready, counts roll to their new number, the Messages title eases smaller as you scroll, the Read check draws itself, a pinned chat breathes a ring of light when they text you, and toggles, reactions and pins give a light tick",
            "Smoother motion everywhere: every animation now moves on one of four shared springs, so the app feels like one piece\nOpening a chat, each name, bubble and date arrives together; closing one, the words leave first; the search pour has a soft edge; the photo viewer's landing is quicker; small effects are shorter",
        ),
    ),
    Release(
        "0.9.9.5", "Dec 14, 2026",
        highlights = listOf(
            Highlight("A camera of your own", "Tap the shutter for a photo, hold it for a clip up to 30 seconds. Flash, flip and zoom are right there, and shots go out at full quality. The button on the left opens your phone's camera instead, and what you shoot there comes back with you.", "camera", covers = listOf(0)),
            Highlight("Find your groups", "Type someone's name in a new conversation and every group they're in shows up. Add a second person and only the groups with both of them stay.", "groupname", covers = listOf(1)),
        ),
        added = listOf(
            "Pyng's own camera: tap for a photo, hold for video up to 30 seconds, with flash, flip and zoom\nCamera shots always send at full quality. The phone camera button opens Samsung Camera (or your phone's) and brings back what you shoot",
            "Groups show up when you search: a name finds every group that person is in, and several people find only the groups with all of them\nWorks in New conversation and in Search, where you can type names like \"Jared, Rob\"",
            "If the group you're about to make already exists, Pyng offers to open it instead",
            "New status styles: Checks (one light check sent, one dark check delivered, two checks read) and Text (just the words)",
            "Pinch to resize text has its own switch under Chat → Text",
            "Mark all as read, from your profile menu or by tapping \"unread messages\" under Messages",
            "Mute for 1 hour, 8 hours, until tomorrow morning, or always\nNotifications come back on their own when the time is up",
            "A group's page has \"New group with these people\", ready to add or take anyone off, and a quick Add to contacts for numbers you haven't saved",
        ),
        fixed = listOf(
            "Tapping the message box closes the photos and options tray as the keyboard comes up, so the two are never open together",
            "The save button beside a photo pops away once it's saved, so a photo without one is already on your phone",
        ),
    ),
    Release(
        "0.9.9.4", "Dec 6, 2026",
        highlights = emptyList(),
        added = emptyList(),
        fixed = listOf(
            "Home is one flat surface under the top bar in every pinned layout, with a slim line in your color where the chat list starts",
            "Messages no longer send twice after a network blip: a send that times out waits for your phone to confirm it went, and Retry checks first",
            "A connection that goes dead after switching networks is spotted and replaced within seconds instead of stalling every send",
            "Photo stacks stay with your finger in either direction, and a thrown photo goes straight to the back of the pile with no pause at the side",
        ),
    ),
    Release(
        "0.9.9.3", "Dec 5, 2026",
        highlights = emptyList(),
        added = emptyList(),
        fixed = listOf(
            "Your own two colors work in either order: the deeper one leads in light mode, the lighter one in dark mode",
            "Dark mode backgrounds stay properly dark, with just a hint of your color, instead of a washed-out grey",
            "Every color combination stays readable: text on your bubbles and theirs, badges, buttons and icons all keep good contrast, light or dark",
        ),
    ),
    Release(
        "0.9.9.2", "Dec 5, 2026",
        highlights = emptyList(),
        added = emptyList(),
        fixed = listOf(
            "Colors stay readable in dark and light mode: icons, times, dots, badges and buttons use whichever of your theme's colors stands out, or a brighter shade of it",
        ),
    ),
    Release(
        "0.9.9.1", "Dec 5, 2026",
        highlights = emptyList(),
        added = emptyList(),
        fixed = listOf(
            "Style is just Frost or Solid now, always showing on Appearance; with Frost, the arrow under it opens the strength and blur sliders",
            "Voice message bubbles fit their transcript, so Full transcript and Redo aren't cut off",
        ),
    ),
    Release(
        "0.9.9", "Dec 4, 2026",
        highlights = listOf(
            Highlight("Whole voice messages", "Transcripts now come from Whisper, built into Pyng. It hears the whole message, pauses and all, with proper punctuation, in any language, all on your phone.", "live"),
            Highlight("Stays on RCS", "RCS chats no longer slip a message out as SMS. If one is stuck sending for 25 seconds, \"Send as SMS/MMS instead\" shows under it.", "send"),
        ),
        added = emptyList(),
        fixed = listOf(
            "Messages you send quickly stay in the order you sent them instead of shuffling as each one goes through",
            "Photo stacks move with your finger: swipe slowly or throw the top photo either way and it slides to the back of the pile, in order",
            "Liquid sends stay in one piece as the drop falls, with no flicker",
            "The screen stays on while a video plays, and goes back to normal when it stops",
            "A reply to an older message loads that message so it shows above the reply",
            "Smoother scrolling and animations, and chats on Home glide into place when a new message moves them up",
        ),
    ),
    Release(
        "0.9.8", "Dec 2, 2026",
        highlights = listOf(
            Highlight("One chat per person", "When someone has two numbers on their contact card, their chats join into one. A note shows where the number changes, the number you're texting sits under their name (tap to switch), and their old messages stay even after you delete the old number.", "numbers"),
            Highlight("All 10 send animations, rebuilt", "Jelly really wobbles now, and the liquid ones (Rise, Honey, Droplet, Splash and Ink) stretch, drip and ripple like liquid.", "send"),
            Highlight("Real Liquid Glass", "No more outline. The edges bend what's behind them like thick glass, with very little blur and a soft highlight where the light hits. Frost is unchanged.", "glass"),
        ),
        added = listOf(
            "Everything shared, in one place\nSee all photos and videos in a chat by month, sharp, going all the way back. Links and Files have See all too",
            "Video controls before sending\nPlay, pause, scrub and turn the sound on in the send preview",
            "Tap a photo to select\nTap a chat's photo on Home to select it and pick more; holding a chat shows its preview",
            "A clearer Home style page\nA real mini Home shows every change, in four sections: Pinned chats, New messages, Chat list and Motion",
        ),
        fixed = listOf(
            "Photo stacks follow your finger and flip through every photo",
            "Videos show their length and size, a download spinner, or a clear \"Try again\", never a black screen at 0:00",
            "Swipes follow your finger everywhere: the photo editor, pop-ups (drag down from anywhere), Home, notifications and the chat name",
            "Picture messages your phone holds back open Google Messages with one tap",
            "Videos you open start downloading right away instead of waiting behind photos, and a stuck download gives up and offers Try again",
            "Editing a contact on your phone shows up in Pyng without restarting it",
            "Links open in their own app (TikTok, Instagram, your browser) instead of inside Pyng",
        ),
    ),
    Release(
        "0.9.7.8", "Nov 30, 2026",
        highlights = listOf(
            Highlight("Tap to call, email or visit", "Phone numbers open your phone app, email addresses open your email app, and links open your browser, right from the message.", "links"),
        ),
        added = emptyList(),
        fixed = listOf(
            "Smoother scrolling in chats and your list",
        ),
    ),
    Release(
        "0.9.7.7", "Nov 26, 2026",
        highlights = listOf(
            Highlight("Softer Frost", "Frost is mostly blur now, with a lighter tint, a slight reflection and simpler edges on cards, bars and menus. The menu under your photo frosts what's behind it too.", "glass"),
        ),
        added = emptyList(),
        fixed = listOf(
            "The menu under your photo frosts what's behind it",
            "Liquid Glass bends a little more gently on small buttons",
            "Links without https:// (like bby.us/…) are tappable and open in your browser",
            "Smoother motion: page slides move as one, lists settle faster, and glass blur costs less to draw",
        ),
    ),
    Release(
        "0.9.7.6", "Nov 26, 2026",
        highlights = listOf(
            Highlight("Real Liquid Glass", "Glass now bends what's behind it at the edges, like a thick piece of glass, with a lit rim. Bars along the top only light their bottom edge.", "glass"),
            Highlight("Chat themes, rebuilt", "Each chat picks its colors the same way as App appearance: one color or two, blended or not, or the same as the app.", "palettes"),
            Highlight("Your saved colors", "Save a color you made and it waits at the start of the color row, for the app and every chat.", "looks"),
        ),
        added = listOf(
            "Separate light & dark\nUnder System on App appearance, give light and dark their own colors",
            "More in the photo viewer\nForward sits in the dock; Open in another app and Delete sit up top",
            "Cleaner everywhere\nSettings pages, the contact card and setup say less and show more",
        ),
    ),
    Release(
        "0.9.7.5", "Nov 25, 2026",
        highlights = listOf(
            Highlight("New colors, made in pairs", "Sixty new duotones and gradients in color order, plus crisp and tinted solids. Received bubbles take a soft shade of your theme.", "palettes"),
            Highlight("App appearance, rebuilt", "See your colors on two small phones as you pick. Use one color or add a second, blend them, and tint the background or keep it plain.", "looks"),
            Highlight("A cleaner photo viewer", "Who sent it sits in one pill up top. Thumbnails, Save, Share and Reply sit in one frosted dock below.", "photos"),
        ),
        added = listOf(
            "Pick any color\nDrag on the canvas and hue bar, with the hex code following your finger. Tap the dot to type a hex code",
            "Light, Dark or System\nEach with a tiny look at itself, right on the color page",
            "Edit before you send\nCrop, turn and add effects in the same frosted dock. The check keeps your changes so you can keep typing",
            "Appearance shows a live preview\nThe arrow under it opens Style: Frost, Liquid Glass or Solid, with strength and blur",
            "Simpler Settings\nJust the names, with a value where it helps",
            "A lock next to the name\nEncrypted chats show a small lock instead of a line of text",
        ),
        fixed = listOf(
            "Received bubbles show clearly on white and tinted backgrounds",
            "The photo viewer's background is properly blurred",
            "Status bar icons match the screen: dark on light pages, light on dark ones and in the viewer",
        ),
    ),
    Release(
        "0.9.7", "Nov 24, 2026",
        highlights = listOf(
            Highlight("Swipe back like liquid", "Swipe from the edge and the chat shrinks with your thumb, with your list right behind it. Let go early and it springs back.", "motion"),
            Highlight("36 new themes", "Solid, Duotone and Gradient, twelve of each: crisp or softly tinted colors, retro pairs, premium neon on black, and smooth gradients.", "looks"),
            Highlight("Glass your way", "Pick Frost or Liquid Glass, then set how strong and how blurry it is. It changes across the whole app.", "glass"),
        ),
        added = listOf(
            "Photo stacks\nSwipe a stack to flick through it right in the chat. Tap and the photos fly out into the viewer, then fly back and restack when you close",
            "Pick several chats\nHold a chat, tap Select chats, then mark read, archive, mute or delete them together",
            "A greeting on Home\nYour unread count (or You're all caught up) shows when you open Pyng, then tucks away",
            "Six groups in Settings\nChats, Notifications, Appearance, Privacy & security, Storage & backup, and Help & about",
            "Three motion styles\nLiquid, Simple and Reduced",
            "Send styles, trimmed\nJelly, Pop, Shimmer, Rise, Droplet and Splash, all smoother",
            "Typing stops when you do\nSending, clearing the box or leaving the chat clears your typing indicator on their phone right away",
            "A safer link\nThe saved link to Google Messages is sealed with a key kept in your phone's secure hardware",
        ),
        fixed = listOf(
            "Older messages load again when you scroll up a chat",
            "Chats catch up the moment Pyng reconnects, instead of waiting for a full refresh",
            "If your phone is unlinked from Google Messages, Pyng tells you and takes you straight to linking again",
            "Theme colors only change in the theme picker, never by a stray tap",
            "Dark mode's header, lists and sheets now sit a few small steps apart, tinted with your theme",
            "No more blur on moving layers, so sends and menus stay smooth on older phones",
            "The search button's dot no longer animates forever or slows Home down",
        ),
    ),
    Release(
        "0.9.6.3", "Nov 22, 2026",
        added = emptyList(),
        fixed = listOf(
            "Opening a chat is smooth again: it pours out of the row and shows right away, never a blank screen",
            "Going back drains the chat into its row without a stutter",
        ),
    ),
    Release(
        "0.9.6.2", "Nov 21, 2026",
        added = emptyList(),
        fixed = listOf(
            "Notifications are only for new texts again: older unread chats never come back to the shade",
            "Opening Pyng clears your text notifications and the app icon's count, without marking anything read",
            "Fixed a crash opening some chats with several photos in one message",
        ),
    ),
    Release(
        "0.9.6.1", "Nov 21, 2026",
        added = listOf(
            "Close a held chat your way\nTap or swipe the space around the cards, or tap the X in the corner",
        ),
        fixed = listOf(
            "Chats always open, even if the opening motion stalls",
            "A chat's photo is only seen once as it flies into the chat",
            "The app icon counts every new text",
        ),
    ),
    Release(
        "0.9.6", "Nov 21, 2026",
        highlights = listOf(
            Highlight("Liquid Glass, for real", "Clear, glossy glass with a glint that moves as you scroll, on cards, sheets and controls. Frost is now fully frosted.", "glass"),
            Highlight("Light & dark looks", "With Match system on, give light and dark their own colors. Turn it off to use one color for both.", "looks"),
            Highlight("Transcripts that keep up", "Words appear as they're heard, with cleaner punctuation. Redo one, or hold it to copy.", "live"),
        ),
        added = listOf(
            "Liquid Glass, for real\nClear, glossy glass with a glint that moves as you scroll, on cards, sheets and controls. Frost is now fully frosted",
            "Light & dark looks\nWith Match system on, give light and dark their own colors, in Appearance",
            "Transcripts that keep up\nWords appear as they're heard, with cleaner punctuation; Redo, or hold to copy",
            "A full-screen viewer\nPhotos and videos fill the screen at their own shape, with one floating player and everything else behind the dots. Tap to hide it all",
            "What's new shows the real thing\nCards play the feature itself, and ones without a picture stay small",
            "Smaller read receipts\nDelivered, Sent and Read take up less room under your messages",
        ),
        fixed = listOf(
            "Texts that fail on a dropped connection send again on their own",
            "The app icon counts unread chats, one per person, and never gets stuck",
            "Saved files and reminders don't count on the app icon",
            "The save button stays blank until you tap it, then fills with the real progress",
            "The save button sits centered beside the photo, and saves a whole photo group at once",
        ),
    ),
    Release(
        "0.9.5.2", "Nov 19, 2026",
        highlights = listOf(
            Highlight("Swear words, your call", "Voice message transcripts keep words as said. Turn on Hide swear words in Settings, Chats to bleep them.", "bleep"),
            Highlight("Group names come from Google Messages", "Rename a group there and it changes for everyone, then shows here in Pyng too.", "groupname"),
        ),
        added = listOf(
            "Swear words, your call\nVoice message transcripts keep words as said. Turn on Hide swear words in Settings, Chats to bleep them",
            "Group names come from Google Messages\nTap a group's name to rename it there, so it changes for everyone and shows here too",
        ),
        fixed = listOf(
            "Typing shows in group chats",
            "Who reacted shows your profile photo instead of a You badge",
        ),
    ),
    Release(
        "0.9.5.1", "Nov 19, 2026",
        highlights = listOf(
            Highlight("Liquid motion", "Search, new messages and chats pour out of whatever you tap, then drain back into it when you go back.", "motion"),
            Highlight("Send styles, touched up", "Rise and Honey lift out right where you typed, Droplet shrinks to a drop and spreads, and Ink floods out from the middle.", "send"),
            Highlight("Moments", "Birthdays from your contacts show up in Search, with a soft glowing dot on the search button.", "moments"),
            Highlight("Little touches", "Switches stretch, tabs slide, unread counts bud, smart replies rise out of the message box, and found dates glint.", "touches"),
        ),
        added = listOf(
            "Liquid motion\nSearch, new messages and chats pour out of whatever you tap, then drain back into it when you go back",
            "Send styles, touched up\nRise and Honey lift out right where you typed, Droplet shrinks to a drop and spreads, and Ink floods out from the middle",
            "Moments\nBirthdays from your contacts show up in Search, with a soft glowing dot on the search button",
            "Little touches\nSwitches stretch, tabs slide, unread counts bud, smart replies rise out of the message box, and found dates glint",
            "Motion styles\nRise, Pour or Drop, or keep it Simple or Minimal, in Appearance, Home style, Motion",
            "Hold a message\nThe reaction bar rises out of the bubble and the menu drips out below",
            "Your photo flies up\nOpening a chat carries its photo from the list into the header",
            "Hide moments until tomorrow\nRight from the Moments heading in Search",
            "Sticker maker turns\nTurn the photo a quarter at a time, or tilt the sticker left or right",
            "New number note\nA slim pill instead of a big card for numbers that aren't in your contacts",
            "A new What's new\nThe biggest changes on cards, then everything else",
        ),
        fixed = listOf(
            "The send button eases between send and the mic instead of jumping",
            "Tabs slide to the one you tap instead of blinking",
            "Switches fade their color instead of snapping",
        ),
    ),
    Release(
        "0.9.5", "Nov 18, 2026",
        added = listOf(
            "Categories\nPriority, Primary, Favorites and your own, in a bar under Messages. Turn them on in Settings, Categories",
            "Trash\nDeleted messages and chats wait 30 days in Trash, so you can bring them back",
            "Undo send\nA few seconds to take back a message after you tap send",
            "Snooze\nHold a chat and tap Snooze to put it away until later",
            "Pin a message\nHold a message and tap Pin; it stays under the chat's name",
            "Sticker maker\nCuts out the subject automatically, with Outline, Puffy, Comic, Holo and Glitter, and keeps them in My stickers",
            "Glass styles\nFrost, Liquid Glass or Solid, in Appearance",
            "Save beside photos\nA save button next to photos and videos, and files land in Downloads with a notification",
            "Chat bubbles\nChats can float over other apps",
            "Raise to listen\nLift your phone to your ear while a voice message plays",
            "Unknown senders\nA slim banner to review texts from numbers you don't know",
            "Blocked words, quiet hours, a sound for each chat, and codes that delete themselves",
            "Backup and restore\nSave Pyng's settings, looks, categories, stars and Trash to a file",
            "A menu on your photo\nStarred, Archived, Scheduled, Spam, Trash and What's new, with Settings one tap away",
        ),
        fixed = listOf(
            "Sent bubble text stays readable on every bubble color",
            "Group chats show who's typing",
            "Texts come through even when Google Messages' alerts are set to Silent",
            "iPhone reactions and replies land on the right message",
            "Addresses open in Maps",
            "Stickers show whole and see-through",
            "Photos come in upright in the sticker maker",
            "Contact photos show in notifications, as circles",
            "The camera button opens the camera",
        ),
    ),
    Release(
        "0.9.2", "Nov 12, 2026",
        added = listOf(
            "See Who Reacted\nTap the reactions under a message to see everyone's emoji and photo, with filters for each emoji",
            "Three Reaction Styles\nFaces, Cards or Tabs, in Style studio and the setup screen",
            "One Reaction Each\nTap a new emoji to switch yours, or tap it again (or its ✕) to take it off",
            "Fits Any Screen\nThe message menu sizes itself to your screen and slides up when a message is low",
            "Frosted Menus\nThe reaction bar and menu are see-through, so the chat shows softly behind them",
        ),
        fixed = listOf(
            "Favoriting Emoji\nHolding an emoji in the picker only favorites it and no longer reacts",
            "Choose Your Style\nLive previews for Send and Reactions, Classic and Liquid side by side, labeled Pinned choices, and no stray bubble in the preview",
        ),
    ),
    Release(
        "0.9.1", "Nov 12, 2026",
        added = listOf(
            "Send Animation Preview\nThe Send tab in Style studio now plays your chosen animation on a loop",
            "Swipe All the Way\nDrag a chat across to archive, delete or mark it, and it slides off as the action happens",
        ),
        fixed = listOf(
            "Clipped Rows When Swiping\nThe chat row keeps its rounded corners and photo while you swipe",
        ),
    ),
    Release(
        "0.9", "Nov 12, 2026",
        added = listOf(
            "Send Animations\nTen ways for a message to leave the box, in Classic and Liquid sets. Pick one in Style studio under Chat style, Send",
            "Choose Your Style\nA new setup page with a live preview for colors, pinned chats, bubbles, send animation and app icon",
            "New Share Screen\nPinned chats in a row up top, then recent chats and contacts. Pick a few, edit the message at the bottom and send, or start a group",
            "Pyng in the Share Sheet\nYour pinned and recent chats show up right when you share from another app",
            "Review Before Sending\nTap an attachment to preview everything. Crop, turn, straighten or add an effect to photos, and trim or crop videos",
            "Paste Pictures\nPaste images into the message box, or send GIFs and stickers straight from your keyboard",
            "Reaction Picker\nSearch every emoji, hold one to favorite it, and find your recent reactions",
            "Message Reminders\nHold a message and tap Remind me. The reminder opens the chat right at that message",
            "Swipe Between Chats\nSwipe across the name at the top of a chat to go to the next or previous one",
            "Unread Jump\nA pill takes you to the first new message, and the down arrow counts texts that arrive while you're scrolled up",
            "Reply From Peek\nHold any chat to see its last message and reply without opening it",
            "Fuller Voice Transcripts\nLong voice messages are transcribed start to finish, with punctuation and a Full transcript button",
            "Light and Dark Everywhere\nSwitch between light and dark right from App color and Chat theme",
            "Read Receipts Shortcut\nA new card in Chats settings takes you to Google Messages to turn read receipts on or off",
            "Text Links in Pyng\nAn optional setting lets text links from other apps open in Pyng",
            "Friendlier Screens\nSoft placeholders while things load, and helpful notes when a list is empty",
        ),
        fixed = listOf(
            "Missing Parts of Transcripts\nLong voice messages no longer skip whole stretches in the middle",
            "Dark Text on Bubbles\nChats with a deep bubble color now get white text in dark mode",
            "Plus Sign Instead of a Photo\nPeople without a photo now show their initials in notifications",
            "White Box on Emoji\nSending just an emoji no longer flashes a white box",
            "No Paste Option\nHolding the message box now shows Paste and Select all",
            "Keyboard Staying Open\nThe keyboard now closes when you open a photo, a menu or another screen",
            "Cover Screen Layout\nThe emoji panel and share screen fit on a flip phone's outside screen",
            "Read Status Toggle\nRemoved the switch that only hid Read under your messages. Read status always shows now",
        ),
    ),
    Release(
        "0.8", "Nov 11, 2026",
        added = listOf(
            "Copy Button for Codes\nVerification code notifications now show a Copy button next to Reply",
            "Automatic Code Copying\nNew codes are copied as they arrive, so your keyboard can suggest them. Turn it off in Settings",
            "Version History Added\nTap Version in Help & about to see what changed in each update",
            "New App Icons\nEvery icon uses the main Pyng logo, with 8 colors each for Soft and Duotone and a frostier Glass",
            "More Pinned Chat Styles\nNew photo shapes, new-message signs, name styles, backdrops and a Honeycomb layout in Style studio",
            "App Renamed to Pyng\nEasier to tell apart from Google Messages on your home screen and in notifications",
            "Share to Pyng\nPyng now shows up when you share from other apps. Pick a recent chat or anyone in your contacts",
        ),
        fixed = listOf(
            "Chat Search Names\nItems under Latest shared now show who sent them",
            "App Color Done Button\nDone now takes you back to Appearance instead of your chat list",
            "App Icon Row\nThe App icon row in Appearance shows your real icon instead of a blank square",
        ),
    ),
    Release(
        "0.7", "Nov 11, 2026",
        added = listOf(
            "Full Message History\nScrolling up in a chat automatically loads earlier messages",
            "Older Chats Load In\nScrolling to the bottom of your chat list loads older conversations",
            "Search Inside a Chat\nShortcuts for photos, videos, links and files, plus your recent searches",
            "New Font Options Added\nDefaulted font to Google Sans, with your phone's font and Geist as alternative options",
            "Taller GIF Panel\nThe emoji, GIF and sticker panel now takes about half the screen",
        ),
        fixed = listOf(
            "Pinned Chat Badges\nUnread rings and badges no longer get cut off while pins animate in",
            "Missing Message History\nChats only showed texts from after Pyng was set up. Older messages now load",
            "Long Chat Lists\nYour chat list no longer stops at your 120 most recent conversations",
        ),
    ),
    Release(
        "0.6", "Nov 10, 2026",
        added = listOf(
            "Style Studio Added\nPreview and change your chat and home styles in one place",
            "Photo Group Styles\nPhotos sent together can show as Peek, Stack, Rail or Deck",
            "Message Status\nSent, Delivered and Read show under your newest message",
            "Typing Wave\nPinned chats wiggle when someone is typing",
            "New In-App Banner\nFrosted and swipeable, with reply, reactions and mark as read",
            "New Conversation Flow\nAdd people to the To field, then name your group and pick its photo",
            "Save, Share and Forward\nHold links, photos, videos and files for options, including Save all for photo groups",
            "GIFs, Stickers, Clips and Memes",
            "Large File Warning\nPyng warns you before sending a file too big for chat features",
            "Smaller App\nAbout 35 MB, down from 140 MB",
        ),
        fixed = listOf(
            "Google Messages Notifications\nNo longer hidden unless you turn that on, and codes are never touched",
            "Sign-In on Slow Phones\nPyng now tries a few times before giving up",
            "Chat Color Picker Crash\nOpening the color wheel in a chat's theme no longer closes the app",
            "Group Chat Creation\nNew groups now go through, with or without a name",
            "Chats Stuck Loading\nPyng nudges Google Messages and offers a button to wake it",
            "Pinned Chat Animation\nPins no longer pop in before their animation",
            "Pins Behind the Top Bar\nPinned chats stay hidden while covered instead of peeking out",
            "Links and Media Ignoring a Hold\nLink cards, photos, videos and files now open the message menu when held",
            "Empty GIF Tab Flash\nThe GIF panel shows a spinner while it loads instead of saying nothing was found",
            "Memes Tab Empty\nMemes now load",
            "Send Failures Explained\nFailed messages now say why, like a file that's too large",
            "Debug Log Cut Off\nThe debug log is now shared as a full file",
        ),
    ),
    Release(
        "0.5", "Nov 10, 2026",
        added = listOf(
            "Sliding Chat List\nYour chat list now sits on a sheet that slides over pinned chats",
            "New Photo Viewer\nWith photo strips for pictures sent together",
            "Saved Themes\nSave a color combination and reuse it in any chat",
            "Contact Page Additions\nEncryption status and an SMS-only setting",
            "Group Photo Stacks\nGroups show their members' photos, plus a new App theme card",
        ),
        fixed = listOf(
            "Photo Sending\nPhotos send reliably, and go out before the text that goes with them",
            "Bubble Sizing\nMessage bubbles now fit their text, and short messages get even padding",
            "Pinned Chats Drifting\nPins no longer slide behind the top bar",
            "Received Bubble Contrast\nMessages from others are easier to read",
            "Toll-Free Numbers\n800 and similar numbers now show as businesses",
            "Startup and Memory\nPyng opens faster and uses less memory",
        ),
    ),
    Release(
        "0.4", "Nov 8, 2026",
        added = listOf(
            "Peek at Chats\nHold a chat to see recent messages without opening it",
            "Select Text\nCopy just part of a message",
            "Phone Contacts\nYour contacts show up when starting a chat",
            "Video Playback\nVideos play right inside the app",
        ),
        fixed = listOf(
            "Photo Quality\nPhotos now load at full size instead of a blurry preview",
            "Sent Message Flicker\nMessages no longer flicker or fade in twice when they're delivered",
            "Sign-In with Multiple Phones\nWorks when more than one phone is on the account",
            "Select Text Scrolling\nSelecting part of a message no longer jumps around",
            "Blurry Video Previews\nVideo thumbnails are sharp",
            "Loading States\nPhotos show when they're still downloading instead of a blank box",
        ),
    ),
    Release(
        "0.3", "Nov 7, 2026",
        added = listOf(
            "Photo Viewer",
            "Voice Message Player",
            "Contact Cards and Link Previews",
            "Glide Send Animation",
        ),
        fixed = listOf(
            "Smoother Scrolling\nBlur effects are lighter now",
            "Media Downloads\nPhotos and videos download more reliably",
            "Wide Screens\nFixed the layout on unfolded and wide screens",
        ),
    ),
    Release(
        "0.2", "Nov 7, 2026",
        added = listOf(
            "Message Previews\nYour chat list shows the latest message in each chat",
            "Keyboard Lift\nThe newest messages move up with the keyboard",
            "Send Animation\nA drip and bounce when you send",
            "Frosted Icon Set",
        ),
        fixed = listOf(
            "Photo Delivery\nPhotos now always come through",
        ),
    ),
    Release(
        "0.1", "Nov 6, 2026",
        added = listOf(
            "First Release\nSign in with Google Messages and text from Pyng",
            "Pinned Chats, Themes and Widgets\nPlus a sticker maker",
            "Translation, Scheduling and Smart Replies",
            "Text Size and Pinch to Zoom",
        ),
        fixed = listOf(
            "Text Colors\nText is easier to read",
            "Duplicate Messages\nMessages and chats no longer show up twice",
            "Sign-In Reliability\nPairing with Google Messages is more dependable",
            "Pinned Chat Dragging\nDragging pins to rearrange them works smoothly",
            "Animations Replaying\nEntrance animations no longer replay every time you scroll",
            "Chats Opening Mid-Thread\nChats now open at the newest message",
            "Color Wheel\nPicking a custom color works again",
            "Battery Use\nPyng wakes for new texts instead of running all the time",
        ),
    ),
)

/** The version history page: one card per update, newest first, the one you have marked. */
@Composable
fun VersionHistory() {
    val t = LocalTok.current
    val current = BuildConfig.VERSION_NAME.removeSuffix(".0")
    Column(Modifier.fillMaxWidth().padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        RELEASES.forEach { r ->
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).pane(RoundedCornerShape(26.dp)).padding(14.dp)) {
                Row(Modifier.padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        T("Pyng ${r.version}", size = 19.sp, weight = FontWeight.Bold, letterSpacing = (-0.4).sp)
                        T(r.date, size = 12.5.sp, color = t.soft)
                    }
                    if (r.version == current) Box(Modifier.clip(RoundedCornerShape(12.dp)).background(t.fill).padding(horizontal = 10.dp, vertical = 4.dp)) {
                        T("Latest version", size = 11.5.sp, weight = FontWeight.SemiBold, color = t.onFill)
                    }
                }
                if (r.added.isNotEmpty()) Section(Icons.spark, "What's New", r.added, t.tone, t.p)
                if (r.added.isNotEmpty() && r.fixed.isNotEmpty()) Spacer(Modifier.height(8.dp))
                if (r.fixed.isNotEmpty()) Section(Icons.check, "What's Fixed", r.fixed, t.neutral, t.soft)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** A tinted panel with a heading and bullets. A line can carry extra context after a line break. */
@Composable
private fun Section(icon: String, title: String, items: List<String>, bg: androidx.compose.ui.graphics.Color, accent: androidx.compose.ui.graphics.Color) {
    val t = LocalTok.current
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(bg).padding(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 6.dp)) {
            Ico(icon, accent, 15.dp, 2.2f)
            Spacer(Modifier.width(6.dp))
            T(title, size = 13.5.sp, weight = FontWeight.Bold, color = accent)
        }
        items.forEach { raw ->
            val main = raw.substringBefore('\n')
            val extra = raw.substringAfter('\n', "")
            Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
                Box(Modifier.padding(top = 8.dp).size(5.dp).clip(CircleShape).background(accent))
                Spacer(Modifier.width(10.dp))
                Column {
                    T(main, size = 14.5.sp, lineHeight = 20.sp, weight = FontWeight.SemiBold)
                    // The detail sits one step further in, with its own dash, like a nested bullet.
                    if (extra.isNotEmpty()) Row(Modifier.padding(start = 14.dp, top = 2.dp), verticalAlignment = Alignment.Top) {
                        T("–", size = 13.sp, lineHeight = 18.sp, color = t.faint)
                        Spacer(Modifier.width(8.dp))
                        T(extra, size = 13.sp, lineHeight = 18.sp, color = t.soft)
                    }
                }
            }
        }
    }
}
