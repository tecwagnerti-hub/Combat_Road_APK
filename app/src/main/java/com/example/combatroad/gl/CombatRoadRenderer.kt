package com.example.combatroad.gl

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.os.SystemClock
import com.example.combatroad.game.*
import com.example.combatroad.model.*
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin

class CombatRoadRenderer(
    private val engine: CombatRoadEngine
) : GLSurfaceView.Renderer {

    private lateinit var litShader: ShaderProgram
    private lateinit var unlitShader: ShaderProgram
    private lateinit var skyShader: ShaderProgram
    private lateinit var quadShader: ShaderProgram

    private lateinit var textures: TextureManager
    private lateinit var carBuilder: CarBuilder
    private lateinit var trackBuilder: TrackBuilder
    private var powerUpVisuals: PowerUpVisualBuilder? = null
    private lateinit var mirrorFbo: FrameBufferObject
    private lateinit var screenQuad: ScreenQuad

    private var trackMeshes: BuiltTrackMeshes? = null
    @Volatile private var pendingTrackRebuild: Pair<TrackSpec, BuiltTrack>? = null

    private var screenWidth = 1280
    private var screenHeight = 720
    private var lastFrameNs = 0L

    fun requestTrackMeshesRebuild(spec: TrackSpec, track: BuiltTrack) {
        pendingTrackRebuild = spec to track
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_BACK)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)

        litShader = ShaderProgram(Shaders.LIT_VERTEX, Shaders.LIT_FRAGMENT, "Lit")
        unlitShader = ShaderProgram(Shaders.UNLIT_VERTEX, Shaders.UNLIT_FRAGMENT, "Unlit")
        skyShader = ShaderProgram(Shaders.SKY_VERTEX, Shaders.SKY_FRAGMENT, "Sky")
        quadShader = ShaderProgram(Shaders.QUAD_VERTEX, Shaders.QUAD_FRAGMENT, "Quad")

        textures = TextureManager()
        carBuilder = CarBuilder(textures)
        trackBuilder = TrackBuilder(textures)
        mirrorFbo = FrameBufferObject(512, 160)
        screenQuad = ScreenQuad()

        if (!engine.showcaseMode) {
            powerUpVisuals = PowerUpVisualBuilder(textures)
            trackMeshes = trackBuilder.buildTrackMeshes(engine.currentTrackSpec, engine.builtTrack)
        }
        lastFrameNs = SystemClock.elapsedRealtimeNanos()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        screenWidth = width.coerceAtLeast(1)
        screenHeight = height.coerceAtLeast(1)
        engine.surfaceWidthPx = screenWidth
        engine.surfaceHeightPx = screenHeight
        GLES30.glViewport(0, 0, screenWidth, screenHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        val nowNs = SystemClock.elapsedRealtimeNanos()
        val dt = if (lastFrameNs == 0L) 0.016f else ((nowNs - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = nowNs

        engine.stepFrame(dt)

        if (!engine.showcaseMode) {
            if (powerUpVisuals == null) {
                powerUpVisuals = PowerUpVisualBuilder(textures)
            }
            val rebuild = pendingTrackRebuild
            if (rebuild != null) {
                pendingTrackRebuild = null
                trackMeshes?.dispose()
                trackMeshes = trackBuilder.buildTrackMeshes(rebuild.first, rebuild.second)
            } else if (trackMeshes == null) {
                trackMeshes = trackBuilder.buildTrackMeshes(engine.currentTrackSpec, engine.builtTrack)
            }
        }

        GLES30.glDisable(GLES30.GL_SCISSOR_TEST)
        GLES30.glClearColor(0.04f, 0.06f, 0.1f, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        if (engine.showcaseMode) {
            renderShowcaseFrame()
        } else if (engine.raceMode == RaceMode.SPLIT) {
            renderSplitScreenFrame(dt)
        } else {
            renderSinglePlayerFrame(dt)
        }
    }

    private fun renderShowcaseFrame() {
        val cars = engine.showcaseCars.toList()
        if (cars.isEmpty()) return
        val count = if (engine.showcaseSplitMode) cars.size.coerceIn(2, 4) else 1
        val dummyVps = if (count == 1) {
            listOf(SplitScreenHelper.ViewportRect(0, 0f, 0f, 1f, 1f, false))
        } else {
            SplitScreenHelper.buildGlViewports(engine.splitConfig.copy(playerCount = count, mobileTabletopNoGamepad = false))
        }
        val t = SystemClock.uptimeMillis() / 1000f

        GLES30.glEnable(GLES30.GL_SCISSOR_TEST)
        for (vpIdx in dummyVps.indices) {
            val vp = dummyVps[vpIdx]
            val vx = (vp.normLeft * screenWidth).toInt()
            val vy = (vp.normTop * screenHeight).toInt()
            val vw = (vp.normWidth * screenWidth).toInt().coerceAtLeast(1)
            val vh = (vp.normHeight * screenHeight).toInt().coerceAtLeast(1)
            GLES30.glViewport(vx, vy, vw, vh)
            GLES30.glScissor(vx, vy, vw, vh)
            GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

            val aspect = vw.toFloat() / vh.toFloat()
            val cam = engine.computeShowcaseCamera(aspect, vpIdx, count)
            val spec = cars.getOrElse(vpIdx) { cars.first() }
            val env = engine.getEnvironmentLighting(null)
            bindLightingUniforms(env, cam)

            trackBuilder.drawSky(
                skyShader, cam.viewProjMatrix,
                cam.posX, cam.posY, cam.posZ,
                env.skyTopHex, env.skyHorizonHex,
                env.sunDirX, env.sunDirY, env.sunDirZ,
                env.sunColorHex, env.sunIntensity, env.nightFactor
            )
            trackBuilder.drawStudioGarage(litShader, cam.viewProjMatrix, t, spec.accentHex)

            val fakeRacer = RacerState(
                id = "showcase_$vpIdx",
                name = spec.name,
                isPlayer = true,
                carSpec = spec,
                colorHex = spec.primaryHex,
                y = 0.17f,
                heading = t * 0.25f
            )
            if (Catalog.getBeetleSkin(spec) == BeetleSkin.BUMBLEBEE) {
                fakeRacer.bumblebeeBotRatio = (0.5f + 0.5f * sin(t * 0.9f)).coerceIn(0f, 1f)
            }
            carBuilder.drawCar(
                litShader, unlitShader, fakeRacer,
                cam.viewProjMatrix, false, t * 2.5f, 0.22f, t,
                bumblebeeRatio = fakeRacer.bumblebeeBotRatio, isInTunnelOrNight = false
            )
        }
        GLES30.glDisable(GLES30.GL_SCISSOR_TEST)
    }

    private fun renderSinglePlayerFrame(dt: Float) {
        val p0 = engine.racers.firstOrNull { it.isPlayer && it.playerIndex == 0 }
        val env = engine.getEnvironmentLighting(p0)

        // 1. Optional Rearview Mirror FBO Pass
        val mirrorRect = engine.mirrorRectPx
        val drawMirror = p0 != null && engine.phase == GamePhase.PLAYING && mirrorRect.width > 12f && mirrorRect.height > 12f
        if (drawMirror && p0 != null) {
            mirrorFbo.bind()
            GLES30.glEnable(GLES30.GL_SCISSOR_TEST)
            GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
            val mAspect = mirrorFbo.width.toFloat() / mirrorFbo.height.toFloat()
            val mirrorCam = engine.computeRearviewMirrorCamera(p0, mAspect)
            renderWorldPass(mirrorCam, env, activePlayer = p0, isMirrorPass = true)
            GLES30.glDisable(GLES30.GL_SCISSOR_TEST)
            mirrorFbo.unbind(screenWidth, screenHeight)
        }

        // 2. Main Single-Player Pass
        GLES30.glViewport(0, 0, screenWidth, screenHeight)
        val aspect = screenWidth.toFloat() / screenHeight.toFloat()
        val mainCam = engine.computeViewportCamera(0, aspect, flipped180 = false, dt = dt)
        renderWorldPass(mainCam, env, activePlayer = p0, isMirrorPass = false)

        // 3. Blit Mirror Texture into exact Compose MirrorFrame rectangle with horizontal flip
        if (drawMirror) {
            blitMirrorOverlay(mirrorRect)
        }
    }

    private fun renderSplitScreenFrame(dt: Float) {
        val glVps = SplitScreenHelper.buildGlViewports(engine.splitConfig)
        GLES30.glEnable(GLES30.GL_SCISSOR_TEST)
        for (vp in glVps) {
            val player = engine.racers.firstOrNull { it.isPlayer && it.playerIndex == vp.playerIndex }
            val env = engine.getEnvironmentLighting(player)
            val vx = (vp.normLeft * screenWidth).toInt()
            val vy = (vp.normTop * screenHeight).toInt()
            val vw = (vp.normWidth * screenWidth).toInt().coerceAtLeast(1)
            val vh = (vp.normHeight * screenHeight).toInt().coerceAtLeast(1)
            GLES30.glViewport(vx, vy, vw, vh)
            GLES30.glScissor(vx, vy, vw, vh)
            GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

            val aspect = vw.toFloat() / vh.toFloat()
            val cam = engine.computeViewportCamera(vp.playerIndex, aspect, vp.flipped180, dt)
            renderWorldPass(cam, env, activePlayer = player, isMirrorPass = false)
        }
        GLES30.glDisable(GLES30.GL_SCISSOR_TEST)
    }

    private fun renderWorldPass(
        cam: CameraTransform,
        env: EnvironmentLighting,
        activePlayer: RacerState?,
        isMirrorPass: Boolean
    ) {
        bindLightingUniforms(env, cam)

        trackBuilder.drawSky(
            skyShader, cam.viewProjMatrix,
            cam.posX, cam.posY, cam.posZ,
            env.skyTopHex, env.skyHorizonHex,
            env.sunDirX, env.sunDirY, env.sunDirZ,
            env.sunColorHex, env.sunIntensity, env.nightFactor
        )

        val maxDrawDist = when {
            isMirrorPass -> 215f
            engine.currentWeather == WeatherType.FOG -> 165f
            engine.currentWeather == WeatherType.SANDSTORM || engine.currentWeather == WeatherType.STORM -> 240f
            else -> 365f
        }

        trackMeshes?.let { tm ->
            trackBuilder.drawTrack(
                litShader, unlitShader, tm, cam.viewProjMatrix,
                engine.countdownStep, engine.countdownLabel, engine.raceTime,
                camX = cam.posX, camY = cam.posY, camZ = cam.posZ,
                fwdX = cam.fwdX, fwdY = cam.fwdY, fwdZ = cam.fwdZ,
                maxDrawDist = maxDrawDist, hasCamFilter = true
            )
        }

        val camPosArr = floatArrayOf(cam.posX, cam.posY, cam.posZ)
        val camRightArr = floatArrayOf(cam.rightX, cam.rightY, cam.rightZ)
        val camUpArr = floatArrayOf(cam.upX, cam.upY, cam.upZ)

        val puv = powerUpVisuals
        puv?.drawPickups(litShader, unlitShader, engine.pickups, cam.viewProjMatrix, camPosArr, engine.raceTime)
        puv?.drawCareerRings(litShader, engine.careerRings, cam.viewProjMatrix, engine.raceTime)
        puv?.drawRuralAnimals(litShader, engine.ruralAnimals, cam.viewProjMatrix)

        val darkRoad = env.headlightStrength > 0.25f
        val maxCarDistSq = maxDrawDist * maxDrawDist
        for (tc in engine.trafficCars) {
            val dx = tc.x - cam.posX; val dz = tc.z - cam.posZ
            if (dx * dx + dz * dz > maxCarDistSq) continue
            val fakeRacer = RacerState(
                id = "tc_${tc.id}", name = "", isPlayer = false, carSpec = tc.spec, colorHex = tc.colorHex,
                x = tc.x, y = tc.y, z = tc.z, heading = tc.heading, wheelSpin = tc.wheelSpin,
                bumpTiltZ = tc.bumpTiltZ, bumpPitchX = tc.bumpPitchX,
                hitFlashTimer = tc.hitFlashTimer, wreckTimer = tc.wreckTimer,
                rolloverAngleZ = tc.rolloverAngleZ, rolloverAngleX = tc.rolloverAngleX
            )
            carBuilder.drawCar(litShader, unlitShader, fakeRacer, cam.viewProjMatrix, false, tc.wheelSpin, 0f, engine.raceTime, isInTunnelOrNight = false)
        }

        for (r in engine.racers) {
            if (isMirrorPass && activePlayer != null && r.id == activePlayer.id) continue
            if (!isMirrorPass && activePlayer != null && r.id == activePlayer.id &&
                engine.cameraModes[activePlayer.playerIndex.coerceIn(0, 3)] == CameraMode.BUMPER
            ) continue
            val dx = r.x - cam.posX; val dz = r.z - cam.posZ
            if (dx * dx + dz * dz > maxCarDistSq) continue
            val braking = r.isPlayer && (engine.touchStates[r.playerIndex].brake || engine.splitTouchButtons[r.playerIndex].brake)
            carBuilder.drawCar(
                litShader, unlitShader, r, cam.viewProjMatrix, braking,
                r.wheelSpin, r.steerAngle, engine.raceTime, r.bumblebeeBotRatio,
                isInTunnelOrNight = darkRoad && (r.isPlayer || r.isPolice)
            )
        }

        puv?.drawProjectiles(litShader, unlitShader, engine.projectiles, cam.viewProjMatrix, engine.raceTime)

        if (!isMirrorPass && activePlayer != null && engine.phase == GamePhase.PLAYING && puv != null) {
            val target = engine.getTargetForPlayer(activePlayer)
            val activeSlotType = activePlayer.slots[activePlayer.activeSlot]
            if (target != null && activeSlotType == PowerUpType.SHUNT) {
                puv.drawTargetReticle(litShader, target, cam.viewProjMatrix, engine.raceTime)
            }
            if (activeSlotType == PowerUpType.BOLT) {
                puv.drawBoltGuideBeam(
                    activePlayer, target, cam.viewProjMatrix, unlitShader,
                    cam.rightX, cam.rightY, cam.rightZ
                )
            }
            puv.drawBlur3DBag(
                litShader, activePlayer, cam.viewProjMatrix,
                camPosArr, camRightArr, camUpArr, engine.raceTime,
                updateScreenAnchors = true
            )
        }

        puv?.drawShockwaves(litShader, engine.shockwaves, cam.viewProjMatrix)
        puv?.drawLightningBolts(unlitShader, engine.lightningBolts, cam.viewProjMatrix)
        puv?.drawParticlesSmokeAndSkids(
            engine.particles, engine.smokeParticles, engine.skidMarks,
            camRightArr, camUpArr, unlitShader, cam.viewProjMatrix
        )
        puv?.drawWeatherFlakes(
            engine.currentWeather, engine.weatherFlakes,
            camPosArr, camRightArr, camUpArr, unlitShader, cam.viewProjMatrix
        )
    }

    private fun blitMirrorOverlay(rect: ScreenRectPx) {
        val vx = rect.left.toInt().coerceIn(0, screenWidth - 1)
        val vy = (screenHeight - rect.top - rect.height).toInt().coerceIn(0, screenHeight - 1)
        val vw = rect.width.toInt().coerceIn(1, screenWidth - vx)
        val vh = rect.height.toInt().coerceIn(1, screenHeight - vy)

        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glEnable(GLES30.GL_SCISSOR_TEST)
        GLES30.glScissor(vx, vy, vw, vh)
        GLES30.glViewport(vx, vy, vw, vh)
        quadShader.use()
        quadShader.setInt("uMirrorX", 1)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, mirrorFbo.colorTextureId)
        quadShader.setInt("uTexture", 0)
        screenQuad.draw()
        GLES30.glDisable(GLES30.GL_SCISSOR_TEST)
        GLES30.glViewport(0, 0, screenWidth, screenHeight)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
    }

    private fun bindLightingUniforms(env: EnvironmentLighting, cam: CameraTransform) {
        litShader.use()
        litShader.setVec3("uSunDir", env.sunDirX, env.sunDirY, env.sunDirZ)
        litShader.setVec3Color("uSunColor", env.sunColorHex, env.sunIntensity)
        litShader.setVec3Color("uHemiSkyColor", env.hemiSkyHex)
        litShader.setVec3Color("uHemiGroundColor", env.hemiGroundHex)
        litShader.setFloat("uAmbientIntensity", env.ambientIntensity)
        litShader.setVec3("uCameraPos", cam.posX, cam.posY, cam.posZ)
        litShader.setVec3Color("uFogColor", env.fogHex)
        litShader.setFloat("uFogNear", env.fogNear)
        litShader.setFloat("uFogFar", env.fogFar)
        litShader.setFloat("uFogExpDensity", env.fogExpDensity)

        val p0 = engine.racers.firstOrNull { it.isPlayer && it.playerIndex == 0 }
        if (p0 != null && env.headlightStrength > 0.01f) {
            val fx = sin(p0.heading); val fz = cos(p0.heading)
            litShader.setVec3("uHeadlightPos", p0.x + fx * 1.8f, p0.y + 0.9f, p0.z + fz * 1.8f)
            litShader.setVec3("uHeadlightDir", fx, -0.08f, fz)
            litShader.setFloat("uHeadlightStrength", env.headlightStrength)
        } else {
            litShader.setFloat("uHeadlightStrength", 0f)
        }
    }

    fun dispose() {
        trackMeshes?.dispose()
        if (::carBuilder.isInitialized) carBuilder.dispose()
        if (::trackBuilder.isInitialized) trackBuilder.dispose()
        powerUpVisuals?.dispose()
        powerUpVisuals = null
        if (::textures.isInitialized) textures.dispose()
        if (::mirrorFbo.isInitialized) mirrorFbo.dispose()
        if (::screenQuad.isInitialized) screenQuad.dispose()
        if (::litShader.isInitialized) litShader.dispose()
        if (::unlitShader.isInitialized) unlitShader.dispose()
        if (::skyShader.isInitialized) skyShader.dispose()
        if (::quadShader.isInitialized) quadShader.dispose()
    }
}
