package com.example.combatroad.gl

import android.graphics.*
import android.opengl.GLES30
import android.opengl.GLUtils
import com.example.combatroad.model.PowerUpType
import kotlin.math.*
import kotlin.random.Random

class TextureManager {

    val asphaltTexId: Int by lazy(LazyThreadSafetyMode.NONE) { uploadBitmap(createAsphaltBitmap(), repeat = true) }
    val curbTexId: Int by lazy(LazyThreadSafetyMode.NONE) { uploadBitmap(createCurbBitmap(), repeat = true) }
    val checkerTexId: Int by lazy(LazyThreadSafetyMode.NONE) { uploadBitmap(createCheckerBitmap(), repeat = true) }
    val boostArrowTexId: Int by lazy(LazyThreadSafetyMode.NONE) { uploadBitmap(createBoostArrowBitmap(), repeat = false) }
    val chevronLeftTexId: Int by lazy(LazyThreadSafetyMode.NONE) { uploadBitmap(createChevronBitmap(left = true), repeat = false) }
    val chevronRightTexId: Int by lazy(LazyThreadSafetyMode.NONE) { uploadBitmap(createChevronBitmap(left = false), repeat = false) }
    val buildingFacadeTexId: Int by lazy(LazyThreadSafetyMode.NONE) { uploadBitmap(createBuildingFacadeBitmap(), repeat = true) }
    val cyberBillboardTexId: Int by lazy(LazyThreadSafetyMode.NONE) { uploadBitmap(createCyberBillboardBitmap(), repeat = false) }
    val copacabanaTexId: Int by lazy(LazyThreadSafetyMode.NONE) { uploadBitmap(createCopacabanaBitmap(), repeat = true) }
    val shadowTexId: Int by lazy(LazyThreadSafetyMode.NONE) { uploadBitmap(createCarUnderbodyShadowBitmap(), repeat = false) }
    val glowDiscTexId: Int by lazy(LazyThreadSafetyMode.NONE) { uploadBitmap(createSoftRadialBitmap(0xFFFFFFFF.toInt(), 0x00FFFFFF), repeat = false) }
    val headlightPoolTexId: Int by lazy(LazyThreadSafetyMode.NONE) { uploadBitmap(createHeadlightPoolBitmap(), repeat = false) }
    val waterPuddleTexId: Int by lazy(LazyThreadSafetyMode.NONE) { uploadBitmap(createWaterPuddleBitmap(), repeat = false) }
    val herbieDecalTexId: Int by lazy(LazyThreadSafetyMode.NONE) { uploadBitmap(createHerbieBitmap(), repeat = false) }
    val herbieDoorTexId: Int by lazy(LazyThreadSafetyMode.NONE) { uploadBitmap(createHerbieDoorBitmap(), repeat = false) }
    val fuscaPlateTexId: Int by lazy(LazyThreadSafetyMode.NONE) { uploadBitmap(createFuscaPlateBitmap(), repeat = false) }
    val racingStripeTexId: Int by lazy(LazyThreadSafetyMode.NONE) { uploadBitmap(createRacingStripeBitmap(), repeat = false) }
    val unoGrilleTexId: Int by lazy(LazyThreadSafetyMode.NONE) { uploadBitmap(createUnoGrilleBitmap(), repeat = false) }
    val unoTailTexId: Int by lazy(LazyThreadSafetyMode.NONE) { uploadBitmap(createUnoTailBitmap(), repeat = false) }
    val mysteryMachineSideTexId: Int by lazy(LazyThreadSafetyMode.NONE) { uploadBitmap(createMysteryMachineSideBitmap(), repeat = false) }
    val raceTaxiDoorTexId: Int by lazy(LazyThreadSafetyMode.NONE) { uploadBitmap(createRaceTaxiDoorBitmap(), repeat = false) }
    val astraTribalSideTexId: Int by lazy(LazyThreadSafetyMode.NONE) { uploadBitmap(createAstraTribalSideBitmap(), repeat = false) }
    val kombosaPlateTexId: Int by lazy(LazyThreadSafetyMode.NONE) { uploadBitmap(createKombosaPlateBitmap(), repeat = false) }
    val golfNextLevelSideTexId: Int by lazy(LazyThreadSafetyMode.NONE) { uploadBitmap(createGolfNextLevelSideBitmap(), repeat = false) }
    val golfNextLevelHoodTexId: Int by lazy(LazyThreadSafetyMode.NONE) { uploadBitmap(createGolfNextLevelHoodBitmap(), repeat = false) }
    val golfDarkShineSideTexId: Int by lazy(LazyThreadSafetyMode.NONE) { uploadBitmap(createGolfDarkShineSideBitmap(), repeat = false) }
    val golfDarkShineHoodTexId: Int by lazy(LazyThreadSafetyMode.NONE) { uploadBitmap(createGolfDarkShineHoodBitmap(), repeat = false) }
    val celtaRollCageRearTexId: Int by lazy(LazyThreadSafetyMode.NONE) { uploadBitmap(createCeltaRollCageRearBitmap(), repeat = false) }

