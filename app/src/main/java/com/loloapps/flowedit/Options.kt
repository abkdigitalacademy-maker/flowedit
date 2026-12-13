package com.loloapps.flowedit

enum class TransitionType(val label: String, val group: String) {
    CUT("Cut", "Basic"),
    FADE("Fade", "Fades and flashes"), FADE_BLACK("Dip to black", "Fades and flashes"), FADE_WHITE("Dip to white", "Fades and flashes"),
    FLASH("Flash", "Fades and flashes"),
    SLIDE_LEFT("Slide left", "Slides"), SLIDE_RIGHT("Slide right", "Slides"), SLIDE_UP("Slide up", "Slides"), SLIDE_DOWN("Slide down", "Slides"),
    COVER_LEFT("Cover from right", "Covers and reveals"), COVER_RIGHT("Cover from left", "Covers and reveals"),
    COVER_UP("Cover from below", "Covers and reveals"), COVER_DOWN("Cover from above", "Covers and reveals"),
    REVEAL_LEFT("Reveal to the left", "Covers and reveals"), REVEAL_RIGHT("Reveal to the right", "Covers and reveals"),
    REVEAL_UP("Reveal upward", "Covers and reveals"), REVEAL_DOWN("Reveal downward", "Covers and reveals"),
    ZOOM("Zoom in", "Zoom and spin"), ZOOM_OUT("Zoom out", "Zoom and spin"), ZOOM_THROUGH("Zoom through", "Zoom and spin"),
    PULL_BACK("Pull back", "Zoom and spin"), SPIN("Spin in", "Zoom and spin"), SPIN_OUT("Spin out", "Zoom and spin"),
    FLIP_H("Flip sideways", "Zoom and spin"), FLIP_V("Flip over", "Zoom and spin"),
    WIPE_LEFT("Wipe right", "Wipes"), WIPE_RIGHT("Wipe left", "Wipes"), WIPE_UP("Wipe up", "Wipes"), WIPE_DOWN("Wipe down", "Wipes"),
    SPLIT_H("Open sideways", "Wipes"), SPLIT_V("Open up and down", "Wipes"), CLOSE_H("Close sideways", "Wipes"), CLOSE_V("Close up and down", "Wipes"),
    BLINDS_H("Blinds", "Wipes"), BLINDS_V("Shutters", "Wipes"), CHECKER("Checkerboard", "Wipes"),
    BOUNCE("Bounce in", "Fun"), GLITCH("Glitch", "Fun"), SHAKE("Shake", "Fun"),
    BOUNCE_L("Bounce from right", "Fun"), BOUNCE_R("Bounce from left", "Fun"), DROP("Drop in", "Fun"),
    CUBE_LEFT("Squeeze left", "Squeeze and push"), CUBE_RIGHT("Squeeze right", "Squeeze and push"),
    CUBE_UP("Squeeze up", "Squeeze and push"), CUBE_DOWN("Squeeze down", "Squeeze and push"),
    PUSH_FADE("Push and fade", "Squeeze and push"),
    ZOOM_SLIDE_L("Zoom slide left", "Squeeze and push"), ZOOM_SLIDE_R("Zoom slide right", "Squeeze and push"),
    SPIN_SLIDE("Spin slide", "Squeeze and push"),
    DIAG_TL("Diagonal from top left", "Diagonals and shapes"), DIAG_TR("Diagonal from top right", "Diagonals and shapes"),
    DIAG_BL("Diagonal from bottom left", "Diagonals and shapes"), DIAG_BR("Diagonal from bottom right", "Diagonals and shapes"),
    BOX_OPEN("Box opens", "Diagonals and shapes"), BOX_CLOSE("Box closes", "Diagonals and shapes"),
    TILES("Random tiles", "Diagonals and shapes"), BARCODE("Barcode", "Diagonals and shapes"),
    STRIPES_H("Stripes sliding", "Diagonals and shapes"), STRIPES_V("Stripes growing", "Diagonals and shapes"),
    STAIRS_H("Stairs across", "Diagonals and shapes"), STAIRS_V("Stairs down", "Diagonals and shapes"),
    SOFT_ZOOM("Soft zoom fade", "Fades and flashes"), DOUBLE_FLASH("Double flash", "Fades and flashes"),
    DIP_GOLD("Dip to gold", "Fades and flashes"), DIP_RED("Dip to red", "Fades and flashes"),
    DIP_BLUE("Dip to blue", "Fades and flashes");

    companion object {
        /** A transition picked by the app. The same scene gets the same one until [seed] changes. */
        fun random(sceneIndex: Int, seed: Int, only: Set<String> = emptySet()): TransitionType {
            val all = values().filter { it != CUT }
            val pool = all.filter { it.name in only }.ifEmpty { all }
            val h = ((sceneIndex * 2246822519L + seed * 3266489917L + 374761393L) ushr 5) and 0x7fffffffL
            return pool[(h % pool.size).toInt()]
        }
    }
}

