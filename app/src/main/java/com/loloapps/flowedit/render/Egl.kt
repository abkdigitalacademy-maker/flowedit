package com.loloapps.flowedit.render

import android.graphics.Bitmap
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.opengl.GLES20
import android.opengl.GLUtils
import android.view.Surface
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/** Gives OpenGL a place to draw: the encoder's input surface. */
class EglTarget(surface: Surface) {
    private var display: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var context: EGLContext = EGL14.EGL_NO_CONTEXT
    private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE

    init {
        display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        val version = IntArray(2)
        check(EGL14.eglInitialize(display, version, 0, version, 1)) { "Could not start the graphics system." }
        val attribs = intArrayOf(
            EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            0x3142, 1, // EGL_RECORDABLE_ANDROID
            EGL14.EGL_NONE
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val count = IntArray(1)
        EGL14.eglChooseConfig(display, attribs, 0, configs, 0, 1, count, 0)
        val config = checkNotNull(configs[0]) { "No suitable graphics configuration." }
        context = EGL14.eglCreateContext(
            display, config, EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0
        )
        eglSurface = EGL14.eglCreateWindowSurface(display, config, surface, intArrayOf(EGL14.EGL_NONE), 0)
        check(EGL14.eglMakeCurrent(display, eglSurface, eglSurface, context)) { "Could not use the graphics surface." }
    }

    /** Sends the finished frame to the encoder, stamped with its place in the video. */
    fun present(ptsNanos: Long) {
        EGLExt.eglPresentationTimeANDROID(display, eglSurface, ptsNanos)
        EGL14.eglSwapBuffers(display, eglSurface)
    }

    fun release() {
        if (display != EGL14.EGL_NO_DISPLAY) {
            EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            if (eglSurface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, eglSurface)
            if (context != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, context)
            EGL14.eglTerminate(display)
        }
        display = EGL14.EGL_NO_DISPLAY
        context = EGL14.EGL_NO_CONTEXT
        eglSurface = EGL14.EGL_NO_SURFACE
    }
}

/** Draws one picture as a scaled, moved, see-through rectangle. Everything on screen is made of these. */
class QuadPainter {
    private val program: Int
    private val aPos: Int
    private val aTex: Int
    private val uMat: Int
    private val uTex: Int
    private val uAlpha: Int
    private val uTint: Int
    private val uSharp: Int
    private val uTexel: Int
    /** 0 = off. Applies to pictures drawn with [draw]. */
    var sharpness = 0f
    private val vertices: FloatBuffer = ByteBuffer.allocateDirect(16 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
        put(floatArrayOf(-1f, -1f, 0f, 1f, 1f, -1f, 1f, 1f, -1f, 1f, 0f, 0f, 1f, 1f, 1f, 0f))
        position(0)
    }
    private val matrix = FloatArray(16)

