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
    BOUNCE("Bounce in", "Fun"), GLITCH("Glitch", "Fun"), SHAKE("Shake", "Fun");

    companion object {
        /** A transition picked by the app. The same scene gets the same one until [seed] changes. */
        fun random(sceneIndex: Int, seed: Int): TransitionType {
            val pool = values().filter { it != CUT }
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
    val watermark: Boolean = true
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
    val mask: MaskSpec? = null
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
    val audio: AudioPlan = AudioPlan()
)
