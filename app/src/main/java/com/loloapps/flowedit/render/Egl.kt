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

/** Draws one picture as a scaled, moved, turned, see-through rectangle. Everything on screen is made of these. */
class QuadPainter {
    private val program: Int
    private val aPos: Int
    private val aTex: Int
    private val uMat: Int
    private val uTex: Int
    private val uMask: Int
    private val uMaskMode: Int
    private val uAlpha: Int
    private val uTint: Int
    private val uSharp: Int
    private val uTexel: Int
    private val uAdj: Int
    private val uCol: Int
    private val uOff: Int
    private val vertices: FloatBuffer = ByteBuffer.allocateDirect(16 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
        put(floatArrayOf(-1f, -1f, 0f, 1f, 1f, -1f, 1f, 1f, -1f, 1f, 0f, 0f, 1f, 1f, 1f, 0f))
        position(0)
    }
    private val matrix = FloatArray(16)

    /** 0 = off. Applies to pictures drawn with [draw]. */
    var sharpness = 0f

    init {
        val vs = compile(GLES20.GL_VERTEX_SHADER,
            "attribute vec4 aPos; attribute vec2 aTex; uniform mat4 uMat; varying vec2 vTex; varying vec2 vFrame;" +
                "void main(){ gl_Position = uMat * aPos; vTex = aTex; vFrame = gl_Position.xy * 0.5 + 0.5; }")
        val fs = compile(GLES20.GL_FRAGMENT_SHADER,
            "precision mediump float; varying vec2 vTex; varying vec2 vFrame; uniform sampler2D uTex; uniform sampler2D uMask;" +
                "uniform float uAlpha; uniform vec3 uTint; uniform float uSharp; uniform vec2 uTexel; uniform float uMaskMode; uniform vec3 uAdj; uniform mat3 uCol; uniform vec3 uOff;" +
                "void main(){ vec4 c = texture2D(uTex, vTex);" +
                "if (uSharp > 0.0) { vec3 n = texture2D(uTex, vTex + vec2(uTexel.x, 0.0)).rgb + texture2D(uTex, vTex - vec2(uTexel.x, 0.0)).rgb" +
                " + texture2D(uTex, vTex + vec2(0.0, uTexel.y)).rgb + texture2D(uTex, vTex - vec2(0.0, uTexel.y)).rgb;" +
                "c.rgb = clamp(c.rgb + (c.rgb * 4.0 - n) * uSharp, 0.0, 1.0); }" +
                "float a = c.a; vec3 rgb = c.a > 0.0 ? c.rgb / c.a : c.rgb;" +
                "rgb = (rgb - 0.5) * uAdj.y + 0.5 + uAdj.x;" +
                "float l = dot(rgb, vec3(0.299, 0.587, 0.114)); rgb = clamp(mix(vec3(l), rgb, uAdj.z), 0.0, 1.0);" +
                "rgb = clamp(uCol * rgb + uOff, 0.0, 1.0);" +
                "c = vec4(rgb * a, a);" +
                "float m = 1.0; if (uMaskMode > 0.5) { m = texture2D(uMask, vec2(vFrame.x, 1.0 - vFrame.y)).a; }" +
                "gl_FragColor = vec4(c.rgb * uTint, c.a) * uAlpha * m; }")
        program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vs)
        GLES20.glAttachShader(program, fs)
        GLES20.glLinkProgram(program)
        aPos = GLES20.glGetAttribLocation(program, "aPos")
        aTex = GLES20.glGetAttribLocation(program, "aTex")
        uMat = GLES20.glGetUniformLocation(program, "uMat")
        uTex = GLES20.glGetUniformLocation(program, "uTex")
        uMask = GLES20.glGetUniformLocation(program, "uMask")
        uMaskMode = GLES20.glGetUniformLocation(program, "uMaskMode")
        uAlpha = GLES20.glGetUniformLocation(program, "uAlpha")
        uTint = GLES20.glGetUniformLocation(program, "uTint")
        uSharp = GLES20.glGetUniformLocation(program, "uSharp")
        uTexel = GLES20.glGetUniformLocation(program, "uTexel")
        uAdj = GLES20.glGetUniformLocation(program, "uAdj")
        uCol = GLES20.glGetUniformLocation(program, "uCol")
        uOff = GLES20.glGetUniformLocation(program, "uOff")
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