    private val powerUpTexIds = mutableMapOf<PowerUpType, Int>()
    private val allTextures = mutableListOf<Int>()

    fun getPowerUpTexId(type: PowerUpType): Int =
        powerUpTexIds.getOrPut(type) { uploadBitmap(createPowerUpBadgeBitmap(type), repeat = false) }

    private fun uploadBitmap(bitmap: Bitmap, repeat: Boolean): Int {
        val ids = IntArray(1)
        GLES30.glGenTextures(1, ids, 0)
        val id = ids[0]
        allTextures.add(id)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, id)
        val wrap = if (repeat) GLES30.GL_REPEAT else GLES30.GL_CLAMP_TO_EDGE
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, wrap)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, wrap)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bitmap, 0)
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        bitmap.recycle()
        return id
    }

    private fun createAsphaltBitmap(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(34, 38, 46))
        val p = Paint()
        // Tire wear dark racing grooves
        p.shader = LinearGradient(0f, 0f, size.toFloat(), 0f,
            intArrayOf(
                Color.rgb(42, 46, 56), Color.rgb(26, 29, 36), Color.rgb(40, 44, 54),
                Color.rgb(40, 44, 54), Color.rgb(26, 29, 36), Color.rgb(42, 46, 56)
            ),
            floatArrayOf(0f, 0.24f, 0.44f, 0.56f, 0.76f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), p)
        p.shader = null

        val rng = Random(42)
        for (i in 0 until 1200) {
            val v = rng.nextInt(28, 78)
            p.color = Color.argb(95, v, v + 2, v + 7)
            val x = rng.nextFloat() * size
            val y = rng.nextFloat() * size
            c.drawRect(x, y, x + 2f, y + 2f, p)
        }
        // Crisp white edge lines
        p.color = Color.argb(230, 248, 250, 252)
        c.drawRect(4f, 0f, 11f, size.toFloat(), p)
        c.drawRect(size - 11f, 0f, size - 4f, size.toFloat(), p)
        // Amber Horizon Chase dashed center line
        p.color = Color.argb(235, 250, 204, 21)
        c.drawRect(size * 0.5f - 3f, 14f, size * 0.5f + 3f, 106f, p)
        c.drawRect(size * 0.5f - 3f, 142f, size * 0.5f + 3f, 234f, p)
        return bmp
    }

    private fun createCurbBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(64, 128, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint()
        p.color = Color.rgb(248, 250, 252)
        c.drawRect(0f, 0f, 64f, 64f, p)
        p.color = Color.rgb(225, 29, 72)
        c.drawRect(0f, 64f, 64f, 128f, p)
        p.color = Color.argb(50, 15, 23, 42)
        c.drawRect(0f, 0f, 8f, 128f, p)
        c.drawRect(56f, 0f, 64f, 128f, p)
        return bmp
    }

    private fun createCheckerBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint()
        val cell = 16f
        for (row in 0 until 8) {
            for (col in 0 until 8) {
                p.color = if ((row + col) % 2 == 0) Color.WHITE else Color.rgb(15, 23, 42)
                c.drawRect(col * cell, row * cell, (col + 1) * cell, (row + 1) * cell, p)
            }
        }
        return bmp
    }

    private fun createCopacabanaBitmap(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(241, 245, 249))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.rgb(24, 24, 27)
        for (band in -1..3) {
            val baseY = band * 85f
            val path = Path()
            for (x in 0..size step 8) {
                val y = baseY + sin(x / size.toFloat() * PI.toFloat() * 2f) * 26f
                if (x == 0) path.moveTo(x.toFloat(), y) else path.lineTo(x.toFloat(), y)
            }
            for (x in size downTo 0 step 8) {
                val y = baseY + 38f + sin(x / size.toFloat() * PI.toFloat() * 2f) * 26f
                path.lineTo(x.toFloat(), y)
            }
            path.close()
            c.drawPath(path, p)
        }
        return bmp
    }

    private fun createBoostArrowBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.TRANSPARENT)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        for (k in 0 until 3) {
            val yOff = 18f + k * 32f
            val path = Path().apply {
                moveTo(16f, yOff + 26f)
                lineTo(64f, yOff)
                lineTo(112f, yOff + 26f)
                lineTo(96f, yOff + 38f)
                lineTo(64f, yOff + 18f)
                lineTo(32f, yOff + 38f)
                close()
            }
            p.color = if (k == 0) Color.rgb(34, 211, 238) else if (k == 1) Color.rgb(56, 189, 248) else Color.rgb(250, 204, 21)
            c.drawPath(path, p)
        }
        return bmp
    }

    private fun createChevronBitmap(left: Boolean): Bitmap {
        val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(18, 22, 32))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.rgb(250, 204, 21)
        val path = Path()
        if (left) {
            path.moveTo(96f, 18f); path.lineTo(36f, 64f); path.lineTo(96f, 110f)
            path.lineTo(74f, 110f); path.lineTo(18f, 64f); path.lineTo(74f, 18f); path.close()
        } else {
            path.moveTo(32f, 18f); path.lineTo(92f, 64f); path.lineTo(32f, 110f)
            path.lineTo(54f, 110f); path.lineTo(110f, 64f); path.lineTo(54f, 18f); path.close()
        }
        c.drawPath(path, p)
        return bmp
    }

    private fun createBuildingFacadeBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(128, 256, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(24, 34, 52))
        val p = Paint()
        val rng = Random(99)
        for (row in 0 until 15) {
            for (col in 0 until 6) {
                val r = rng.nextFloat()
                p.color = when {
                    r < 0.14f -> Color.rgb(56, 189, 248)
                    r < 0.58f -> Color.rgb(253, 224, 101)
                    r < 0.65f -> Color.rgb(251, 146, 60)
                    else -> Color.rgb(12, 18, 32)
                }
                val x = 8f + col * 19.5f
                val y = 8f + row * 16.5f
                c.drawRect(x, y, x + 12f, y + 10f, p)
            }
        }
        return bmp
    }

    private fun createCyberBillboardBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(256, 128, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(0f, 0f, 256f, 128f, Color.rgb(14, 165, 233), Color.rgb(217, 70, 239), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, 256f, 128f, p)
        p.shader = null
        p.color = Color.argb(215, 10, 14, 28)
        c.drawRect(9f, 9f, 247f, 119f, p)
        p.color = Color.rgb(34, 211, 238)
        p.textSize = 36f
        p.typeface = Typeface.DEFAULT_BOLD
        p.textAlign = Paint.Align.CENTER
        c.drawText("NEO-SEUL", 128f, 58f, p)
        p.color = Color.rgb(244, 114, 182)
        p.textSize = 22f
        c.drawText("HORIZON APEX GP", 128f, 92f, p)
        return bmp
    }

    private fun createCarUnderbodyShadowBitmap(): Bitmap {
        val w = 128
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Soft outer chassis drop shadow (fast GPU/CPU gradient without BlurMaskFilter)
        p.shader = RadialGradient(w * 0.5f, h * 0.5f, h * 0.48f, Color.argb(215, 2, 4, 10), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        c.save()
        c.scale(1f, 0.55f, w * 0.5f, h * 0.5f)
        c.drawOval(RectF(8f, 12f, w - 8f, h - 12f), p)
        c.restore()
        // Sculpted dark core chassis footprint
        p.shader = RadialGradient(w * 0.5f, h * 0.5f, h * 0.36f, Color.argb(235, 0, 0, 0), Color.argb(60, 0, 0, 0), Shader.TileMode.CLAMP)
        c.drawRoundRect(RectF(24f, 34f, w - 24f, h - 34f), 20f, 28f, p)
        p.shader = null
        // 4 wheel contact dark patches
        p.color = Color.argb(230, 0, 0, 0)
        c.drawOval(RectF(14f, 44f, 36f, 82f), p)
        c.drawOval(RectF(w - 36f, 44f, w - 14f, 82f), p)
        c.drawOval(RectF(14f, h - 82f, 36f, h - 44f), p)
        c.drawOval(RectF(w - 36f, h - 82f, w - 14f, h - 44f), p)
        return bmp
    }

    private fun createSoftRadialBitmap(innerColor: Int, outerColor: Int): Bitmap {
        val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(64f, 64f, 62f, innerColor, outerColor, Shader.TileMode.CLAMP)
        c.drawCircle(64f, 64f, 62f, p)
        return bmp
    }

    private fun createWaterPuddleBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(64f, 64f, 58f,
            intArrayOf(Color.argb(215, 224, 242, 254), Color.argb(175, 56, 189, 248), Color.argb(0, 2, 132, 199)),
            floatArrayOf(0f, 0.65f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(64f, 64f, 58f, p)
        p.shader = null
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3f
        p.color = Color.argb(180, 240, 249, 255)
        c.drawCircle(64f, 64f, 44f, p)
        c.drawCircle(52f, 52f, 20f, p)
        return bmp
    }

    private fun createHeadlightPoolBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(64f, 124f, 64f, 4f, Color.argb(185, 255, 250, 218), Color.argb(0, 255, 250, 218), Shader.TileMode.CLAMP)
        val path = Path().apply {
            moveTo(44f, 124f); lineTo(84f, 124f); lineTo(124f, 4f); lineTo(4f, 4f); close()
        }
        c.drawPath(path, p)
        return bmp
    }

    private fun createHerbieBitmap(): Bitmap {
        val sz = 256
        val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.TRANSPARENT)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Iconic offset red-white-blue racing stripes running full hood length (matches reference photo!)
        p.color = Color.rgb(210, 32, 39)   // thin crimson stripe
        c.drawRect(102f, 0f, 114f, sz.toFloat(), p)
        p.color = Color.rgb(245, 247, 250) // bright white center gap
        c.drawRect(114f, 0f, 128f, sz.toFloat(), p)
        p.color = Color.rgb(29, 53, 138)   // wider royal navy stripe
        c.drawRect(128f, 0f, 152f, sz.toFloat(), p)

        // Centered white roundel with crisp black outline & slightly slanted bold "53"
        val cx = 128f
        val cy = 116f
        val r = 56f
        p.color = Color.rgb(246, 248, 251)
        c.drawCircle(cx, cy, r, p)
        p.color = Color.rgb(18, 20, 26)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 5f
        c.drawCircle(cx, cy, r - 2f, p)

        c.save()
        c.skew(-0.14f, 0f)
        p.style = Paint.Style.FILL
        p.color = Color.rgb(14, 16, 22)
        p.textSize = 68f
        p.typeface = Typeface.DEFAULT_BOLD
        p.textAlign = Paint.Align.CENTER
        c.drawText("53", cx + 14f, cy + 23f, p)
        c.restore()
        return bmp
    }

    private fun createHerbieDoorBitmap(): Bitmap {
        val sz = 128
        val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.TRANSPARENT)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.rgb(246, 248, 251)
        c.drawCircle(64f, 64f, 54f, p)
        p.color = Color.rgb(18, 20, 26)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 4.5f
        c.drawCircle(64f, 64f, 52f, p)
        p.style = Paint.Style.FILL
        p.color = Color.rgb(14, 16, 22)
        p.textSize = 62f
        p.typeface = Typeface.DEFAULT_BOLD
        p.textAlign = Paint.Align.CENTER
        c.drawText("53", 64f, 86f, p)
        return bmp
    }

    private fun createFuscaPlateBitmap(): Bitmap {
        val w = 256
        val h = 88
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // White Mercosul plate base
        p.color = Color.rgb(241, 245, 249)
        c.drawRoundRect(RectF(2f, 2f, w - 2f, h - 2f), 8f, 8f, p)
        // Top Mercosul royal blue bar
        p.color = Color.rgb(22, 58, 138)
        c.drawRoundRect(RectF(2f, 2f, w - 2f, 24f), 8f, 8f, p)
        c.drawRect(2f, 12f, w - 2f, 25f, p)
        // BRASIL label & mini flag
        p.color = Color.WHITE
        p.textSize = 14f
        p.typeface = Typeface.DEFAULT_BOLD
        p.textAlign = Paint.Align.CENTER
        c.drawText("BRASIL", w * 0.5f, 18f, p)
        p.color = Color.rgb(22, 163, 74)
        c.drawRect(w - 32f, 6f, w - 10f, 20f, p)
        p.color = Color.rgb(250, 204, 21)
        c.drawCircle(w - 21f, 13f, 4.5f, p)
        // Outer dark border
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3f
        p.color = Color.rgb(30, 41, 59)
        c.drawRoundRect(RectF(3f, 3f, w - 3f, h - 3f), 7f, 7f, p)
        // Plate registration number RLS1A20
        p.style = Paint.Style.FILL
        p.color = Color.rgb(15, 23, 42)
        p.textSize = 44f
        p.letterSpacing = 0.06f
        c.drawText("RLS1A20", w * 0.5f + 4f, 69f, p)
        return bmp
    }

    private fun createRacingStripeBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.TRANSPARENT)
        val p = Paint()
        p.color = Color.argb(242, 248, 250, 252)
        c.drawRect(44f, 0f, 58f, 128f, p)
        c.drawRect(70f, 0f, 84f, 128f, p)
        return bmp
    }

    private fun createUnoGrilleBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(128, 64, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(24, 24, 27))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.rgb(15, 23, 42)
        for (row in 0 until 4) {
            c.drawRect(6f, 10f + row * 12f, 122f, 16f + row * 12f, p)
        }
        // Classic 5 slanted Fiat/Uno silver bars
        p.color = Color.rgb(226, 232, 240)
        p.strokeWidth = 4.5f
        for (i in 0 until 5) {
            val x = 36f + i * 13f
            c.drawLine(x - 6f, 50f, x + 6f, 14f, p)
        }
        return bmp
    }

    private fun createUnoTailBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint()
        p.color = Color.rgb(239, 68, 68); c.drawRect(0f, 0f, 64f, 22f, p)
        p.color = Color.rgb(245, 158, 11); c.drawRect(0f, 22f, 64f, 44f, p)
        p.color = Color.rgb(241, 245, 249); c.drawRect(0f, 44f, 64f, 64f, p)
        p.color = Color.rgb(24, 24, 27); p.style = Paint.Style.STROKE; p.strokeWidth = 3f
        c.drawRect(1.5f, 1.5f, 62.5f, 62.5f, p)
        return bmp
    }

    private fun createMysteryMachineSideBitmap(): Bitmap {
        val w = 512
        val h = 160
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        // Turquoise base
        c.drawColor(Color.rgb(6, 182, 212))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Wavy lime-green Mystery Machine band across the side
        val wave = Path().apply {
            moveTo(0f, 16f)
            lineTo(w.toFloat(), 16f)
            lineTo(w.toFloat(), 96f)
            cubicTo(w * 0.78f, 54f, w * 0.68f, 148f, w * 0.50f, 148f)
            cubicTo(w * 0.30f, 148f, w * 0.22f, 56f, 0f, 82f)
            close()
        }
        p.color = Color.rgb(132, 204, 22)
        c.drawPath(wave, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 4f
        p.color = Color.rgb(15, 23, 42)
        c.drawPath(wave, p)

        // Orange 5-petal hippie flowers at front & rear quarters
        fun drawFlower(fx: Float, fy: Float, r: Float) {
            p.style = Paint.Style.FILL
            p.color = Color.rgb(249, 115, 22)
            for (k in 0 until 5) {
                val ang = k * PI.toFloat() * 0.4f - 0.3f
                val px = fx + cos(ang) * r * 0.78f
                val py = fy + sin(ang) * r * 0.78f
                c.drawCircle(px, py, r * 0.56f, p)
            }
            p.style = Paint.Style.STROKE
            p.strokeWidth = 3f
            p.color = Color.rgb(15, 23, 42)
            c.drawCircle(fx, fy, r * 0.22f, p)
            p.style = Paint.Style.FILL
            p.color = Color.rgb(132, 204, 22)
            c.drawCircle(fx, fy, r * 0.22f, p)
        }
        drawFlower(78f, 68f, 24f)
        drawFlower(432f, 78f, 26f)

        // Stylized "THE MYSTERY MACHINE" badge text in center
        p.style = Paint.Style.FILL
        p.textAlign = Paint.Align.CENTER
        p.typeface = Typeface.DEFAULT_BOLD
        p.color = Color.rgb(15, 23, 42)
        p.textSize = 26f
        c.drawText("THE MYSTERY", w * 0.5f + 2f, 76f, p)
        c.drawText("MACHINE", w * 0.5f + 2f, 108f, p)
        p.color = Color.rgb(249, 115, 22)
        c.drawText("THE MYSTERY", w * 0.5f, 74f, p)
        c.drawText("MACHINE", w * 0.5f, 106f, p)
        return bmp
    }

    private fun createRaceTaxiDoorBitmap(): Bitmap {
        val sz = 128
        val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.TRANSPARENT)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.rgb(248, 250, 252)
        c.drawCircle(64f, 64f, 54f, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 4.5f
        p.color = Color.rgb(17, 24, 39)
        c.drawCircle(64f, 64f, 51f, p)
        c.save()
        c.skew(-0.12f, 0f)
        p.style = Paint.Style.FILL
        p.color = Color.rgb(17, 24, 39)
        p.textSize = 72f
        p.typeface = Typeface.DEFAULT_BOLD
        p.textAlign = Paint.Align.CENTER
        c.drawText("5", 72f, 90f, p)
        c.restore()
        return bmp
    }

    private fun createAstraTribalSideBitmap(): Bitmap {
        val w = 512
        val h = 160
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.TRANSPARENT)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(0f, 0f, w.toFloat(), 0f, Color.rgb(29, 78, 216), Color.rgb(56, 189, 248), Shader.TileMode.CLAMP)
        val blades = listOf(
            Path().apply {
                moveTo(30f, 96f); quadTo(180f, 44f, 470f, 52f); quadTo(270f, 78f, 440f, 118f); quadTo(210f, 96f, 64f, 124f); close()
            },
            Path().apply {
                moveTo(110f, 54f); quadTo(250f, 18f, 488f, 24f); quadTo(340f, 48f, 420f, 66f); quadTo(250f, 52f, 110f, 54f); close()
            },
            Path().apply {
                moveTo(80f, 134f); quadTo(220f, 112f, 385f, 136f); quadTo(255f, 146f, 120f, 148f); close()
            }
        )
        for (path in blades) c.drawPath(path, p)
        p.shader = null
        p.style = Paint.Style.STROKE
        p.strokeWidth = 2.5f
        p.color = Color.rgb(15, 23, 42)
        for (path in blades) c.drawPath(path, p)
        return bmp
    }

    private fun createKombosaPlateBitmap(): Bitmap {
        val w = 256
        val h = 88
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.rgb(250, 204, 21)
        c.drawRoundRect(RectF(2f, 2f, w - 2f, h - 2f), 8f, 8f, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 4f
        p.color = Color.rgb(24, 24, 27)
        c.drawRoundRect(RectF(4f, 4f, w - 4f, h - 4f), 7f, 7f, p)
        p.style = Paint.Style.FILL
        p.color = Color.rgb(15, 18, 24)
        p.textSize = 44f
        p.typeface = Typeface.DEFAULT_BOLD
        p.textAlign = Paint.Align.CENTER
        p.letterSpacing = 0.05f
        c.drawText("KOMBOSA", w * 0.5f, 62f, p)
        return bmp
    }

    private fun createGolfNextLevelSideBitmap(): Bitmap {
        val w = 512
        val h = 160
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.TRANSPARENT)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Left of texture = front (+Z), Right of texture = rear (-Z): chevrons point forward (left)
        val chevrons = listOf(
            Pair(90f, Color.rgb(100, 116, 139)),
            Pair(185f, Color.rgb(24, 28, 36)),
            Pair(280f, Color.rgb(20, 24, 30))
        )
        for ((xStart, fillCol) in chevrons) {
            val path = Path().apply {
                moveTo(xStart + 58f, 10f)
                lineTo(xStart, 80f)
                lineTo(xStart + 58f, 150f)
                lineTo(xStart + 106f, 150f)
                lineTo(xStart + 48f, 80f)
                lineTo(xStart + 106f, 10f)
                close()
            }
            p.style = Paint.Style.FILL
            p.color = fillCol
            c.drawPath(path, p)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 4f
            p.color = Color.rgb(220, 38, 38)
            c.drawLine(xStart + 58f, 10f, xStart, 80f, p)
            c.drawLine(xStart, 80f, xStart + 58f, 150f, p)
        }
        // Solid gloss-black rear quarter wrap matching Next Level 2018 photo
        p.style = Paint.Style.FILL
        p.color = Color.rgb(17, 20, 26)
        val rearWrap = Path().apply {
            moveTo(410f, 0f)
            lineTo(w.toFloat(), 0f)
            lineTo(w.toFloat(), h.toFloat())
            lineTo(356f, h.toFloat())
            close()
        }
        c.drawPath(rearWrap, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 4.5f
        p.color = Color.rgb(220, 38, 38)
        c.drawLine(410f, 0f, 356f, h.toFloat(), p)
        return bmp
    }

    private fun createGolfNextLevelHoodBitmap(): Bitmap {
        val sz = 128
        val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.TRANSPARENT)
        val p = Paint()
        p.color = Color.rgb(71, 85, 105)
        c.drawRect(56f, 0f, 70f, sz.toFloat(), p)
        p.color = Color.rgb(220, 38, 38)
        c.drawRect(71f, 0f, 76f, sz.toFloat(), p)
        return bmp
    }

    private fun createGolfDarkShineSideBitmap(): Bitmap {
        val w = 512
        val h = 160
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.TRANSPARENT)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val neonYellow = Color.rgb(234, 212, 24)
        p.color = neonYellow
        // Slanted diagonal stripe across door + rear quarter wrap (photo 4)
        val stripe1 = Path().apply {
            moveTo(190f, 16f)
            lineTo(234f, 16f)
            lineTo(314f, h.toFloat())
            lineTo(266f, h.toFloat())
            close()
        }
        c.drawPath(stripe1, p)
        val rearQuarter = Path().apply {
            moveTo(310f, 0f)
            lineTo(w.toFloat(), 0f)
            lineTo(w.toFloat(), h.toFloat())
            lineTo(382f, h.toFloat())
            close()
        }
        c.drawPath(rearQuarter, p)
        // Thin horizontal yellow beltline dash + rocker trim
        c.drawRect(70f, 44f, 340f, 54f, p)
        c.drawRect(130f, 134f, 390f, 148f, p)
        return bmp
    }

    private fun createGolfDarkShineHoodBitmap(): Bitmap {
        val sz = 128
        val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.TRANSPARENT)
        val p = Paint()
        p.color = Color.rgb(234, 212, 24)
        c.drawRect(44f, 0f, 58f, sz.toFloat(), p)
        c.drawRect(66f, 0f, 78f, sz.toFloat(), p)
        return bmp
    }

    private fun createCeltaRollCageRearBitmap(): Bitmap {
        val w = 256
        val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.TRANSPARENT)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Yellow tubular X-brace + top hoop visible inside rear Celta hatch window (photo 5)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 11f
        p.strokeCap = Paint.Cap.ROUND
        p.color = Color.argb(215, 250, 204, 21)
        c.drawLine(46f, 18f, 210f, 114f, p)
        c.drawLine(210f, 18f, 46f, 114f, p)
        p.strokeWidth = 10f
        c.drawLine(36f, 18f, 220f, 18f, p)
        c.drawLine(38f, 18f, 30f, 116f, p)
        c.drawLine(218f, 18f, 226f, 116f, p)
        return bmp
    }

    private fun createPowerUpBadgeBitmap(type: PowerUpType): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.TRANSPARENT)
        c.scale(0.5f, 0.5f)
        val cx = 128f
        val cy = 128f

        val (coreColor, rimColor, glowColor) = when (type) {
            PowerUpType.NITRO -> Triple(Color.rgb(249, 115, 22), Color.rgb(254, 215, 170), Color.rgb(124, 45, 18))
            PowerUpType.SHUNT -> Triple(Color.rgb(239, 68, 68), Color.rgb(254, 202, 202), Color.rgb(127, 29, 29))
            PowerUpType.BARGE -> Triple(Color.rgb(234, 179, 8), Color.rgb(254, 240, 138), Color.rgb(113, 63, 18))
            PowerUpType.SHIELD -> Triple(Color.rgb(59, 130, 246), Color.rgb(191, 219, 254), Color.rgb(30, 58, 138))
            PowerUpType.BOLT -> Triple(Color.rgb(217, 70, 239), Color.rgb(245, 208, 254), Color.rgb(112, 26, 117))
            PowerUpType.MINE -> Triple(Color.rgb(225, 29, 72), Color.rgb(253, 164, 175), Color.rgb(136, 19, 55))
            PowerUpType.REPAIR -> Triple(Color.rgb(16, 185, 129), Color.rgb(167, 243, 208), Color.rgb(6, 78, 59))
            PowerUpType.SNOWBALL -> Triple(Color.rgb(56, 189, 248), Color.rgb(224, 242, 254), Color.rgb(12, 74, 110))
        }

        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Outer radial halo
        p.shader = RadialGradient(cx, cy, cx * 0.96f,
            intArrayOf(Color.argb(235, Color.red(glowColor), Color.green(glowColor), Color.blue(glowColor)), Color.argb(180, Color.red(coreColor), Color.green(coreColor), Color.blue(coreColor)), Color.TRANSPARENT),
            floatArrayOf(0.55f, 0.80f, 1.0f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(cx, cy, cx * 0.96f, p)
        p.shader = null

        // Clean circular Blur-style medallion body
        p.shader = RadialGradient(cx, cy - 18f, cx * 0.72f, coreColor, Color.rgb(10, 15, 28), Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, cx * 0.72f, p)
        p.shader = null

        // Crisp neon medallion border
        p.style = Paint.Style.STROKE
        p.strokeWidth = 9f
        p.color = rimColor
        c.drawCircle(cx, cy, cx * 0.72f, p)
        p.strokeWidth = 3f
        p.color = Color.argb(140, 255, 255, 255)
        c.drawCircle(cx, cy, cx * 0.62f, p)

        // Custom Vector Glyph per PowerUp (zero ASCII text!)
        p.style = Paint.Style.FILL
        p.color = Color.WHITE
        when (type) {
            PowerUpType.NITRO -> {
                // Twin-chevron jet flames
                val f1 = Path().apply {
                    moveTo(cx, 54f); lineTo(180f, 114f); lineTo(156f, 134f); lineTo(cx, 88f); lineTo(100f, 134f); lineTo(76f, 114f); close()
                }
                val f2 = Path().apply {
                    moveTo(cx, 108f); lineTo(184f, 172f); lineTo(158f, 192f); lineTo(cx, 144f); lineTo(98f, 192f); lineTo(72f, 172f); close()
                }
                c.drawPath(f1, p)
                p.color = Color.rgb(254, 240, 138)
                c.drawPath(f2, p)
            }
            PowerUpType.SHUNT -> {
                // Homing rocket silhouette + crosshair ticks
                val rocket = Path().apply {
                    moveTo(cx, 54f); lineTo(160f, 106f); lineTo(150f, 166f); lineTo(182f, 196f)
                    lineTo(140f, 186f); lineTo(cx, 200f); lineTo(116f, 186f); lineTo(74f, 196f)
                    lineTo(106f, 166f); lineTo(96f, 106f); close()
                }
                c.drawPath(rocket, p)
                p.style = Paint.Style.STROKE; p.strokeWidth = 6f; p.color = Color.rgb(254, 202, 202)
                c.drawCircle(cx, cy, 48f, p)
            }
            PowerUpType.BARGE -> {
                // Shockwave burst star + concentric blast ring
                val star = Path()
                for (i in 0 until 16) {
                    val r = if (i % 2 == 0) 68f else 32f
                    val ang = (i * PI.toFloat() / 8f) - PI.toFloat() * 0.5f
                    val px = cx + cos(ang) * r; val py = cy + sin(ang) * r
                    if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
                }
                star.close()
                c.drawPath(star, p)
                p.color = Color.rgb(234, 179, 8)
                c.drawCircle(cx, cy, 20f, p)
            }
            PowerUpType.SHIELD -> {
                // Crest buckler shield + inner cross glint
                val shield = Path().apply {
                    moveTo(cx, 58f); lineTo(186f, 84f); lineTo(176f, 152f); lineTo(cx, 204f); lineTo(80f, 152f); lineTo(70f, 84f); close()
                }
                c.drawPath(shield, p)
                p.color = Color.rgb(59, 130, 246)
                c.drawRect(cx - 8f, 92f, cx + 8f, 166f, p)
                c.drawRect(94f, 118f, 162f, 134f, p)
            }
            PowerUpType.BOLT -> {
                // Triple lightning prongs
                for (offsetX in floatArrayOf(-38f, 0f, 38f)) {
                    val s = if (offsetX == 0f) 1f else 0.78f
                    val bx = cx + offsetX
                    val bolt = Path().apply {
                        moveTo(bx + 14f * s, 56f + (1f - s) * 35f)
                        lineTo(bx - 18f * s, 124f)
                        lineTo(bx + 4f * s, 124f)
                        lineTo(bx - 14f * s, 198f - (1f - s) * 35f)
                        lineTo(bx + 22f * s, 116f)
                        lineTo(bx - 2f * s, 116f)
                        close()
                    }
                    c.drawPath(bolt, p)
                }
            }
            PowerUpType.MINE -> {
                // Spiked naval mine silhouette
                c.drawCircle(cx, cy, 42f, p)
                p.strokeWidth = 12f; p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND
                for (i in 0 until 8) {
                    val ang = i * PI.toFloat() * 0.25f
                    c.drawLine(cx + cos(ang) * 36f, cy + sin(ang) * 36f, cx + cos(ang) * 68f, cy + sin(ang) * 68f, p)
                }
                p.style = Paint.Style.FILL; p.color = Color.rgb(225, 29, 72)
                c.drawCircle(cx, cy, 16f, p)
            }
            PowerUpType.REPAIR -> {
                // Bold rounded medical repair cross
                c.drawRoundRect(RectF(cx - 20f, 68f, cx + 20f, 188f), 10f, 10f, p)
                c.drawRoundRect(RectF(68f, cy - 20f, 188f, cy + 20f), 10f, 10f, p)
            }
            PowerUpType.SNOWBALL -> {
                // Crisp 6-branch crystalline snowflake
                p.style = Paint.Style.STROKE; p.strokeWidth = 10f; p.strokeCap = Paint.Cap.ROUND
                for (i in 0 until 3) {
                    val ang = i * PI.toFloat() / 3f
                    val dx = cos(ang) * 64f; val dy = sin(ang) * 64f
                    c.drawLine(cx - dx, cy - dy, cx + dx, cy + dy, p)
                }
                p.strokeWidth = 7f
                for (i in 0 until 6) {
                    val ang = i * PI.toFloat() / 3f
                    val tx = cx + cos(ang) * 44f; val ty = cy + sin(ang) * 44f
                    c.drawLine(tx, ty, tx + cos(ang + 0.7f) * 20f, ty + sin(ang + 0.7f) * 20f, p)
                    c.drawLine(tx, ty, tx + cos(ang - 0.7f) * 20f, ty + sin(ang - 0.7f) * 20f, p)
                }
                p.style = Paint.Style.FILL
                c.drawCircle(cx, cy, 14f, p)
            }
        }
        return bmp
    }

    fun dispose() {
        if (allTextures.isNotEmpty()) {
            GLES30.glDeleteTextures(allTextures.size, allTextures.toIntArray(), 0)
            allTextures.clear()
        }
    }
}
