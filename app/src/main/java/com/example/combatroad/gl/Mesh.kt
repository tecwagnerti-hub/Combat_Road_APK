package com.example.combatroad.gl

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/**
 * Interleaved VAO/VBO/EBO mesh supporting either:
 * - stride = 8 floats: pos(3), normal(3), uv(2)
 * - stride = 12 floats: pos(3), normal(3), uv(2), rgba(4)
 */
class Mesh(
    vertices: FloatArray,
    indices: IntArray?,
    val hasVertexColors: Boolean = false,
    private val usage: Int = GLES30.GL_STATIC_DRAW
) {
    private val vaoId: Int
    private val vboId: Int
    private val eboId: Int
    val indexCount: Int
    val vertexCount: Int
    val floatsPerVertex: Int = if (hasVertexColors) 12 else 8

    private var reusableBuffer: FloatBuffer? = null

    init {
        vertexCount = vertices.size / floatsPerVertex
        indexCount = indices?.size ?: vertexCount

        val vaos = IntArray(1)
        val buffers = IntArray(if (indices != null) 2 else 1)
        GLES30.glGenVertexArrays(1, vaos, 0)
        GLES30.glGenBuffers(buffers.size, buffers, 0)
        vaoId = vaos[0]
        vboId = buffers[0]
        eboId = if (indices != null) buffers[1] else 0

        GLES30.glBindVertexArray(vaoId)

        val vBuf = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(vertices)
        vBuf.position(0)
        if (usage == GLES30.GL_DYNAMIC_DRAW) {
            reusableBuffer = vBuf
        }

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, vertices.size * 4, vBuf, usage)

        if (indices != null) {
            val iBuf = ByteBuffer.allocateDirect(indices.size * 4)
                .order(ByteOrder.nativeOrder())
                .asIntBuffer()
                .put(indices)
            iBuf.position(0)
            GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, eboId)
            GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, indices.size * 4, iBuf, usage)
        }

        val strideBytes = floatsPerVertex * 4
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, strideBytes, 0)

        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, strideBytes, 3 * 4)

        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, strideBytes, 6 * 4)

        if (hasVertexColors) {
            GLES30.glEnableVertexAttribArray(3)
            GLES30.glVertexAttribPointer(3, 4, GLES30.GL_FLOAT, false, strideBytes, 8 * 4)
        } else {
            GLES30.glDisableVertexAttribArray(3)
            GLES30.glVertexAttrib4f(3, 1f, 1f, 1f, 1f)
        }

        GLES30.glBindVertexArray(0)
    }

    fun updateDynamicVertices(vertices: FloatArray, activeVertexCount: Int = vertices.size / floatsPerVertex) {
        val buf = reusableBuffer ?: ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .also { reusableBuffer = it }
        buf.position(0)
        buf.put(vertices, 0, minOf(vertices.size, activeVertexCount * floatsPerVertex))
        buf.position(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        GLES30.glBufferSubData(GLES30.GL_ARRAY_BUFFER, 0, activeVertexCount * floatsPerVertex * 4, buf)
    }

    fun draw(mode: Int = GLES30.GL_TRIANGLES, countOverride: Int = -1) {
        GLES30.glBindVertexArray(vaoId)
        if (!hasVertexColors) {
            GLES30.glVertexAttrib4f(3, 1f, 1f, 1f, 1f)
        }
        val count = if (countOverride >= 0) countOverride else indexCount
        if (eboId != 0) {
            GLES30.glDrawElements(mode, count, GLES30.GL_UNSIGNED_INT, 0)
        } else {
            GLES30.glDrawArrays(mode, 0, count)
        }
        GLES30.glBindVertexArray(0)
    }

    fun dispose() {
        val vaos = intArrayOf(vaoId)
        GLES30.glDeleteVertexArrays(1, vaos, 0)
        val bufs = if (eboId != 0) intArrayOf(vboId, eboId) else intArrayOf(vboId)
        GLES30.glDeleteBuffers(bufs.size, bufs, 0)
    }
}