    init {
        val vs = compile(GLES20.GL_VERTEX_SHADER,
            "attribute vec4 aPos; attribute vec2 aTex; uniform mat4 uMat; varying vec2 vTex;" +
                "void main(){ gl_Position = uMat * aPos; vTex = aTex; }")
        val fs = compile(GLES20.GL_FRAGMENT_SHADER,
            "precision mediump float; varying vec2 vTex; uniform sampler2D uTex; uniform float uAlpha; uniform vec3 uTint;" +
                "uniform float uSharp; uniform vec2 uTexel;" +
                "void main(){ vec4 c = texture2D(uTex, vTex);" +
                "if (uSharp > 0.0) { vec3 n = texture2D(uTex, vTex + vec2(uTexel.x, 0.0)).rgb + texture2D(uTex, vTex - vec2(uTexel.x, 0.0)).rgb" +
                " + texture2D(uTex, vTex + vec2(0.0, uTexel.y)).rgb + texture2D(uTex, vTex - vec2(0.0, uTexel.y)).rgb;" +
                "c.rgb = clamp(c.rgb + (c.rgb * 4.0 - n) * uSharp, 0.0, 1.0); }" +
                "gl_FragColor = vec4(c.rgb * uTint, c.a) * uAlpha; }")
        program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vs)
        GLES20.glAttachShader(program, fs)
        GLES20.glLinkProgram(program)
        aPos = GLES20.glGetAttribLocation(program, "aPos")
        aTex = GLES20.glGetAttribLocation(program, "aTex")
        uMat = GLES20.glGetUniformLocation(program, "uMat")
        uTex = GLES20.glGetUniformLocation(program, "uTex")
        uAlpha = GLES20.glGetUniformLocation(program, "uAlpha")
        uTint = GLES20.glGetUniformLocation(program, "uTint")
        uSharp = GLES20.glGetUniformLocation(program, "uSharp")
        uTexel = GLES20.glGetUniformLocation(program, "uTexel")
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA)
    }

    private fun compile(type: Int, source: String): Int {
        val id = GLES20.glCreateShader(type)
        GLES20.glShaderSource(id, source)
        GLES20.glCompileShader(id)
        return id
    }

    fun clear() {
        GLES20.glClearColor(0f, 0f, 0f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
    }

    fun viewport(w: Int, h: Int) = GLES20.glViewport(0, 0, w, h)

    /** Draws a picture sized and placed in pixels. [cx],[cy] is the centre from the top left, [hw],[hh] half its size, [rotDeg] turns it clockwise. */
    fun drawPixels(
        texture: Int, frameW: Int, frameH: Int, cx: Float, cy: Float, hw: Float, hh: Float,
        rotDeg: Float, alpha: Float, r: Float = 1f, g: Float = 1f, b: Float = 1f
    ) {
        val a = Math.toRadians(-rotDeg.toDouble())
        val c = Math.cos(a).toFloat()
        val s = Math.sin(a).toFloat()
        val halfW = frameW / 2f
        val halfH = frameH / 2f
        java.util.Arrays.fill(matrix, 0f)
        matrix[0] = c * hw / halfW
        matrix[1] = s * hw / halfH
        matrix[4] = -s * hh / halfW
        matrix[5] = c * hh / halfH
        matrix[10] = 1f
        matrix[12] = cx / halfW - 1f
        matrix[13] = 1f - cy / halfH
        matrix[15] = 1f
        submit(texture, alpha, r, g, b)
    }

    /** [sx], [sy] size the picture (1 = exactly fills the screen), [dx], [dy] move it (2 = one full screen). */
    fun draw(texture: Int, sx: Float, sy: Float, dx: Float, dy: Float, alpha: Float, texW: Int = 0, texH: Int = 0) {
        java.util.Arrays.fill(matrix, 0f)
        matrix[0] = sx
        matrix[5] = sy
        matrix[10] = 1f
        matrix[12] = dx
        matrix[13] = dy
        matrix[15] = 1f
        submit(texture, alpha, 1f, 1f, 1f, if (texW > 0) sharpness else 0f, texW, texH)
    }

    private fun submit(texture: Int, alpha: Float, r: Float, g: Float, b: Float, sharp: Float = 0f, texW: Int = 1, texH: Int = 1) {
        GLES20.glUseProgram(program)
        GLES20.glUniformMatrix4fv(uMat, 1, false, matrix, 0)
        GLES20.glUniform1f(uAlpha, alpha)
        GLES20.glUniform3f(uTint, r, g, b)
        GLES20.glUniform1f(uSharp, sharp)
        GLES20.glUniform2f(uTexel, 1f / texW.coerceAtLeast(1), 1f / texH.coerceAtLeast(1))
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture)
        GLES20.glUniform1i(uTex, 0)
        vertices.position(0)
        GLES20.glVertexAttribPointer(aPos, 2, GLES20.GL_FLOAT, false, 16, vertices)
        GLES20.glEnableVertexAttribArray(aPos)
        vertices.position(2)
        GLES20.glVertexAttribPointer(aTex, 2, GLES20.GL_FLOAT, false, 16, vertices)
        GLES20.glEnableVertexAttribArray(aTex)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
    }

    fun upload(bitmap: Bitmap): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ids[0])
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
        return ids[0]
    }

    fun delete(texture: Int) = GLES20.glDeleteTextures(1, intArrayOf(texture), 0)
}
