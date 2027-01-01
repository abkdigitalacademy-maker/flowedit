package com.loloapps.flowedit.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** Every screen and setting, explained in plain words. */
object HelpTexts {
    class Section(val icon: String, val title: String, val body: String)

    const val STORY = 1
    const val EDIT = 2
    const val TOOLS = 5
    const val EXPORT = 6

    val sections = listOf(
        Section("👋", "Start here",
            "FlowEdit turns your pictures, your voice-over and (optionally) your subtitles into a finished video.\n\n" +
                "The first page lists your projects. Tap New project to start one, or tap a project to continue it. Everything is saved by itself, so you can leave a project half-done and start another. The ⋯ button on a project renames, copies or deletes it.\n\n" +
                "1. Story tab: add your pictures, voice-over and subtitle file.\n" +
                "2. Edit tab: choose how each scene looks, sounds and moves.\n" +
                "3. Export (top right): make the video. It is saved in Movies / FlowEdit.\n\n" +
                "The Tools tab has helpers that prepare your material first: the image splitter, the Scene Studio and the picture enlarger.\n\n" +
                "Everything you do is saved automatically. The ↩ button at the top undoes your last change."),
        Section("🖼", "Story tab",
            "SRT mode: every subtitle in your SRT file becomes one scene. Picture 1 goes with subtitle 1, and so on. How long a scene lasts comes from the subtitle times.\n\n" +
                "Normal mode: you decide how long each picture stays. The SRT file is optional and is only used for captions.\n\n" +
                "Pictures: pick single pictures or a whole folder. They are put in name order (a-01, a-02 … a-10).\n" +
                "Voice-over: your narration audio file.\n" +
                "The summary tells you what is still missing, for example if you have fewer pictures than subtitles."),
        Section("🎞", "Edit tab: the basics",
            "The picture at the top is a live preview. Under it is the timeline: the white line in the middle is where you are. Drag the timeline sideways to move through the video (a quick swipe keeps gliding), pinch to zoom, or press ▶ to play. “Go to…” jumps to a scene number or to a file name such as a0-09. The ⋯ button on the preview switches the timeline labels between scene numbers and file names, and opens “Check the order of my pictures”.\n\n" +
                "At the top, ↩ is Undo and ↪ is Redo (the numbers are how many steps are kept).\n\nThe tracks are: pictures, effects, stickers (⭐), overlays (your own pictures on top), text and captions, voice-over and music, and sounds. Tap a track and its panel opens at the bottom. The small ⇄ button between two pictures opens that transition (its transition sound is the orange dot in the sound track).\n\n" +
                "Effects and stickers can have their own sound with its own volume: open the effect or sticker, find “Effect sound” or “Pop sound”, and tap one of the “Sounds that fit” buttons (or Choose for any sound). An effect sound plays when the effect starts.\n\n" +
                "Sounds, overlays, text and effects show as coloured blocks. Tap a block and it gets a white edge: its own tools appear in the bottom bar. Press on it and drag it sideways to choose when it starts. It snaps to the white line. New sounds, text and overlays start where the white line is. The voice-over shows its sound wave.\n\nWhen you press ▶ you hear what the video will sound like: the voice-over (with its boost), the music (it gets quieter while the voice speaks), the transition sounds, scene sounds and pop sounds, all at the volumes you set. When the white line is on a transition, the preview shows the real transition moving.\n\n" +
                "The ☰ menu at the top switches between Story, Edit and Tools, changes between SRT mode and Normal mode, and opens Help and Settings.\n\n" +
                "The bottom bar, with nothing chosen: Edit, Audio, Text, Effects, Overlay, Captions, Adjust, Stickers, Aspect and Background. Use it to add or choose things. Edit chooses the picture of the scene you are on (its tools: Length, Clip, Transition, Mask, Adjust, Zoom, Copy). Audio first asks: Sound FX (a sound on this scene; there are hundreds, with a search box) or Music & sounds (the whole video).\n\n" +
                "Tap something on the timeline (a picture, a block) and the bar changes to the tools of that item. The « button on the left steps back: once to the menu, again to the main bar. The ✓ closes a panel. Panels are short, so the preview and the timeline always stay on the screen.\n\n" +
                "Settings for one scene (Transition, Effects, Text, Overlay, Sound FX, Mask, Adjust, Length) only change the scene you are on. Settings for the whole video (Music & sounds, Captions, Aspect, Background, All transitions, Zoom, Sharpen) change everything. In Adjust, “Apply to all scenes” copies the settings to every scene."),
        Section("🎞", "Video clips and the panel",
            "Video clips: pick videos together with pictures. A clip is a scene. Choose the picture on the timeline, then use Clip to set speed, play backwards, and where it starts. If the scene is longer than the clip, the last picture stays on screen. The clip's own sound is not used.\n\n" +
                "Blocks on the timeline: drag a block to move it, drag its left or right edge to make it shorter or longer. The ⇄ buttons show only on the scene you selected.\n\n" +
                "Tracks: the timeline only shows a track (effects, overlays, text, voice or music, scene sounds) when your video uses it.\n\n" +
                "Panels: a tool opens a short panel at the bottom. Press ✓ (or the phone's back) to close it."),
        Section("🔀", "Transitions and Zoom",
            "Transition: how the chosen scene comes in. There are about 70: fades, slides, covers, zooms, spins, flips, wipes, blinds, bounce, glitch and more. “Automatic” lets the app pick one for that scene.\n\n" +
                "All transitions: the app gives every scene a different transition (switch it off to use the same one everywhere). The dice button picks a different set. You can set how long they last and the shortest scene that still gets one (very short scenes get a plain cut).\n\n" +
                "Zoom: a slow zoom in, zoom out or alternating zoom on every picture, so still pictures feel alive."),
        Section("✨", "Effects, Text and Overlays",
            "Effects: tap any name to see it play on a small stickman scene, then press Add. Lamps and room light, shields and domes, beacons and alarms, sound bars, glow and feelings, blurs (zoom, motion, tilt-shift, focus), colour filters (negative, black and white, thermal, night vision, duotones) and beat effects (flash, zoom, shake on a steady beat set by Speed) are in too. Search (snow, snowflakes, rain, leaves, glitch, flash, fire, radar…) or pick a group. Many effects have several styles, for example snow as crystal flakes, stars, blizzard or close to the camera, rain as streaks, downpour, drops on the screen or with splashes, and leaves as maple, oak, dry or swirling. Groups: weather, sparkle and fire, light, glitch, film and colour, frames, HUD and tech, energy and magic, looks and movement (camera moves too). For each one you choose style, strength, speed, wind (left or right), colour and when it starts and how long it stays. The preview stays on top while you adjust.\n\n" +
                "Stickers: the tiles move so you can see how they look. Type in the search box (siren, arrow, clock, wave…) or pick a group: Animated, Alerts (sirens, police lights, breaking news, live, REC), Warning, Arrows, Highlights (circles, marker, target, zoom), Time (clocks, countdown), Sound (sound waves, equalizer, mic), Chat (bubbles, typing dots, subscribe, megaphone), Video (camera, clapperboard, scissors, play buttons, progress), Fx (sparkles, confetti, speed lines, glow, hearts), Money (cash, coins, cards, charts, bank), Learn (books, school, science) and Tech (devices, Wi-Fi, battery, robot, scans), Achieve (trophy, medals, crown, flame, party popper, rocket, level up, stars), Faces (smile, laugh, cry, angry, cool, heart eyes, ghost, robot, skull), Callout (NEW, HOT, SALE, FACT, PART 1, WOW! bursts), Symbols (tick, cross, question, stop, heart), Hands (wave, peace, pointing, fist, OK, thumbs down), Objects (light bulb, key, lock, gift, bell, magnifier, globe, sun, moon), Animals (cat, dog, panda, owl, fish, butterfly), Food (pizza, burger, cake, donut, coffee), Transport (car, bus, plane, rocket, bicycle), Shapes and Emoji (zodiac signs and more). Many move by themselves. Open any sticker and choose “How it moves while it stays” (Beat, Bounce, Wobble, Spin, Blink...). Or press “Draw with your finger” and draw on the preview, then press ✓. A drawing works like any sticker. Drawing has three pens (basic, glow, dotted) and an eraser: touch a line to remove it. Split cuts a text, overlay, sticker, effect or scene sound in two at the white line. Replace swaps a scene’s picture or an overlay picture and keeps everything else.\n\n" +
                "Text, Overlay and Stickers: words, pictures or arrows that appear on the scene. Drag to place, pinch to resize. Choose how they come in (pop, fade, slide), when they appear and how long they stay. “Glide” moves a pop from one spot to another.\n\n" +
                "Copy to other scenes: copies the effects, text and overlays of this scene onto a range of scenes. It asks first, and you can undo."),
        Section("🪄", "Auto-edit",
            "Auto-edit places effects and scene sounds for you. Open it from the tool bar under the preview (🪄 Auto-edit). It never touches your music, captions, text or transitions, and one Undo takes it all back.\n\n" +
                "1. Edit plan from your chatbot (best): after your pictures are made, write “edit plan” in the same chat. It gives you one block of lines like “18 | effect: Soft glow | sound: Calm heartbeat | sticker: Light bulb”. Stickers are small, top-right by default, and you can move them like any sticker. Copy it, open Auto-edit, paste it (or save it as a text file and pick the file) and press Run. The numbers are the subtitle block numbers, so use it in SRT mode.\n\n" +
                "2. Keywords: the app reads your subtitles and adds simple matches (rain, storm, night, fear, fire…). It only fills scenes that are empty.\n\n" +
                "Use either or both. With both on, the plan is placed first and keywords fill the empty scenes. Anything it could not find is listed and skipped. Check the result and change what you do not like."),
        Section("🧰", "Tools tab",
            "Image splitter: cuts big sheets of scenes (for example 3 × 3) into single pictures. Choose the sheets in any order. With “Read the numbers” on, FlowEdit reads the small number in the bottom-right corner of every sheet, puts the sheets in order and names them a0, a1 … a9, b0 … (sheet 1 = a0, sheet 11 = b0), so the pieces are named a0-01, a0-02 … Every sheet shows a small picture: tap it to see the sheet large with its bottom-right corner zoomed in, read the number and type it. A sheet it cannot read is listed first: type its number, or tap the suggested one. Blank panels (empty cells on a short last sheet) are skipped, unless you switch that off. The names come from the numbers, so they never shift. Nothing is split until you press the split button. Choose how many across and down, and the folder. “Use them as my story pictures” loads them straight in.\n\n" +
                "Check the order: on the Story page (or the ⋯ button in the editor), “Check the order of my pictures” shows every scene with its picture, file name and subtitle. Pictures whose file name breaks the run (a0-05 after a0-02) are marked red, gaps are orange, “Next problem” jumps to the next one and “Sort by file name” fixes the order in one tap. If a picture is in the wrong place, use ▲ ▼ or ⇅ to move it, and 🗑 to delete a picture you do not want (for example a blank panel). In the editor, Delete in the scene tools does the same.\n\n" +
                "Scene Master Prompt: the prompt that makes your picture prompts, with Copy and Save buttons and the steps. Make your own copy with Claude, then use Claude for key moments, or Gemini if you don't want key moments.\n\n" +
                "Scene Studio projects: tap 📁 Projects to keep many studio projects (new, open, rename, copy, delete). Each keeps its own voice-over, subtitles and script. The script box remembers your text. 🔢 Go to… jumps to a subtitle number.\n\n" +
                "Scene Studio: fix your scene subtitles on a sound-wave timeline. Drag the orange line to move around, tap a subtitle to choose it, then drag its left or right edge to change its start or end (neighbours stay where they are; the edge snaps to the orange line), drag empty space to slide, pinch to zoom. Split, add, join, delete, close gaps, find long scenes, make subtitles from your script (with a switch to split at commas too, which makes more, shorter subtitles), save an SRT, and send them to your video.\n\n" +
                "Picture enlarger: makes pictures bigger and crisper. It is a basic helper, not AI."),
        Section("🎬", "Export",
            "Quality: 720p is faster, 1080p is sharper. Frame rate: 24 is faster, 30 is smoother.\n\n" +
                "Test render: makes only a few scenes (from … to …) so you can check the look and sound quickly before the full video.\n\n" +
                "Rendering keeps going in the background with a notification, so you can leave the app. The finished video is saved in Movies / FlowEdit."),
        Section("🔊", "Sound",
            "Music & sounds: background music (it lowers by itself while you speak), voice-over loudness, a different sound on every transition (picked by the app, or choose one), and one sound for every pop.\n\n" +
                "Scene sound: sounds on one scene only, each with its own start time and volume.\n\n" +
                "About 250 built-in sounds are made by the app: transition sounds, scene sounds (weather, battle, bells, crowd, mood…) and short pop sounds. You can also use your own files. The ▶ button plays a sound so you can hear it first."),
        Section("🖼", "Photo editor",
            "On the home page, tap Photo editor. Choose a photo (or start with an empty canvas). Tools along the bottom: Canvas (the shape of the picture: 1:1, 4:5, 9:16, 16:9 and more), Crop (drag the corners, or pick a shape), Rotate (turn, flip, free angle, zoom, move), Filter (tap a small preview), Adjust (brightness, contrast, colour, warmth, sharpness, dark edges) and Background (a blurred copy of the photo, or a colour). ↶ and ↷ undo and redo. Save puts the picture in Pictures / FlowEdit Photos as JPG or PNG. More tools: Effects (blur, pixelate, grain, glow), Text (fonts, colours, outline, shadow, box), Stickers (the whole sticker bank, with search), Overlay (another picture on top, replace it, opacity), Frame (border, double, polaroid, round corners), Mask (circle, heart, star and more) and Photo (opacity, replace the photo). Tap text, a sticker or a picture on the photo to select it, drag to move it, pinch to resize and turn it. In a project, select a scene picture and tap Edit photo, then Use in scene to put the edited picture back.\n\nCut-out (remove the background): tap Cut-out. “Remove plain background” clears the plain colour around a picture in one tap. Or tap a colour to remove it (the slider says how similar a colour may be), use Erase to paint away more, and Bring back to paint back what you removed by mistake. The removed part is see-through: in Background choose “See-through”, then save as PNG. In the video editor, add the PNG with Overlay."),
        Section("🅰", "Captions, Logo, Mask, Adjust",
            "Captions: shows your subtitle words on the video. Tap a caption on the picture (or press Captions in the bottom bar) to select it: drag it to move it, pinch to resize. Its tools: Edit (the words), Style (lines shown at a time, letter colour, font, outline, soft shadow, background box, and the spoken word lit up in its own colour), Longest (jumps to the longest caption, tap again for the next one) and All. With All switched ON, everything you do to the selected caption is copied to every caption; with All OFF only that caption changes.\n\n" +
                "Watermark and Logo are now on the Export page: a small “FlowEdit” mark, and your own small picture in a corner for the whole video.\n\n" +
                "Mask: shows only the inside of a shape (circle, heart, star and more). Size, soft edge and position can be changed, and you can hide the inside instead.\n\n" +
                "Adjust: flip, turn, see-through, brightness, contrast and colour for one scene.\n\n" +
                "Sharpen: makes pictures look crisper in the finished video (not shown in the live preview)."),
        Section("🛟", "If something goes wrong",
            "Pictures or voice-over do not load after reinstalling the app: pick them again in the Story tab. The app loses access to files when it is reinstalled.\n\n" +
                "The voice-over is too quiet: Music & sounds > Voice-over loudness.\n\n" +
                "Rendering is slow: use 720p or 24 frames for tests, and use the test render.\n\n" +
                "The app closed by itself: next time you open it, it shows a report. Tap Copy and send it to the developer.\n\n" +
                "Back up your project from the ⚙ button before big changes. A backup is a small file in Downloads / FlowEdit.")
    )
}

