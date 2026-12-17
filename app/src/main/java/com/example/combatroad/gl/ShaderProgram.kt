package com.example.combatroad.gl

import android.opengl.GLES30
import android.util.Log

class ShaderProgram(
    vertexSource: String,
    fragmentSource: String,
    private val label: String = "ShaderProgram"
) {
    val programId: Int
    private val uniformCache = HashMap<String, Int>(32)

    init {
        val vs = compileShader(GLES30.GL_VERTEX_SHADER, vertexSource)
        val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, fragmentSource)
        val prog = GLES30.glCreateProgram()
        GLES30.glAttachShader(prog, vs)
        GLES30.glAttachShader(prog, fs)
        GLES30.glLinkProgram(prog)

        val linkStatus = IntArray(1)
        GLES30.glGetProgramiv(prog, GLES30.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            val info = GLES30.glGetProgramInfoLog(prog)
            GLES30.glDeleteProgram(prog)
            GLES30.glDeleteShader(vs)
            GLES30.glDeleteShader(fs)
            throw RuntimeException("Failed to link $label: $info")
        }
        GLES30.glDeleteShader(vs)
        GLES30.glDeleteShader(fs)
        programId = prog
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, source)
        GLES30.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            val info = GLES30.glGetShaderInfoLog(shader)
            Log.e("CombatRoadGL", "Shader compile error ($label): $info")
            GLES30.glDeleteShader(shader)
            throw RuntimeException("Failed to compile shader ($label): $info")
        }
        return shader
    }

    fun use() {
        GLES30.glUseProgram(programId)
    }

    fun uniformLocation(name: String): Int =
        uniformCache.getOrPut(name) { GLES30.glGetUniformLocation(programId, name) }

    fun setMat4(name: String, mat: FloatArray) {
        val loc = uniformLocation(name)
        if (loc >= 0) GLES30.glUniformMatrix4fv(loc, 1, false, mat, 0)
    }

    fun setMat3(name: String, mat: FloatArray) {
        val loc = uniformLocation(name)
        if (loc >= 0) GLES30.glUniformMatrix3fv(loc, 1, false, mat, 0)
    }

    fun setVec2(name: String, x: Float, y: Float) {
        val loc = uniformLocation(name)
        if (loc >= 0) GLES30.glUniform2f(loc, x, y)
    }

    fun setVec3(name: String, x: Float, y: Float, z: Float) {
        val loc = uniformLocation(name)
        if (loc >= 0) GLES30.glUniform3f(loc, x, y, z)
    }

    fun setVec3Color(name: String, argb: Int, scale: Float = 1f) {
        val r = ((argb ushr 16) and 0xFF) / 255f * scale
        val g = ((argb ushr 8) and 0xFF) / 255f * scale
        val b = (argb and 0xFF) / 255f * scale
        setVec3(name, r, g, b)
    }

    fun setVec4(name: String, x: Float, y: Float, z: Float, w: Float) {
        val loc = uniformLocation(name)
        if (loc >= 0) GLES30.glUniform4f(loc, x, y, z, w)
    }

    fun setVec4Color(name: String, argb: Int, alpha: Float = 1f) {
        val r = ((argb ushr 16) and 0xFF) / 255f
        val g = ((argb ushr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        setVec4(name, r, g, b, alpha)
    }

    fun setFloat(name: String, value: Float) {
        val loc = uniformLocation(name)
        if (loc >= 0) GLES30.glUniform1f(loc, value)
    }

    fun setInt(name: String, value: Int) {
        val loc = uniformLocation(name)
        if (loc >= 0) GLES30.glUniform1i(loc, value)
    }

    fun dispose() {
        GLES30.glDeleteProgram(programId)
        uniformCache.clear()
    }
}
