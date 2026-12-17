package com.example.combatroad.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.combatroad.model.PowerUpType
import kotlin.concurrent.thread
import kotlin.math.*
import kotlin.random.Random

enum class WaveShape { SAW, TRIANGLE, SQUARE, SINE }

data class MusicComposition(
    val id: String,
    val title: String,
    val bpm: Int,
    val bassWave: WaveShape,
    val leadWave: WaveShape,
    val arpWave: WaveShape,
    val bassMidi: IntArray,
    val leadMidi: IntArray,
    val arpMidi: IntArray,
    val kickSteps: IntArray,
    val snareSteps: IntArray,
    val hatSteps: IntArray,
    val barShifts: IntArray = intArrayOf(0, 0, -2, 3)
)

private class ActiveVoice(
    var freq: Float,
    var targetFreq: Float,
    var wave: WaveShape,
    var age: Float = 0f,
    var duration: Float,
    var amp: Float,
    var noiseMix: Float = 0f,
    var phase: Float = 0f,
    var detunePhase: Float = 0f,
    var detuneRatio: Float = 1f,
    var highPassNoise: Boolean = false,
    var expSweep: Boolean = false
)

class AudioSynthesizer {

    companion object {
        private const val SAMPLE_RATE = 32000
        private const val BUFFER_SAMPLES = 512

        private val COMPOSITIONS: Map<String, MusicComposition> = mapOf(
            "menu" to MusicComposition(
                "menu", "Horizon Garage Synthwave", 114,
                WaveShape.SAW, WaveShape.TRIANGLE, WaveShape.SINE,
                intArrayOf(38, 0, 38, 0, 41, 0, 41, 0, 43, 0, 43, 0, 45, 0, 41, 0),
                intArrayOf(62, 0, 65, 0, 69, 0, 0, 65, 67, 0, 65, 0, 64, 0, 62, 0),
                intArrayOf(50, 57, 62, 57, 53, 57, 65, 57, 55, 62, 67, 62, 57, 64, 69, 64),
                intArrayOf(1, 0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 0, 1, 0, 1, 0),
                intArrayOf(0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 0),
                intArrayOf(0, 0, 1, 0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 0, 1, 1),
                intArrayOf(0, 0, -2, 2)
            ),
            "costa-do-sol" to MusicComposition(
                "costa-do-sol", "Costa Sunset OutRun", 136,
                WaveShape.SAW, WaveShape.SAW, WaveShape.TRIANGLE,
                intArrayOf(45, 45, 0, 45, 42, 42, 0, 42, 40, 40, 0, 40, 43, 43, 45, 0),
                intArrayOf(69, 0, 73, 76, 0, 74, 73, 0, 71, 0, 73, 74, 76, 0, 81, 0),
                intArrayOf(57, 61, 64, 69, 54, 57, 61, 66, 52, 56, 59, 64, 55, 59, 62, 67),
                intArrayOf(1, 0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 1),
                intArrayOf(0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 0),
                intArrayOf(1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1),
                intArrayOf(0, 0, 2, -2)
            ),
            "interlagos" to MusicComposition(
                "interlagos", "S do Senna Turbo Groove", 142,
                WaveShape.SAW, WaveShape.SAW, WaveShape.SQUARE,
                intArrayOf(40, 0, 40, 43, 40, 0, 47, 0, 43, 0, 43, 45, 47, 0, 43, 40),
                intArrayOf(76, 0, 79, 0, 76, 74, 71, 0, 72, 0, 74, 76, 79, 0, 83, 0),
                intArrayOf(52, 55, 59, 64, 52, 55, 59, 64, 55, 59, 62, 67, 57, 60, 64, 69),
                intArrayOf(1, 0, 0, 1, 1, 0, 0, 0, 1, 0, 0, 1, 1, 0, 1, 0),
                intArrayOf(0, 0, 0, 0, 1, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0),
                intArrayOf(1, 0, 1, 1, 1, 0, 1, 1, 1, 0, 1, 1, 1, 1, 1, 0),
                intArrayOf(0, 0, 3, 5)
            ),
            "canion-dourado" to MusicComposition(
                "canion-dourado", "Canyon Highway Overdrive", 132,
                WaveShape.SAW, WaveShape.SAW, WaveShape.TRIANGLE,
                intArrayOf(38, 38, 0, 38, 38, 0, 41, 0, 43, 43, 0, 43, 45, 0, 41, 40),
                intArrayOf(62, 0, 62, 65, 69, 0, 67, 65, 62, 0, 65, 67, 69, 72, 69, 0),
                intArrayOf(50, 57, 62, 57, 50, 57, 62, 57, 53, 60, 65, 60, 55, 62, 67, 62),
                intArrayOf(1, 0, 0, 0, 1, 0, 1, 0, 1, 0, 0, 0, 1, 0, 1, 1),
                intArrayOf(0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 0),
                intArrayOf(1, 0, 1, 0, 1, 0, 1, 0, 1, 0, 1, 0, 1, 0, 1, 1),
                intArrayOf(0, 0, -2, 3)
            ),
            "metropole-neon" to MusicComposition(
                "metropole-neon", "Neon Cyberpunk Velocity", 144,
                WaveShape.SAW, WaveShape.SQUARE, WaveShape.SAW,
                intArrayOf(37, 37, 49, 37, 37, 49, 37, 37, 40, 40, 52, 40, 44, 44, 56, 44),
                intArrayOf(73, 0, 76, 0, 80, 78, 76, 0, 75, 0, 76, 80, 85, 0, 83, 0),
                intArrayOf(61, 64, 68, 73, 61, 64, 68, 73, 64, 68, 71, 76, 68, 71, 75, 80),
                intArrayOf(1, 0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 0),
                intArrayOf(0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 1, 0, 1, 0),
                intArrayOf(0, 1, 1, 1, 0, 1, 1, 1, 0, 1, 1, 1, 0, 1, 1, 1),
                intArrayOf(0, 0, 2, -1)
            ),
            "pico-glacial" to MusicComposition(
                "pico-glacial", "Alpine Crystal Trance", 138,
                WaveShape.TRIANGLE, WaveShape.SINE, WaveShape.TRIANGLE,
                intArrayOf(41, 0, 41, 53, 41, 0, 44, 0, 46, 0, 46, 58, 48, 0, 44, 0),
                intArrayOf(77, 0, 80, 84, 0, 82, 80, 0, 79, 0, 80, 82, 84, 0, 89, 0),
                intArrayOf(65, 68, 72, 77, 65, 68, 72, 77, 67, 70, 75, 79, 68, 72, 75, 80),
                intArrayOf(1, 0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 0),
                intArrayOf(0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 1),
                intArrayOf(0, 0, 1, 0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 0, 1, 0),
                intArrayOf(0, 0, 3, -2)
            ),
            "floresta-esmeralda" to MusicComposition(
                "floresta-esmeralda", "Emerald Ridge Rush", 138,
                WaveShape.SAW, WaveShape.TRIANGLE, WaveShape.SQUARE,
                intArrayOf(43, 0, 43, 43, 46, 0, 46, 0, 48, 0, 48, 48, 50, 0, 46, 43),
                intArrayOf(79, 0, 77, 79, 82, 0, 79, 0, 74, 0, 77, 79, 84, 0, 82, 0),
                intArrayOf(55, 58, 62, 67, 58, 62, 65, 70, 60, 63, 67, 72, 62, 66, 69, 74),
                intArrayOf(1, 0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 0, 1, 0, 1, 0),
                intArrayOf(0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 0),
                intArrayOf(1, 0, 1, 0, 1, 0, 1, 0, 1, 0, 1, 0, 1, 1, 1, 0),
                intArrayOf(0, 0, -2, 5)
            ),
            "neo-seul-cyberpunk" to MusicComposition(
                "neo-seul-cyberpunk", "Neo-Seul Megacity Drive", 146,
                WaveShape.SAW, WaveShape.SAW, WaveShape.SQUARE,
                intArrayOf(36, 36, 48, 36, 39, 39, 51, 39, 41, 41, 53, 41, 43, 43, 55, 43),
                intArrayOf(72, 0, 75, 79, 0, 77, 75, 0, 74, 0, 75, 79, 84, 0, 82, 0),
                intArrayOf(60, 63, 67, 72, 63, 67, 70, 75, 65, 68, 72, 77, 67, 70, 74, 79),
                intArrayOf(1, 0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 1),
                intArrayOf(0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 1, 0, 1, 0),
                intArrayOf(1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1),
                intArrayOf(0, 0, 2, 5)
            )
        )

        private fun midiToFreq(midi: Int): Float = 440f * 2f.pow((midi - 69f) / 12f)
    }