/** All the help, as cards that open when tapped. [initial] is the one that starts open. */
@Composable
fun HelpDialog(initial: Int, tutorialUrl: String, onTutorial: () -> Unit, onClose: () -> Unit) {
    var open by remember { mutableIntStateOf(initial) }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Help", Modifier.weight(1f).padding(start = 8.dp), style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = onClose) { Text("Close") }
                }
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (tutorialUrl.isNotBlank()) {
                        GlassCard(Modifier.clickable(onClick = onTutorial)) {
                            Text("▶  Watch the short tutorial video", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    HelpTexts.sections.forEachIndexed { i, s ->
                        GlassCard(Modifier.clickable { open = if (open == i) -1 else i }) {
                            Text("${s.icon}  ${s.title}", style = MaterialTheme.typography.titleMedium)
                            if (open == i) Text(s.body, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

private class TourPage(val icon: String, val title: String, val text: String)

private val tourPages = listOf(
    TourPage("🎬", "Welcome to FlowEdit", "Turn your pictures and your voice-over into a finished video, right on your phone."),
    TourPage("🖼", "1. Story", "Add your pictures, your voice-over and your subtitle file. In SRT mode every subtitle becomes a scene. In Normal mode you choose how long each picture stays."),
    TourPage("🎞", "2. Edit", "Make each scene your own: transitions, effects, text, overlays, sounds, masks and more. The preview shows what you will get."),
    TourPage("🧰", "3. Tools", "Cut big sheets into single pictures, fix your subtitles on a sound-wave timeline, or make subtitles from your script."),
    TourPage("📜", "Scene Master Prompt", "In Tools you find the Scene Master Prompt. Copy it into Claude and answer a few questions about your videos and your style. It builds your own prompt, which then makes the picture prompts for every scene."),
    TourPage("🚀", "4. Export", "Tap Export at the top to make your video. Try a short test render first. You can find help any time with the ⓘ button.")
)

/** The first-time tour. */
@Composable
fun WelcomeTour(onDone: () -> Unit) {
    var page by remember { mutableIntStateOf(0) }
    val p = tourPages[page]
    Dialog(onDismissRequest = onDone, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().statusBarsPadding().padding(24.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDone) { Text("Skip") }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(p.icon, style = MaterialTheme.typography.displayLarge)
                    Text(p.title, style = MaterialTheme.typography.headlineMedium)
                    Text(p.text, style = MaterialTheme.typography.bodyLarge, color = Palette.Muted)
                    Text("${page + 1} / ${tourPages.size}", color = Palette.Cyan)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { if (page > 0) page-- }, enabled = page > 0) { Text("Back") }
                    GlossButton(onClick = { if (page < tourPages.lastIndex) page++ else onDone() }) {
                        Text(if (page < tourPages.lastIndex) "Next" else "Start")
                    }
                }
            }
        }
    }
}

/** Settings: backup, restore, tour, about. */
@Composable
fun SettingsDialog(
    version: String, appId: String, unlocked: Boolean, hasTutorial: Boolean,
    onBackup: () -> Unit, onRestore: () -> Unit, onTour: () -> Unit, onTutorial: () -> Unit, onClose: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Settings") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val ctx = androidx.compose.ui.platform.LocalContext.current
                Text("Appearance", style = MaterialTheme.typography.titleSmall)
                Text("Accent colour (buttons, sliders, highlights)", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                ThemeGrid(Themes.accents.map { it.name }, Themes.accent, Themes.accents.map { it.primary }) { Themes.setAccent(ctx, it) }
                Text("Background", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                ThemeGrid(Themes.backdrops.map { it.name }, Themes.backdrop, Themes.backdrops.map { it.bg }) { Themes.setBackdrop(ctx, it) }
                Text("Backup", style = MaterialTheme.typography.titleSmall)
                Text("Saves your whole project (scenes, effects, sounds, settings) as a small file in Downloads / FlowEdit. Your pictures and audio themselves are not inside it, so keep them too.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlossButton(onClick = onBackup) { Text("Save backup") }
                    GlossButton(onClick = onRestore) { Text("Restore") }
                }
                Text("Help", style = MaterialTheme.typography.titleSmall)
                TextButton(onClick = onTour) { Text("Show the welcome tour again") }
                if (hasTutorial) TextButton(onClick = onTutorial) { Text("Watch the tutorial video") }
                Text("About", style = MaterialTheme.typography.titleSmall)
                Text("FlowEdit v$version\n$appId\n" + if (unlocked) "All tools unlocked" else "Some tools locked", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } }
    )
}

/** Choices in a grid of three, the chosen one outlined; each shows a small swatch of its colour. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun ThemeGrid(names: List<String>, selected: Int, swatches: List<androidx.compose.ui.graphics.Color>, onPick: (Int) -> Unit) {
    names.chunked(3).forEachIndexed { row, group ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            group.forEachIndexed { k, name ->
                val i = row * 3 + k
                val on = i == selected
                val shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
                Row(
                    Modifier.weight(1f)
                        .clip(shape)
                        .border(if (on) 2.5.dp else 1.dp, if (on) Palette.Electric else Palette.Muted.copy(alpha = 0.4f), shape)
                        .clickable { onPick(i) }
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
                ) {
                    androidx.compose.foundation.layout.Box(
                        Modifier.size(12.dp).clip(androidx.compose.foundation.shape.CircleShape)
                            .background(swatches[i])
                            .border(1.dp, Palette.Muted.copy(alpha = 0.5f), androidx.compose.foundation.shape.CircleShape)
                    )
                    androidx.compose.foundation.layout.Spacer(Modifier.width(6.dp))
                    Text(name, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            }
            repeat(3 - group.size) { androidx.compose.foundation.layout.Spacer(Modifier.weight(1f)) }
        }
    }
}

