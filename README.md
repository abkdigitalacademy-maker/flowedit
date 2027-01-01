# FlowEdit

An Android app that turns pictures, a voice-over and a subtitle file into a story video.
Written from scratch by Abulolo.

- 1.0 – foundation: add pictures (or a folder), a voice-over and an SRT; every subtitle becomes a scene; play the voice-over with the pictures following; autosave.
- 1.1 – one-page editor with a tool row (transition per scene, all transitions, zoom), undo, and the first video export (pictures with slow zoom and transitions plus the voice-over, saved in Movies/FlowEdit, quick test render).

Build: push to GitHub, open the Actions tab, download the artifact `FlowEdit-apk`, unzip it and install the APK.

## Build 3 (1.2)
Overlay effects (snow, rain, dust, embers, film, vignette, shake, flash) and pops (text, pictures, arrows) with live preview, shown in the editor and in the export.

## Build 4 (1.3)
Sound: background music with ducking, voice-over loudness, built-in or own sounds on transitions, pops and single scenes. Captions from the subtitle file, a corner logo, and a sharpen filter.

## Build 5 (1.4)
Tools tab: image splitter (sheets into single pictures) and subtitle studio (sound-wave timeline, split/add/join/delete, close gaps, long-scene finder, subtitles from a script, SRT export, send to the video).

