package com.loloapps.flowedit.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES20
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import com.loloapps.flowedit.Project
import com.loloapps.flowedit.effectiveShape
import com.loloapps.flowedit.requestFor
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Draws single frames of a transition with the very same code that makes the finished video,
 * so the editor preview shows the real transition. It works in the background and only keeps the newest request.
 */
class TransitionPreview(private val ctx: Context) {
    private val thread = HandlerThread("flowedit-transition-preview").apply { start() }
    private val bg = Handler(thread.looper)
    private val main = Handler(Looper.getMainLooper())

    private val W = 640
    private val H = 360
    private var curW = 640
    private var curH = 360

    private var display: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var context: EGLContext = EGL14.EGL_NO_CONTEXT
    private var surface: EGLSurface = EGL14.EGL_NO_SURFACE
    private var painter: QuadPainter? = null
    private var composer: FrameComposer? = null
    private var builtFor: Project? = null
    private var builtScene = -1
    private var failed = false

    @Volatile private var pending: Triple<Project, Int, Long>? = null
    @Volatile private var callback: ((Bitmap) -> Unit)? = null
    @Volatile private var queued = false
    @Volatile private var released = false

    /** Draw frame [tMs] (the project's own clock) of the change into scene [scene]. The newest request wins. */
    fun request(p: Project, scene: Int, tMs: Long, onFrame: (Bitmap) -> Unit) {
        if (released || failed || scene < 1) return
        pending = Triple(p, scene, tMs)
        callback = onFrame
        if (!queued) {
            queued = true
            bg.post { process() }
        }
    }

    /** Gets the two pictures of the change into scene [scene] ready ahead of time. */
    fun warm(p: Project, scene: Int) {
        if (released || failed || scene < 1) return
        bg.post { try { ensure(p, scene) } catch (e: Throwable) { failed = true } }
    }

    private fun process() {
        queued = false
        val req = pending ?: return
        pending = null
        val cb = callback ?: return
        try {
            ensure(req.first, req.second)
            val c = composer ?: return
            c.draw(req.third)
            val bw = curW
            val bh = curH
            val buf = ByteBuffer.allocateDirect(bw * bh * 4).order(ByteOrder.nativeOrder())
            GLES20.glReadPixels(0, 0, bw, bh, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, buf)
            buf.rewind()
            val raw = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
            raw.copyPixelsFromBuffer(buf)
            val flip = Matrix().apply { preScale(1f, -1f) }
            val out = Bitmap.createBitmap(raw, 0, 0, bw, bh, flip, false)
            raw.recycle()
            if (!released) main.post { cb(out) }
        } catch (e: Throwable) {
            failed = true
        }
        // a newer request arrived while we were busy
        if (pending != null && !queued && !released) { queued = true; bg.post { process() } }
    }

    private fun ensure(p: Project, scene: Int) {
        if (display == EGL14.EGL_NO_DISPLAY) startEgl()
        if (composer != null && builtFor === p && builtScene == scene) return
        composer?.release()
        composer = null
        val shape = p.effectiveShape()
        curW = when (shape) { com.loloapps.flowedit.VideoShape.PORTRAIT -> 202; com.loloapps.flowedit.VideoShape.SQUARE -> 360; else -> 640 }
        curH = 360
        val request = p.requestFor(scene - 1, scene).copy(width = curW, height = curH, badge = null)
        composer = FrameComposer(ctx, request, painter!!)
        builtFor = p
        builtScene = scene
    }

    private fun startEgl() {
        display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        val v = IntArray(2)
        check(EGL14.eglInitialize(display, v, 0, v, 1))
        val attribs = intArrayOf(
            EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT, EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT, EGL14.EGL_NONE
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val n = IntArray(1)
        EGL14.eglChooseConfig(display, attribs, 0, configs, 0, 1, n, 0)
        val config = checkNotNull(configs[0])
        context = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0)
        surface = EGL14.eglCreatePbufferSurface(display, config, intArrayOf(EGL14.EGL_WIDTH, W, EGL14.EGL_HEIGHT, W, EGL14.EGL_NONE), 0)
        check(EGL14.eglMakeCurrent(display, surface, surface, context))
        painter = QuadPainter()
    }

    fun release() {
        released = true
        bg.post {
            try { composer?.release() } catch (e: Throwable) { }
            composer = null
            if (display != EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                if (surface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, surface)
                if (context != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, context)
                EGL14.eglTerminate(display)
            }
            display = EGL14.EGL_NO_DISPLAY
            thread.quitSafely()
        }
    }
}
