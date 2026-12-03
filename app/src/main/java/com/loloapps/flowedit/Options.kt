package com.loloapps.flowedit

enum class TransitionType(val label: String) {
    CUT("Cut"), FADE("Fade"), SLIDE_LEFT("Slide left"), SLIDE_UP("Slide up"), ZOOM("Zoom")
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
    val sharpen: Float = 0f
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