enum class ZoomMode(val label: String) {
    NONE("No zoom"), IN("Slow zoom in"), OUT("Slow zoom out"), ALTERNATE("In and out")
}

enum class Quality(val label: String, val width: Int, val height: Int) {
    P720("720p", 1280, 720), P1080("1080p", 1920, 1080)
}

/** The shape of the finished video. Tall and square videos show the wide picture in the middle, with room above and below for a title. */
enum class VideoShape(val label: String) {
    AUTO("Original"), LANDSCAPE("Wide 16:9"), PORTRAIT("Tall 9:16"), SQUARE("Square 1:1"),
    PORTRAIT45("Tall 4:5"), PORTRAIT34("Tall 3:4")
}

/** What fills the space around the picture in a tall or square video. */
enum class FitBackground(val label: String) { BLUR("Blurred picture"), BLACK("Black"), MIDNIGHT("Midnight purple"), COLOUR("Own colour"), IMAGE("Own picture"), FILL("Fill screen (crop)") }

/** The part number and title shown in the space above the picture. [titleSec] 0 = the whole video. */
data class Badge(val title: String, val titleSec: Int, val partIndex: Int, val partCount: Int, val colour: Int, val showLabel: Boolean)

/** Settings that apply to the whole video. */
data class Settings(
    val quality: Quality = Quality.P1080,
    val fps: Int = 30,
    val zoom: ZoomMode = ZoomMode.IN,
    val transitionsOn: Boolean = true,
    val defaultTransition: TransitionType = TransitionType.FADE,
    val transitionMs: Int = 500,
    val minSceneMs: Int = 700,
    /** 0 = off, 1 = strong. Makes pictures look crisper. */
    val sharpen: Float = 0f,
    /** Give every scene without its own choice a different transition (picked by the app). */
    val randomTransitions: Boolean = true,
    /** Changes which random choices are made (the dice button). */
    val seed: Int = 1,
    /** A small "FlowEdit" mark in a corner of the video. */
    val watermark: Boolean = true,
    /** If not empty, the automatic choice only uses these transitions (names) and these built-in transition sounds (ids). */
    val transitionPool: Set<String> = emptySet(),
    val soundPool: Set<String> = emptySet(),
    val shape: VideoShape = VideoShape.AUTO,
    val fitBackground: FitBackground = FitBackground.BLUR,
    /** 0 = make one video. Otherwise cut the video into parts of about this many seconds. */
    val partSec: Int = 0,
    val title: String = "",
    val titleSec: Int = 10,
    val showPartLabel: Boolean = true,
    val badgeColour: Int = 0xFFFFFFFF.toInt(),
    /** 0 = barely blurred, 100 = very soft. */
    val blurAmount: Int = 60,
    /** Fill-screen mode: -100 = show the left of the picture, 0 = middle, 100 = right. */
    val focus: Int = 0,
    /** Keep the own sound of video clips (it is lowered while the voice-over speaks). */
    val clipSound: Boolean = true,
    /** Background colour ("Own colour") and picture ("Own picture") around pictures that are not the shape of the video. */
    val bgColour: Int = 0xFF1E88E5.toInt(),
    val bgImage: String? = null,
    /** Sharper video: a higher bitrate for a clearer picture (bigger file, a little slower). */
    val sharpExport: Boolean = true,
    /** Corner of the FlowEdit watermark: 0 top left, 1 top right, 2 bottom left, 3 bottom right. -1 = automatic (bottom left). */
    val watermarkCorner: Int = -1
)

/** One scene as the video maker sees it. [transition] is how this scene comes in. */
data class RenderScene(
    val pictureUri: String?,
    val startMs: Long,
    val endMs: Long,
    val transition: TransitionType,
    val transitionMs: Int,
    val effects: List<Effect> = emptyList(),
    val pops: List<Pop> = emptyList(),
    val look: SceneLook = SceneLook(),
    val mask: MaskSpec? = null,
    /** Set when the scene's picture is a video clip. */
    val clip: Picture? = null
) {
    val durationMs: Long get() = maxOf(1L, endMs - startMs)
}

data class RenderRequest(
    val scenes: List<RenderScene>,
    val voiceUri: String?,
    val width: Int,
    val height: Int,
    val fps: Int,
    val zoom: ZoomMode,
    val sharpen: Float = 0f,
    val audio: AudioPlan = AudioPlan(),
    val shape: VideoShape = VideoShape.LANDSCAPE,
    val bg: FitBackground = FitBackground.BLUR,
    val badge: Badge? = null,
    val blur: Int = 60,
    val focus: Int = 0,
    val bgColour: Int = 0xFF1E88E5.toInt(),
    val bgImage: String? = null,
    val sharp: Boolean = true
)