    @Volatile var isMuted: Boolean = false
        private set
    @Volatile var isMusicMuted: Boolean = false
        private set
    @Volatile private var activeThemeId: String = "menu"

    @Volatile private var engineActive = false
    @Volatile private var engineFreq = 65f
    @Volatile private var engineGainTarget = 0f
    @Volatile private var engineBoostTarget = 0f

    @Volatile private var sirenActive = false
    @Volatile private var sirenGainTarget = 0f
    private var sirenModTime = 0f

    private var enginePhase = 0f
    private var engineSubPhase = 0f
    private var engineHarmPhase = 0f
    private var engineTurboPhase = 0f
    private var engineGainCurrent = 0f
    private var engineBoostCurrent = 0f
    private var engineLpPrev = 0f

    private var sirenPhase = 0f
    private var sirenGainCurrent = 0f

    private var musicStep = 0
    private var musicBar = 0
    private var musicStepAccum = 0f
    private var musicLpState = 0f
    private var prevNoiseSample = 0f

    private val voiceLock = Any()
    private val sfxVoices = ArrayList<ActiveVoice>(32)
    private val musicVoices = ArrayList<ActiveVoice>(24)

    @Volatile private var running = false
    @Volatile private var paused = false
    private var audioTrack: AudioTrack? = null
    private var synthThread: Thread? = null
    private var lastLockBeepTimeMs = 0L