## Build 6 (1.5)
Normal mode (set each picture's length, add/move/copy/remove scenes, fit to voice-over, captions by time), masks (shapes on scene pictures and picture pops) and picture adjustments (flip, turn, strength, brightness, contrast, colour).

## Build 7 (v1.6)
Settings (backup/restore), help pages + ⓘ, welcome tour, basic picture enlarger, lock framework (Unlock.LOCKS_ON=false) for the future Play one-time unlock.

## Build 8 (v1.7)
Subtitle studio fixes (captions under the wave, editor at the bottom, faster wave with cache, split at commas), back handling, light/dark + colour themes, 40 transitions with random choice, ~100 built-in sounds, 26 effects, watermark, split scene, length slider.

## Build 9 (v1.8)
Projects home page (each project its own file in files/projects, old single project migrated), CapCut-style editor timeline (centre playhead, lanes, section bar, transition buttons between pictures).

## Build 10 (v1.9)
28 more transitions (68), ~150 more built-in sounds (about 250 in all), 13 more effects (39).

## Build 11 (v1.10)
Bottom bar removed (☰ menu at the top), draggable sound/pop/effect blocks, voice-over waveform, bigger transition button, one Transition tool, dice message, SRT/Normal switch in the menu, Adjust for all scenes, real cloud/mist/smoke/leaf/petal shapes, redone footsteps, thunder, water drops, drums, chains and crowds.

## Build 12 (v1.11)
Live preview: voice-over with boost, music with ducking, transition/scene/pop sounds play while you press play; real transitions drawn in the preview with the export engine; shooting stars redone.

## Build 13 (v1.12)
Effect area controls (width, height, left-right, up-down, fill the screen, outline on the preview); 11 new effects (50 in all): flying birds, falling ash, sun rays, sun glare, shaky white edge, soft white glow edge, broken screen, camera REC frame, night blue tint, sepia, wobble box.

## Build 14 (v1.13)
Video clips as scenes (speed, play backwards, start point, last picture held), tracks on the timeline only appear when used, tools open in a panel over the timeline and buttons (main preview stays), with a Back button.

## Build 15 (v1.14)
App name FlowEdit, new wavy film-strip icon, taller timeline tracks with drag handles on both edges of sound/pop/text/effect blocks, transition buttons only on the selected scene, softer transition sounds (12 new smooth ones, random pool limited to the gentle groups), draw the effect area with a finger, update notice (reads latest.json from a small public repo).

## Build 16 (v1.15)
Flowing-F icon, choose which transitions and which transition sounds the automatic pick uses, shorter and quieter transition sounds (capped at 0.7 s, synth-like ones removed), draw-the-area redone as a scribble box, ⇄ junction buttons show only after tapping a junction, playhead line drawn under the blocks.

## Build 16b (v1.16)
Playhead line back on top of everything; effects now follow the line you draw (only show near it, adjustable line width).

## Build 17 (v1.17)
Transition diamonds between pictures (tap one to open the transition), no selection outline or round buttons on the timeline, bigger flying birds.

## Build 18 (v1.19)
Subtitle studio redone like the old web studio: subtitle boxes on top with their text clipped inside, waveform under them, time ruler, orange line with knob, highlighted selected box, selected-subtitle text box, play button + seek slider with times, icon tools, list hidden behind a button.

## Build 18c (v1.20)
Studio: a box edge stops at the box before it (no shifting), overlaps fixed when SRT/script is loaded, orange knob removed, smaller timeline and text box, Play this one uses accurate seeking.

## Build 19 (v1.21)
Studio: line highlights the box it is on, slim seek bar, compact fixed layout (scroll only with the list), gap shown in the text box, remove voice-over / remove SRT buttons. Pop opacity slider. Gull-shaped birds.

## Build 24 (v1.28)
- Pop editor holds the pop still while editing (Play button shows the animation). Pop text styles (font, outline, dark box). Per-pop sound.
- Pop text list page (all scenes in one list, quick add with style and sound).
- Copy to scenes: tap-to-tick scene grid; notes inside copy dialog and editors. Notes page per project (floating, draggable).
- Wobble box follows the drawn line (mask in export) and the tilt.

## Build 25 (v1.29)
- CapCut-style frame on the preview: tap a pop or effect, then X (delete), copy (duplicate), pencil (edit text / draw shape / full editor), corner handle (resize and turn), drag to move. A quick-edit strip replaces the timeline while something is chosen. Timeline blocks select instead of opening the big editor.

## Build 27 (v1.31)
Tall 9:16 / square 1:1 video with blurred / black / midnight background, split into parts (30 s–3 min, cut at scene ends), part label and title with chosen colour and live preview in Export.

## Build 28 (v1.33)
Fill-screen (crop) option with left/middle/right focus slider; blur slider uses the thin slider.

## Build 29 (v1.35)
Automatic canvas (Same as my video), every picture fitted whole with blur/black/midnight background, own sound of video clips (lowered under the voice-over, per-clip and global switch), editor preview follows the canvas shape.

## Build 30 (v1.36)
Fast video reading (clip read once in order, with fallback), export queue, no UI freeze when a clip closes.

## Build 31 (v1.37)
First scene decides the video shape (tag in the editor to change it), live clip sound in the editor, Normal mode keeps the picking order, Export page preview uses the real first picture and hides background options unless needed, Scene Studio (renamed): lock times, text edits saved at once.

## Build 32 (v1.38)
Editor restructured like CapCut: main bottom bar (Edit, Audio, Text, Effects, Overlay, Captions, Adjust, Stickers, Aspect, Background); tap an item on the timeline (white edge) for its own tools; « steps back; short panels (max 42% of the screen) with a ✓ so preview and timeline stay visible; Pops renamed Overlay (text → Text, picture → Overlay, arrows → Stickers); watermark and logo moved to Export. New text, effects, overlays, stickers and sounds are added straight onto the timeline.

## Build 33 (v1.39)
Aspect ratios 4:5 and 3:4 (Original = first scene), background Own colour / Own picture, opacity slider for text/overlay/stickers, sound fade in/out (export), position for the FlowEdit watermark.

## Build 34 (v1.40)
Bottom bar always fully visible: the timeline area scrolls up and down (tracks go under the picture). Export preview shows the chosen background picture.

## Build 35 (v1.41)
Draw with a finger (pen colour/size/opacity, undo, clear), 8 ready-made stickers, Split for text/overlay/sticker/effect, Replace for a scene picture and an overlay picture.

## Build 36 (v1.42)
Draw: glow and dotted pens, eraser. Split also works on scene sounds (the second part continues where the first stopped, in the video and in the live preview).

## Build 37 (v1.43)
Scene Studio: page-follow can no longer get stuck after a cancelled touch and turns the page a little before the line reaches the edge while playing; box start (blue) and end (amber) lines are clearly visible through the wave; script alignment now adapts to slower and faster parts of the voice (second pass with local speed).

## Build 38 (v1.44)
Scene Studio: no lines through the wave; the page turns only while playing (no snap-back after scrolling or adjusting); both edges of the chosen box can be dragged (neighbours stay put, gaps allowed); only the chosen box can be moved so scrolling never moves edges; the voice plays from the decoded samples so the orange line matches the wave and stops at the real end.

## Build 39 (v1.45)
Scene Studio: no page turning at all; no thick edge bars (selected box has a white outline, edges still draggable on the chosen box only); dragged edges snap to the orange line within 0.12 s.

## Build 40 (v1.46)
Pop text window: small live preview + "Glide to another spot" (end position sliders). 24 colours, wrapped (no sideways scroll). Voice: exact seek (SEEK_CLOSEST) so the voice stays with the scenes after scrolling back. Export: "Picture clarity" Sharp/Normal (higher bitrate, VBR).

## Build 41 (v1.47)
Export: the voice-over (and music, clip sound) is decoded from the start and counted sample by sample instead of jumping into the file, so shorts parts 3+ no longer drift from the scenes. Covers whole-video and shorts exports.

## Build 42 (v1.48)
Theme: new installs start light (white) with the purple accent. Settings > Appearance now has Accent colour (Purple, Blue, Sky, Teal, Green, Gold, Orange, Red, Pink) and Background (Light, Black, Dark grey, Navy, Forest, Wine, Brown, Midnight purple, Match phone) in grids; shinier cards and screens (soft accent glow).

## Build 43 (v1.49)
Editor: the voice-over plays from the exact decoded sound (kept in cache) instead of the phone MediaPlayer, whose MP3 clock runs stretched. Playhead, scenes, wave and export now share one count; voice length (voiceMs) is the real length; the voice boost works on it.

## Build 44 (v1.50)
Tools > Scene Master Prompt: the master prompt is kept in the app (assets/scene_master_prompt.txt, word for word) with Copy and Save-as-file buttons, the Claude/Gemini rule, and the steps. Mentioned in Help and the welcome tour.

## Build 45 (v1.51)
Scene Master Prompt page: steps rewritten as Part 1 (make your own copy with Claude: the interview) and Part 2 (use your copy with Claude or Gemini for the picture prompts).

## Build 46 (v1.52)
Effects: Sound wave (jumping coloured bars), Rush edges and Fear edges (shaky white streaks from the frame edge), Snow breeze, Smoke breeze, and movement effects Bounce, Float, Jolt, Punch zoom.
Stickers: new Animated and Still tabs. Animated (drawn in code, colourful): beating heart, broken heart, light bulb, rainbow, shower, traffic light, explosion with hearts, fireworks, dynamite, warning, bell, speech bubble, thought bubble, buzzing phone, music, fire, sparkle. Still: the old shapes plus emoji (zodiac, ♀ ♥ ♨ 🚫 🚭 etc). Any sticker can get a motion (Beat, Bounce, Wobble, Pulse, Shake, Spin, Float, Blink, Swing) in its Edit dialog. New: Pop.live, StickerArt.kt.

## Build 47 (v1.53)
Scene Studio, script to subtitles: the app now listens to the voice-over with the offline Vosk speech recogniser (small English model, ~40 MB, downloaded once into filesDir/speech) and places every piece of the script on the exact words (SpeechWords.kt: model download, 16 kHz resampling from the cached PCM, word times; WordAlign: edit-distance matching of script words to spoken words). The old pause method stays as fallback (no internet for the download, poor match, or no PCM). Needs vosk-android 0.3.47 and jna 5.13.0 aar in app/build.gradle.kts.

## Build 48 (v1.54)
Stickers: sticker panel now has a search box and groups (Animated, Alerts, Warning, Arrows, Highlights, Time, Sound, Shapes, Emoji) with small previews. New StickerBank.kt: ~85 stickers drawn in code with keywords (siren variants, police lights, red alert, breaking news, live, REC, danger sign, caution tape, stop, shield, padlock, radiation, stamps, arrows, hand-drawn circles, marker strokes, target, zoom, pin, spotlight, neon frames, clocks, stopwatch, hourglass, countdown, speedometer, sound waves in 6 colours, equalizer, line wave, circle wave, heartbeat, mic, headphones, volume). Ids: bank 200-369, emoji 100-199, EMOJI 99. At most 8 drawings per sticker (GL cache key id*8+frame).

## Build 49 (v1.55)
Stickers, second batch (StickerBank2.kt, ids 370-469, new groups Chat, Video, Fx): chat and notifications (bubbles, typing dots, question/exclamation bubbles, bell, ringing phone, messages, call, loudspeaker, megaphone, announcement, subscribe/like/follow, share, comment), video and audio (camera shutter, film reel, clapperboard, music notes, timeline, scissors, transition flash, subtitles, export, rendering progress, green screen, play/pause/fast-forward, live streaming), and visual effects (rotating star, glow, spinning square, neon triangle, spiral, sparkles, diamond, bubbles, dust, flash burst, speed lines, motion trails, floating hearts, big ?/!, dots, infinity, particles, glowing rings, confetti, loading circle).

## Build 50 (v1.56)
Stickers, third batch (StickerBank3.kt): curve waves in the Sound group (ids 470+: right/left/up/down, colours, still, pulse, both sides), Money (500+: ~31 business/money stickers), Learn (540+: ~22 school/science), Tech (600+: ~25 devices/signals). Sticker names in the panel wrap to two lines (width 72dp). Volume up now starts with all three curves. Groups: Money, Learn, Tech added.

## Build 51 (v1.57)
Fix for the build 50 CI failure (unresolved org.vosk and PopBitmap.stickerPlain): SpeechWords.kt now reaches Vosk by reflection (Class.forName), so it compiles regardless; if the library is missing at run time the studio falls back to the pause method. StickerArt no longer calls PopBitmap.stickerPlain.

## Build 52 (v1.58)
- Effects: search bar over about 700 names, a Style row per effect, a Wind (left/right) slider, and about 250 new looks.
- New effect families: Light and flares, Glitch and signal, Film and retro, Colour looks, Textures, Frames and bars, HUD and tech, Energy and magic, Camera moves, Sparkles, Fire and heat, Space, Wind, Lightning, Water, Mood.
- Existing Snow, Rain, Leaves, Petals, Smoke, Fog, Embers, Dust, Birds and Bubbles got extra styles (style 0 keeps the old look).
- New sprite kinds: BLOCK (hard rectangle), GLOW (additive light), flake, maple, oak, drop, ring, spark, butterfly, bat and more (SpriteArt.kt). Engine: EffectBank.kt; names and search: EffectCatalog.kt.

## Build 53 (v1.59)
- New sticker groups: Achieve (28: trophy, medals, crown, flames, party popper, rocket, level up, diamond, badges, stars, podium, fireworks) and Faces (37: smile, grin, laugh, tears of joy, wink, heart eyes, cool, nerd, angry, crying, sleepy, devil, angel, ghost, robot, alien, skull). Code: StickerBank4.kt (ids 700+ and 760+).

## Build 54 (v1.60)
- New sticker groups (StickerBank5.kt): Callout (28 tags + 10 comic bursts), Symbols (23), Hands (9), Objects (24). Ids 800-945.

## Build 55 (v1.61)
- Fix: effects limited to a drawn line or a smaller box now also limit their full-screen parts (Red alert fill, edge glow). Preview clips with a mask; export uses the wobble mask texture.
- Effect picker: tap a name to open a live preview pop-up (sample stickman scene, name, looks, Add). Search results show small stills. LivePreview no longer grabs touches when it has no drag callbacks; sprite art is shared.
- Sticker picker tiles now animate (all frames, small copies cached).
- 48 two-way curve waves (left/right and up/down, with or without a centre dot) in 12 colours, in the Sound group (ids 950-997).

## Build 56 (v1.62)
- New effect families (EffectBank.kt, EffectCatalog.kt): Lamps and room light (29 looks: floor, hanging, desk lamps, candles, lantern, fireplace, moon and sun window light, street light, neon, TV, phone, flashlight, headlights, spotlights, light shafts, dim and night rooms, fairy lights), Shields and domes (15), Beacons and alarms (9), Sound bars and waves (9), Glow, mind and feelings (12: chest pulse, heart glow, golden swirl, orbs, golden tears, thought bubble, purple orb, steam and more). Move or shrink the effect box to place a lamp or steam where you want it.

## Build 57 (v1.63)
- Blur and focus (16 looks): soft, heavy, motion (sideways, vertical, diagonal), zoom, spin, shake, pulsing, tilt-shift, edge blur, centre strip, focus in and out, double vision, dizzy. Made from averaged, slightly moved copies of the picture: Preview.kt (layers) and FrameComposer.drawSceneBlurred (same plan from EffectBank.blurPlan).
- Colour filters (28): negative, true B&W, high-contrast B&W, sepia, night vision, thermal, X-ray, duotones, cool/warm, vivid, matte, bleach bypass and more. A 3x3 matrix plus offset (EffectBank.filterOf) goes into the shader (Egl.kt uCol/uOff) and the preview colour matrix.
- Beat and rhythm (12): flash, zoom, shake, bounce, vignette, colour flash, rings, strobe, glow, bars, zoom+flash, sway on a steady beat (60-180 per minute from Speed). They do not listen to audio yet.

## Build 58 (v1.64)
- About 270 new scene sounds (all made by maths): Wind, Rain, Thunder and storms, Snow/ice/fog, Ambiences, Water, Fire and steam, Earth and rocks, Birds and insects, Animals (approx), Footsteps, Doors and objects.
- Sound picker has a search box (matches name or group).
- Code: render/BuiltinScene1.kt (registered from BuiltinSounds init).

## Build 59 (v1.65)
- About 350 more scene sounds (render/BuiltinScene2.kt): Impacts, Explosions, Risers and drops, Whooshes, Camera and tech, Electric, Engines and machines, Sirens and alarms, Vehicles, Crowds, Horror, Ancient and battle, Body, Magic, Sci-fi.
- Search boxes added to the transition chooser and to the "choose which sounds" list.

## Build 60 (v1.66)
- Effects can have a sound (plays when the effect starts, stops when it ends) with its own volume: Effect.sound / soundVol.
- Stickers get a sound volume of their own: Pop.soundVol (-1 = the project's pop volume).
- SoundMatch.kt: "Sounds that fit" quick choices for every effect type and sticker (by category and by words in its name). Shown in the effect editor, the effect bar and the sticker sound row.

## Build 61 (v1.67)
- StickerBank6.kt (ids 1000+): Animals (cat, dog, panda, fox, bear, rabbit, frog, pig, lion, owl, penguin, chick, fish, butterfly, bee), Food (apple, banana, pizza, burger, cake, ice cream, donut, coffee, cookie, strawberry, watermelon, cupcake, fries), Transport (car, bus, plane, rocket, sailboat, bicycle, train, hot air balloon, truck). New categories Animals, Food, Transport.

## Build 62 (v1.68)
- Captions are selectable on the preview: drag, resize, Edit / Style / Longest / All tools. Styles: font, colour, outline colour, soft shadow, background box, spoken-word highlight. "Apply to all captions" switch (CaptionLook, per-caption overrides in Project.captionOwn).
- Picture splitter cuts tiles on several threads (one decoder per thread).
- Effect sounds can repeat while the effect lasts (Effect.soundLoop, built-in sounds only).

## Build 63 (v1.69)
- New Scene Master prompt text (assets/scene_master_prompt.txt, from the user's v2 file) with PICTURE NAMES: key moments say "Animate: a1-05" (sheet a0..z9 + panel 01..09).
- Scene Master Prompt page: Gemini or Claude for the scene file (Claude recommended for building your own prompt), limit wording changed, sheet naming steps (a0, a1 ... b0 ...).

## Build 64 (v1.70)
- Captions: "Lines shown at a time" (1, 2, 3 or All; CaptionLook.lines, captionPages) so long captions show in pages inside the scene. The spoken-word highlight no longer blinks (Pop.hold = no fade between words).
- Scene Master Prompt page: Copy prompt button removed (attach the saved file instead); same chat for the whole video, no new chat or other chatbot mid-video.
- SRT mode: start with only some pictures. Pictures are appended after the used ones and duplicates are skipped (addPictures / setFolder). Scenes without a picture show "Waiting for picture" with a "+ Add remaining pictures" button; timeline hourglass; export warning.

## Build 65 (v1.71)
- Photo editor part 1: its own button on the home page (order: Photo editor, Tools, New project). PhotoEdit.kt (PhotoState, PhotoFilters, PhotoRender), PhotoEditorViewModel.kt (undo/redo, preview, save), ui/PhotoEditorScreen.kt. Tools: Canvas shape, Crop (drag box with shape lock), Rotate (quarter turns, flip, angle, zoom, move), Filter (11 with preview tiles), Adjust (brightness, contrast, colour, warmth, sharpness, vignette), Background (colour or blurred copy). Save to Pictures/FlowEdit Photos.

## Build 66 (v1.72)
- Photo editor part 2: Effects (blur, pixelate, grain, glow), Text / Stickers / Overlay layers (PhotoLayer, drag-pinch-turn on the picture, opacity, flip, copy, delete, replace overlay picture), Frame (border, double, polaroid, round corners), Mask (MaskShape), Photo (opacity, replace the photo).
- Scene picture tool bar: "Edit photo" opens the Photo editor in a full-screen dialog; "Use in scene" saves the result and replaces the scene picture.

## Build 67 (v1.73)
- Effects sheet shows small moving previews (only tiles on screen move); tap opens the big preview with "Add this effect".
- Captions have their own timeline lane (CC); tapping a caption block selects it and opens caption tools.
- Bottom tool chips are coloured; Captions chip no longer stays highlighted.
- Switching video shape (Long ↔ Shorts) moves stickers/pictures/texts so they stay on the same spot of the picture (vm.setShape).
- Scene Master prompt: key moments are now `a6-06, 3 seconds` + animation prompt.
- Fixes: Add remaining pictures button works; new project starts clean (only export settings + logo); Photo editor preview faster; real sticker thumbnails in Photo editor.

## Build 68 (v1.74)
- Effect tiles show "+N" when the effect has N more looks; long names wrap to two lines.
- Export: queue button renamed "Make another copy after this one (uses the settings above)".

## Build 69 (v1.75)
- Auto-edit (AutoEdit.kt, ui/AutoEditPanel.kt, tool chip 🪄, sheet 25): edit plan from the chatbot ("18 | effect: Rain | sound: Rain on roof") and/or keyword helper; fuzzy match of names to effects (EffectCatalog.search) and scene sounds; one Undo (vm.autoEdit uses editScenes).
- Scene Master prompt: new EDIT PLAN section (asked with "edit plan"), lists all effect names and sound groups.
- Help: Auto-edit section.

## Build 70 (v1.76)
- Effects sheet speed: tiles off screen are not drawn; at most 6 visible tiles move (8 fps); everything freezes while scrolling.

## Build 71 (v1.77) - Playtime step 1
- targetSdk/compileSdk 36 (Play requires Android 16 for new apps since 31 Aug 2026); AGP 8.11.1, Gradle 8.13.
- New workflow .github/workflows/play.yml (manual) builds the signed bundle (AAB) from secrets FE_KEYSTORE_B64, FE_STORE_PASS, FE_KEY_ALIAS, FE_KEY_PASS.
- Release build signs with the upload key only when FE_KEYSTORE is set; otherwise debug key as before. Lint does not block release builds.
- GitHub update check switched off (UPDATE_URL empty): Play delivers updates.

## Build 72 (v1.78)
- Freeze fix: BuiltinSounds.peek no longer waits for sounds being made in the background (ConcurrentHashMap, no @Synchronized); live audio works out its sound list in the background.
- Auto-edit sounds stop at the end of their own scene (durSec + fade out); effect sounds are capped at the effect/scene end.
- SoundCue.loop (switch "Repeat to fill the scene" in the sound dialog; Auto-edit has a switch for it).
- Auto-edit: Sound volume slider (default 35%) and a card "Adjust all scene sounds" (vm.setAllSceneSoundVolume).

## Build 73 (v1.79)
- Scene sounds are short by default: Auto-edit "Sound length" slider (default 3 s, never past the scene); sound dialog has "Fill the whole scene" (SoundCue.loop) or a Length slider limited to the scene time left.
- "Adjust all scene sounds" card: volume and length for all (length capped per scene, fill-scene sounds untouched).
- No sound ever plays past the end of its own scene (soundEvents cap).

## Build 74 (v1.80)
- New app icon: fat-based swoosh F with folded-ribbon shadows (sky blue, teal, gold arms; purple, orange, purple stem) on forest green, 512×512 Play picture made too.
- Edit plan: new `sticker:` part (e.g. `21 | sticker: Question mark; top-left`); the app finds the closest sticker by name, small, in a corner (default top-right), 3 s max.
- Built-in Scene Master Prompt updated with sticker names and rules.

## Build 75 (v1.81)
- Timeline: stickers lane icon ⭐, new separate Overlay lane (🌄, blue bars), Captions button icon "CC"; tapping the sticker lane opens Stickers, the overlay lane opens Overlay.
- Main editor: Redo (↪) next to Undo; timeline keeps gliding after a quick swipe.
- Photo editor: Cut-out tool (tap a colour, remove plain background, erase and bring-back brush, soft edge), "See-through" background for PNG.

## Build 76 (v1.82)
- Changing the video shape (for example wide to tall) now also moves and resizes effects limited to a box or a drawn line (wobble box and others), so they stay on the same part of the picture and keep their shape. Stickers follow the picture correctly in "Fill screen (crop)" mode too.

## Build 77 (v1.83)
- Scene Master Prompt: the colour question is removed. Colours are now always rich and different for every scene (no more blue-grey wash), with new negative items against dull, monochrome and old-film looks.
- Scene Master Prompt: a pasted screenshot or style description now sets only the drawing style (head, face, line work, body shape). Clothes, hair, age and gender change from person to person; only the main character of one video is fixed.

## Build 78 (v1.84)
- Image splitter: reads the small sheet number from the bottom-right corner (on-device text recognition, ML Kit), sorts the sheets by number and names them a0, a1 ... a9, b0 ... The names come from the numbers. Unreadable sheets are marked, with a suggested number for the gap, and can be typed by hand. "Use file names" switches it off.
- Story page: "Check the order of my pictures" lists every scene with its picture and subtitle; move pictures with up/down or to a number.
- Scene Master Prompt: small sheet number in the bottom-right corner of every sheet; the style block is printed once, has no commands, and is pasted above every batch; question 4 explained in plain words; every person (background and crowd too) has the same head style and hair.

## Build 79 (v1.85)
- Image splitter: a small picture of every sheet; tap it to see the sheet large with its bottom-right corner zoomed, and type the number there. Unread sheets are listed first. New "Skip blank panels" switch (on): flat empty panels are not saved.
- Delete a picture: new Delete button in the editor's scene tools and a 🗑 in "Check the order of my pictures" (in SRT mode the later pictures move up one subtitle; effects, pops and sounds stay with their subtitle).

## Build 80 (v1.86)
- Scene Master Prompt builder: question 4 is no longer a fixed list (plain/chalky/painterly). Users send 2-4 style screenshots or describe their look; the builder studies the STYLE only (technique, line, finish, detail, light) and never copies the content (room, colours, clothes, hair, gender).
- New "Look confirmation" step: the builder writes back the character style and the scene look and asks for a yes before anything is finalised; corrections are shown and asked again.
- New path for people who already have a scene prompt: they paste it, only its look is taken, and our 9-panel layout, corner number, style block, pop list and key moments are added. Key moments are never asked in the builder.
- Locks are now written in a polished structure for any style: face-only character lock, detailed finish lock, clear directional lighting, real detailed backgrounds, and negative items built from the confirmed look.

## Build 81 (v1.87)
- Editor: new ⋯ button on the preview. It switches the timeline labels between scene numbers (1, 2, 3 ...) and file names (a0-01, a0-02 ...), remembered between sessions, and opens "Check the order of my pictures" without going back to the Story page.
- Editor "Go to…" accepts a scene number or a file name (a0-09).
- Scene Master Prompt builder: question 4 is printed in full with plain explanations of options A to E (clean and polished, plain and flat, chalky, painterly, own style). "Show me" gives four test prompts (A to D) with the same fixed scene (a boy and a girl at a bus stop) in the user's own character style; the user generates them, compares, and picks a letter. New rule: every question is asked word for word, never shortened.

## Build 82 (v1.88)
- Check the order: every row shows the file name. Pictures whose splitter name breaks the run (out of order or a duplicate) get a red frame with the reason; gaps in the numbers are orange. A summary line lists the red scenes, "Next problem" scrolls to the next marked row, and "Sort by file name" puts all pictures in order in one tap (with a confirmation).

## Build 83 (v1.89)
- Scene Master Prompt builder: question 3 is now only about the CHARACTER; question 4 (look of the scenes, A to E or "show me") is always asked in its own message and can never be skipped by character screenshots (only a pasted full scene prompt skips it).
- The character lock is copied word for word from the confirmed character text; a default character is used only when none was given.
- No hair or headwear rule any more and no hair question: the character is copied as it is.
- Every person in every panel (background, crowd, far away) must be exactly the same character design; coloured, 3D or realistic background people are banned in the lock, the style block and the negative items.
- The builder no longer raises questions about colours or hair differences.

## Build 84 (v1.90)
- Scene Master Prompt builder: after the style summary is confirmed it gives one FINAL TEST prompt (a typical scene from the user's niche, with a main character and several background people, in their confirmed character, look, colours and text choice). The file is created only when the user says the test picture is good; corrections give a new test prompt. The test can be skipped.

## Build 85 (v1.91)
- Editor: the ⋯ button on the preview is now drawn above the touch layers, so it can be tapped (timeline labels numbers/file names, Check the order).
- New effect "Street-light ray (blinking)" in the Light group: a cone of light from the top with a pool of light where it lands. Looks: faulty lamp flicker, steady blink, stutter bursts, slow fade, steady ray, two rays. When the light is off the picture goes clearly darker so the blink is obvious. The colour can be changed (warm yellow by default).
- New lamp stickers (Objects): street lamp (steady, blinking, flickering, off), hanging bulb (steady, blinking), desk lamp (steady, blinking).
- Sound volume: after changing a sound's volume and tapping Save, the app asks whether to use the same volume for all sounds in all scenes, only the sounds with the same name, or just this one.

## Build 86 (v1.92)
- Scene Master Prompt builder: question 3 now starts with "do your videos have a character? yes / no / only sometimes". For "no" (top 10 countdowns, facts, nature, places, objects) there is no character lock, no main character and no background-people rules; the A-D test prompts and the final test use scenes without people; countdown numbers are drawn into the scene as text; people are banned unless a panel clearly needs one.

## Build 87 (v1.93)
- Scene Studio now has many projects ("📁 Projects" at the top): New, Open, Rename, Copy, Delete. Each project keeps its own voice-over, subtitles, script and comma switch. Opening another project saves the current one first and stops the sound. The project from before becomes "My first studio project". Files: studio_index / studio_<id>.json.
- The script box keeps its text (and the "Split at commas too" switch) inside the project, so it is still there after closing the box, changing the switch, or restarting. Only deleting the project removes it.
- Scene Studio: "🔢 Go to…" jumps to a subtitle number.
- Voice-over reading is unchanged (no speed changes, to keep SRT timing exactly as before).

## Build 88 (v1.94)
- Voice-over reading fixed for files whose sound was read as silent in places: .wav files are now read directly (8/16/24/32-bit, decimal, any channels, wrong header sizes), other formats go through a decoder loop that takes every piece of sound. The wave and the played sound use the loudest channel of each frame, so nothing cancels out. Remembered readings are stored under new names and depend on the file's size and date; older remembered readings are deleted once (so the first read after the update runs again, and the script word timing runs again once).
- Scene Studio: "🔄 Re-read the sound" clears the remembered reading of this voice-over and reads it again. After reading, the studio lists any stretch of 3 seconds or more with no sound at all in the file.
- The word matching and SRT timing logic are unchanged.