    /** How the next picture is coloured: [brightness] adds (-1..1), [contrast] and [saturation] multiply (1 = unchanged). */
    class Adjust(val brightness: Float = 0f, val contrast: Float = 1f, val saturation: Float = 1f, val mix: FloatArray? = null)

    /** Draws a picture sized and placed in pixels. [cx],[cy] is the centre from the top left, [hw],[hh] half its size (a negative [hw] mirrors it), [rotDeg] turns it clockwise. */
    fun drawPixels(
        texture: Int, frameW: Int, frameH: Int, cx: Float, cy: Float, hw: Float, hh: Float,
        rotDeg: Float, alpha: Float, r: Float = 1f, g: Float = 1f, b: Float = 1f,
        sharp: Float = 0f, texW: Int = 1, texH: Int = 1, adjust: Adjust? = null, maskTexture: Int = 0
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
        submit(texture, alpha, r, g, b, sharp, texW, texH, adjust, maskTexture)
    }

    /**
     * [sx], [sy] size the picture (1 = exactly fills the screen), [dx], [dy] move it (2 = one full screen).
     * [rotDeg] turns it clockwise, [flipH] mirrors it left to right. [texW], [texH] are the picture's size (needed for sharpening).
     * [maskTexture] is a mask drawn over the whole frame (0 = none).
     */
    fun draw(
        texture: Int, frameW: Int, frameH: Int, sx: Float, sy: Float, dx: Float, dy: Float, alpha: Float,
        texW: Int = 0, texH: Int = 0, rotDeg: Float = 0f, flipH: Boolean = false, adjust: Adjust? = null, maskTexture: Int = 0
    ) {
        val halfW = frameW / 2f
        val halfH = frameH / 2f
        drawPixels(
            texture, frameW, frameH, halfW + dx * halfW, halfH - dy * halfH, (if (flipH) -sx else sx) * halfW, sy * halfH,
            rotDeg, alpha, 1f, 1f, 1f, if (texW > 0) sharpness else 0f, maxOf(texW, 1), maxOf(texH, 1), adjust, maskTexture
        )
    }

    private fun submit(
        texture: Int, alpha: Float, r: Float, g: Float, b: Float, sharp: Float, texW: Int, texH: Int, adjust: Adjust?, maskTexture: Int
    ) {
        GLES20.glUseProgram(program)
        GLES20.glUniformMatrix4fv(uMat, 1, false, matrix, 0)
        GLES20.glUniform1f(uAlpha, alpha)
        GLES20.glUniform3f(uTint, r, g, b)
        GLES20.glUniform1f(uSharp, sharp)
        GLES20.glUniform2f(uTexel, 1f / texW.coerceAtLeast(1), 1f / texH.coerceAtLeast(1))
        GLES20.glUniform3f(uAdj, adjust?.brightness ?: 0f, adjust?.contrast ?: 1f, adjust?.saturation ?: 1f)
        val mix = adjust?.mix
        if (mix != null && mix.size >= 12) {
            GLES20.glUniformMatrix3fv(uCol, 1, false, floatArrayOf(mix[0], mix[3], mix[6], mix[1], mix[4], mix[7], mix[2], mix[5], mix[8]), 0)
            GLES20.glUniform3f(uOff, mix[9], mix[10], mix[11])
        } else {
            GLES20.glUniformMatrix3fv(uCol, 1, false, floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f), 0)
            GLES20.glUniform3f(uOff, 0f, 0f, 0f)
        }
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture)
        GLES20.glUniform1i(uTex, 0)
        if (maskTexture != 0) {
            GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, maskTexture)
            GLES20.glUniform1i(uMask, 1)
            GLES20.glUniform1f(uMaskMode, 1f)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        } else {
            GLES20.glUniform1f(uMaskMode, 0f)
            GLES20.glUniform1i(uMask, 0)
        }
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