    fun start() {
        if (running) return
        running = true
        paused = false
        synthThread = thread(name = "CombatRoadAudioSynth", isDaemon = true) {
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(BUFFER_SAMPLES * 4)

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                audioTrack = track
                track.play()

                val pcm = ShortArray(BUFFER_SAMPLES)
                val dtPerSample = 1f / SAMPLE_RATE

                while (running) {
                    if (paused) {
                        Thread.sleep(20)
                        continue
                    }
                    fillBuffer(pcm, dtPerSample)
                    track.write(pcm, 0, pcm.size)
                }
                track.stop()
                track.release()
            } catch (_: Throwable) {
                // Swallow gracefully on headless test / unsupported emulator audio backends
            } finally {
                audioTrack = null
            }
        }
    }

    fun pause() {
        paused = true
        try {
            audioTrack?.pause()
        } catch (_: Throwable) {
        }
    }

    fun resume() {
        paused = false
        try {
            audioTrack?.play()
        } catch (_: Throwable) {
        }
        if (!running) start()
    }

    fun dispose() {
        running = false
        paused = false
        try {
            synthThread?.join(180)
        } catch (_: Throwable) {
        }
        synthThread = null
    }

    fun setMuted(muted: Boolean) {
        isMuted = muted
    }

    fun setMusicMuted(muted: Boolean) {
        isMusicMuted = muted
    }

    fun setMusicTheme(trackId: String) {
        val resolved = resolveThemeKey(trackId)
        if (activeThemeId != resolved) {
            activeThemeId = resolved
            musicStep = 0
            musicBar = 0
            musicStepAccum = 0f
        }
    }

    fun getMusicCompositionTitle(): String =
        COMPOSITIONS[activeThemeId]?.title ?: COMPOSITIONS["menu"]!!.title

    private fun resolveThemeKey(trackId: String): String {
        if (COMPOSITIONS.containsKey(trackId)) return trackId
        return when (trackId) {
            "rio-orla", "natal-ponte" -> "costa-do-sol"
            "paulista-avenida", "brasilia-eixao" -> "interlagos"
            "serra-rio-rastro" -> "floresta-esmeralda"
            else -> "costa-do-sol"
        }
    }

    fun updateEngine(active: Boolean, rpmNorm: Float, boosting: Boolean) {
        engineActive = active
        if (!active) {
            engineGainTarget = 0f
            engineBoostTarget = 0f
            return
        }
        val clamped = rpmNorm.coerceIn(0f, 1.3f)
        engineFreq = 46f + clamped * 148f + if (boosting) 54f else 0f
        engineGainTarget = 0.085f + clamped * 0.075f + if (boosting) 0.04f else 0f
        engineBoostTarget = if (boosting) 1f else 0f
    }

    fun updatePoliceSiren(distanceM: Float, active: Boolean) {
        sirenActive = active && distanceM < 175f
        if (!sirenActive) {
            sirenGainTarget = 0f
            return
        }
        val atten = (1f - (distanceM / 175f)).coerceIn(0f, 1f)
        sirenGainTarget = atten * atten * 0.14f
    }

    fun playCountdownBeep(finalGo: Boolean) {
        addSfxVoice(
            if (finalGo) 880f else 440f,
            if (finalGo) 1100f else 440f,
            WaveShape.TRIANGLE,
            if (finalGo) 0.36f else 0.17f,
            0.28f,
            detuneRatio = 1.005f
        )
    }

    fun playPickup() {
        addSfxVoice(580f, 980f, WaveShape.TRIANGLE, 0.14f, 0.24f)
        addSfxVoice(880f, 1360f, WaveShape.SINE, 0.12f, 0.18f)
    }

    fun playPowerUpUse(type: PowerUpType) {
        when (type) {
            PowerUpType.NITRO -> {
                addSfxVoice(210f, 760f, WaveShape.SAW, 0.44f, 0.30f, noiseMix = 0.24f, detuneRatio = 1.008f)
                addSfxVoice(420f, 1280f, WaveShape.SINE, 0.32f, 0.16f)
            }
            PowerUpType.SHUNT -> addSfxVoice(660f, 195f, WaveShape.SAW, 0.36f, 0.26f, noiseMix = 0.18f)
            PowerUpType.BARGE -> {
                addSfxVoice(175f, 44f, WaveShape.SQUARE, 0.48f, 0.36f, noiseMix = 0.30f, expSweep = true)
                addSfxVoice(88f, 32f, WaveShape.SINE, 0.42f, 0.30f, expSweep = true)
            }
            PowerUpType.SHIELD -> {
                addSfxVoice(340f, 780f, WaveShape.SINE, 0.40f, 0.24f, detuneRatio = 1.006f)
                addSfxVoice(510f, 1020f, WaveShape.TRIANGLE, 0.32f, 0.14f)
            }
            PowerUpType.BOLT -> addSfxVoice(1250f, 290f, WaveShape.SQUARE, 0.20f, 0.28f, expSweep = true)
            PowerUpType.MINE -> addSfxVoice(260f, 115f, WaveShape.TRIANGLE, 0.24f, 0.26f)
            PowerUpType.REPAIR -> {
                addSfxVoice(523f, 659f, WaveShape.SINE, 0.24f, 0.22f)
                addSfxVoice(784f, 1046f, WaveShape.TRIANGLE, 0.30f, 0.20f)
            }
            PowerUpType.SNOWBALL -> addSfxVoice(460f, 175f, WaveShape.SINE, 0.34f, 0.26f, noiseMix = 0.38f)
        }
    }

    fun playExplosion() {
        addSfxVoice(135f, 34f, WaveShape.SAW, 0.56f, 0.44f, noiseMix = 0.68f, expSweep = true)
        addSfxVoice(82f, 28f, WaveShape.SINE, 0.45f, 0.32f, expSweep = true)
    }

    fun playDriftBoost(tier: Int = 1) {
        val base = 370f + tier * 105f
        addSfxVoice(base, base * 1.72f, WaveShape.TRIANGLE, 0.28f, 0.24f, detuneRatio = 1.006f)
    }

    fun playImpact(heavy: Boolean = false) {
        addSfxVoice(
            if (heavy) 115f else 195f,
            if (heavy) 34f else 72f,
            WaveShape.TRIANGLE,
            if (heavy) 0.30f else 0.14f,
            if (heavy) 0.38f else 0.22f,
            noiseMix = if (heavy) 0.58f else 0.36f,
            expSweep = true
        )
    }

    fun playMissileLockWarning(etaSec: Float) {
        val now = android.os.SystemClock.uptimeMillis()
        val intervalMs = (etaSec * 145f).toLong().coerceIn(115L, 520L)
        if (now - lastLockBeepTimeMs < intervalMs) return
        lastLockBeepTimeMs = now
        addSfxVoice(980f, 1220f, WaveShape.SQUARE, 0.09f, 0.16f)
    }

    fun playCounterInterception() {
        addSfxVoice(660f, 1480f, WaveShape.TRIANGLE, 0.20f, 0.24f, detuneRatio = 1.005f)
    }

    fun playFinishCelebration(rank: Int) {
        val notes = if (rank <= 3) floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f)
        else floatArrayOf(392f, 440f, 523.25f)
        notes.forEachIndexed { idx, f ->
            addSfxVoice(f, f * 1.02f, WaveShape.TRIANGLE, 0.28f + idx * 0.09f, 0.22f, detuneRatio = 1.006f)
        }
    }

    private fun addSfxVoice(
        freq: Float,
        targetFreq: Float,
        wave: WaveShape,
        duration: Float,
        amp: Float,
        noiseMix: Float = 0f,
        detuneRatio: Float = 1f,
        expSweep: Boolean = false
    ) {
        if (isMuted) return
        synchronized(voiceLock) {
            if (sfxVoices.size < 32) {
                sfxVoices.add(
                    ActiveVoice(
                        freq = freq, targetFreq = targetFreq, wave = wave,
                        duration = duration, amp = amp, noiseMix = noiseMix,
                        detuneRatio = detuneRatio, expSweep = expSweep
                    )
                )
            }
        }
    }

    private fun sampleWave(phase: Float, shape: WaveShape): Float {
        val p = phase - floor(phase)
        return when (shape) {
            WaveShape.SINE -> sin(p * 6.2831855f)
            WaveShape.SQUARE -> if (p < 0.5f) 1f else -1f
            WaveShape.SAW -> 2f * p - 1f
            WaveShape.TRIANGLE -> 1f - 4f * abs(p - 0.5f)
        }
    }

    private fun fillBuffer(out: ShortArray, dt: Float) {
        val comp = COMPOSITIONS[activeThemeId] ?: COMPOSITIONS["menu"]!!
        val stepDur = (60f / comp.bpm) / 4f
        val musicGain = if (isMusicMuted || isMuted) 0f else 0.36f
        val masterGain = if (isMuted) 0f else 0.56f

        synchronized(voiceLock) {
            for (i in out.indices) {
                musicStepAccum += dt
                if (musicStepAccum >= stepDur) {
                    musicStepAccum -= stepDur
                    if (musicGain > 0.001f) {
                        val s = musicStep % 16
                        val barShift = comp.barShifts[musicBar % comp.barShifts.size]
                        val bass = comp.bassMidi[s]
                        if (bass > 0 && musicVoices.size < 22) {
                            val f = midiToFreq(bass + barShift)
                            musicVoices.add(ActiveVoice(f, f, comp.bassWave, 0f, stepDur * 0.92f, 0.23f))
                        }
                        val lead = comp.leadMidi[s]
                        if (lead > 0 && musicVoices.size < 22) {
                            val f = midiToFreq(lead + barShift)
                            // Detuned dual-oscillator Horizon Chase synth lead
                            musicVoices.add(ActiveVoice(f, f, comp.leadWave, 0f, stepDur * 1.45f, 0.16f, detuneRatio = 1.0065f))
                        }
                        val arp = comp.arpMidi[s]
                        if (arp > 0 && musicVoices.size < 22) {
                            val f = midiToFreq(arp + barShift)
                            musicVoices.add(ActiveVoice(f, f, comp.arpWave, 0f, stepDur * 0.68f, 0.095f))
                        }
                        if (comp.kickSteps[s] == 1 && musicVoices.size < 22) {
                            musicVoices.add(ActiveVoice(152f, 40f, WaveShape.SINE, 0f, 0.12f, 0.31f, expSweep = true))
                        }
                        val extraFill = (musicBar % 4 == 3) && (s == 14 || s == 15)
                        if ((comp.snareSteps[s] == 1 || extraFill) && musicVoices.size < 22) {
                            musicVoices.add(ActiveVoice(195f, 118f, WaveShape.TRIANGLE, 0f, 0.095f, 0.17f, noiseMix = 0.72f))
                        }
                        if (comp.hatSteps[s] == 1 && musicVoices.size < 22) {
                            musicVoices.add(ActiveVoice(6200f, 6200f, WaveShape.SINE, 0f, 0.035f, 0.068f, noiseMix = 0.98f, highPassNoise = true))
                        }
                    }
                    musicStep++
                    if (musicStep >= 16) {
                        musicStep = 0
                        musicBar = (musicBar + 1) % 8
                    }
                }

                var mix = 0f

                // Multi-harmonic Engine + Sub-octave Growl + Turbo Boost Whine
                engineGainCurrent += (engineGainTarget - engineGainCurrent) * 0.006f
                engineBoostCurrent += (engineBoostTarget - engineBoostCurrent) * 0.005f
                if (engineGainCurrent > 0.002f) {
                    enginePhase = (enginePhase + engineFreq * dt) % 1f
                    engineSubPhase = (engineSubPhase + engineFreq * 0.5f * dt) % 1f
                    engineHarmPhase = (engineHarmPhase + engineFreq * 2.0f * dt) % 1f
                    val rawEng = sampleWave(enginePhase, WaveShape.SAW) * 0.52f +
                        sampleWave(engineSubPhase, WaveShape.TRIANGLE) * 0.62f +
                        sampleWave(engineHarmPhase, WaveShape.TRIANGLE) * 0.22f
                    engineLpPrev += (rawEng - engineLpPrev) * 0.14f
                    var engOut = engineLpPrev * engineGainCurrent
                    if (engineBoostCurrent > 0.02f) {
                        engineTurboPhase = (engineTurboPhase + (engineFreq * 6.5f) * dt) % 1f
                        engOut += sampleWave(engineTurboPhase, WaveShape.SINE) * 0.032f * engineBoostCurrent
                    }
                    mix += engOut
                }

                // Police wail siren
                sirenGainCurrent += (sirenGainTarget - sirenGainCurrent) * 0.004f
                if (sirenGainCurrent > 0.002f) {
                    sirenModTime += dt
                    val f = 660f + sin(sirenModTime * 4.4f) * 235f
                    sirenPhase = (sirenPhase + f * dt) % 1f
                    mix += sampleWave(sirenPhase, WaveShape.TRIANGLE) * sirenGainCurrent
                }

                val white = Random.nextFloat() * 2f - 1f
                val hpNoise = (white - prevNoiseSample) * 0.55f
                prevNoiseSample = white

                // Music voices with subtle chorus detune + warm smoothing filter
                if (musicGain > 0.001f) {
                    var mSum = 0f
                    var idx = musicVoices.size - 1
                    while (idx >= 0) {
                        val v = musicVoices[idx]
                        v.age += dt
                        if (v.age >= v.duration) {
                            musicVoices.removeAt(idx)
                        } else {
                            val t = v.age / v.duration
                            val env = (1f - t) * min(1f, v.age * 180f)
                            val f = if (v.expSweep) {
                                v.freq * (v.targetFreq / v.freq.coerceAtLeast(1f)).pow(min(1f, t * 1.4f))
                            } else {
                                v.freq + (v.targetFreq - v.freq) * t
                            }
                            v.phase = (v.phase + f * dt) % 1f
                            var tone = sampleWave(v.phase, v.wave)
                            if (v.detuneRatio > 1.0005f) {
                                v.detunePhase = (v.detunePhase + f * v.detuneRatio * dt) % 1f
                                tone = tone * 0.6f + sampleWave(v.detunePhase, v.wave) * 0.4f
                            }
                            val nSrc = if (v.highPassNoise) hpNoise else white
                            val sig = if (v.noiseMix > 0f) {
                                tone * (1f - v.noiseMix) + nSrc * v.noiseMix
                            } else tone
                            mSum += sig * v.amp * env
                        }
                        idx--
                    }
                    musicLpState += (mSum - musicLpState) * 0.62f
                    mix += musicLpState * musicGain
                } else if (musicVoices.isNotEmpty()) {
                    musicVoices.clear()
                }

                // One-shot SFX voices
                var sfxIdx = sfxVoices.size - 1
                while (sfxIdx >= 0) {
                    val v = sfxVoices[sfxIdx]
                    v.age += dt
                    if (v.age >= v.duration) {
                        sfxVoices.removeAt(sfxIdx)
                    } else {
                        val t = v.age / v.duration
                        val env = (1f - t) * (1f - t)
                        val f = if (v.expSweep) {
                            v.freq * (v.targetFreq / v.freq.coerceAtLeast(1f)).pow(min(1f, t * 1.3f))
                        } else {
                            v.freq + (v.targetFreq - v.freq) * t
                        }
                        v.phase = (v.phase + f * dt) % 1f
                        var tone = sampleWave(v.phase, v.wave)
                        if (v.detuneRatio > 1.0005f) {
                            v.detunePhase = (v.detunePhase + f * v.detuneRatio * dt) % 1f
                            tone = tone * 0.6f + sampleWave(v.detunePhase, v.wave) * 0.4f
                        }
                        val sig = if (v.noiseMix > 0f) {
                            tone * (1f - v.noiseMix) + white * v.noiseMix
                        } else tone
                        mix += sig * v.amp * env
                    }
                    sfxIdx--
                }

                // Warm analog-style soft limiter prevents digital clipping
                val pre = mix * masterGain
                val soft = (pre / (1f + abs(pre) * 0.28f)).coerceIn(-0.96f, 0.96f)
                out[i] = (soft * 32767f).toInt().toShort()
            }
        }
    }
}
