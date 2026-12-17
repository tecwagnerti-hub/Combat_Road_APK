package com.example

import com.example.combatroad.game.*
import com.example.combatroad.model.*
import org.junit.Assert.*
import org.junit.Test

class CombatRoadCoreTest {

    @Test
    fun catalogHasAllClassesAndTracks() {
        assertTrue(Catalog.CARS_CATALOG.size >= 50)
        assertTrue(Catalog.TRACKS_CATALOG.size >= 12)
        assertEquals(CarCategoryId.BRAZUKA, Catalog.findCarById("fiat-uno-mille-br").category)
    }

    @Test
    fun trackMathBuildsValidClosedAndPointToPointTracks() {
        val costa = Catalog.findTrackById("costa-do-sol")
        val builtClosed = TrackMath.buildTrackData(costa.controlPoints, costa.roadWidth, 240)
        assertFalse(builtClosed.isPointToPoint)
        assertTrue(builtClosed.totalLength > 1000f)
        assertEquals(240, builtClosed.samples.size)

        val rio = Catalog.findTrackById("rio-atlantica")
        val builtP2P = TrackMath.buildTrackData(
            rio.controlPoints,
            rio.roadWidth,
            240,
            BuildTrackOptions(isPointToPoint = true)
        )
        assertTrue(builtP2P.isPointToPoint)
        assertTrue(builtP2P.totalLength > 1000f)
    }

    @Test
    fun vehiclePhysicsAcceleratesAndComputesGearAndDamage() {
        val car = Catalog.findCarById("fusca-1600")
        val trackSpec = Catalog.findTrackById("costa-do-sol")
        val built = TrackMath.buildTrackData(trackSpec.controlPoints, trackSpec.roadWidth, 240)
        val metrics = VehiclePhysics.computeVehicleMetrics(car.stats, car.bodyStyle, car.engineTorqueMult)

        val s0 = built.samples[0]
        val racer = RacerState(
            id = "p0",
            name = "Você",
            isPlayer = true,
            carSpec = car,
            colorHex = car.primaryHex,
            x = s0.x,
            y = s0.y,
            z = s0.z,
            heading = kotlin.math.atan2(s0.tx, s0.tz),
            hp = metrics.maxHp,
            maxHp = metrics.maxHp,
            ghostHp = metrics.maxHp,
            massKg = metrics.massKg
        )

        repeat(180) {
            VehiclePhysics.stepRacerPhysics(
                racer = racer,
                input = DriverInput(throttle = 1f, brake = 0f, steer = 0f, drift = false),
                track = built,
                dt = 0.016f,
                totalLaps = 3,
                raceTime = it * 0.016f
            )
        }
        assertTrue("Expected speed > 10f but was ${racer.speed}", racer.speed > 10f)
        assertTrue(racer.gear >= 1)

        val dmgRes = VehiclePhysics.applyDamageToRacer(racer, 35f)
        assertFalse(dmgRes.blockedByShield)
        assertTrue(dmgRes.damageApplied in 25..35)
        assertEquals(metrics.maxHp - dmgRes.damageApplied, racer.hp, 0.5f)
    }

    @Test
    fun splitScreenHelperPartitions2To4PlayersCleanly() {
        val cfg2Table = SplitScreenConfig(playerCount = 2, mobileTabletopNoGamepad = true)
        val vps2 = SplitScreenHelper.buildGlViewports(cfg2Table)
        assertEquals(2, vps2.size)
        assertFalse(vps2[0].flipped180)
        assertTrue(vps2[1].flipped180)

        val cfg4 = SplitScreenConfig(playerCount = 4)
        val vps4 = SplitScreenHelper.toComposeTopDown(SplitScreenHelper.buildGlViewports(cfg4))
        assertEquals(4, vps4.size)
        assertEquals(0.5f, vps4[0].normWidth, 0.001f)
        assertEquals(0.5f, vps4[0].normHeight, 0.001f)
    }

    @Test
    fun careerMissionsAndTournamentsProgressCorrectly() {
        val fusca = Catalog.findCarById("fusca-1600")
        var cup = TournamentManager.createTournamentState(fusca, DifficultyLevel.PRO, 2)
        assertEquals(4, cup.trackIds.size)
        assertFalse(cup.completed)

        val stageResults = listOf(
            RaceResultEntry(1, "p0", "Você", CountryCode.BR, fusca.name, fusca.category, true, 0, false, 65f, 32f, 200, fusca.primaryHex)
        )
        repeat(4) {
            cup = TournamentManager.applyTournamentRaceResult(cup, stageResults)
        }
        assertTrue(cup.completed)
        assertEquals(60, cup.standings.first { it.isPlayer }.points)
    }

    @Test
    fun cheatManagerMatchesExactCodes() {
        assertEquals(CheatCodeId.TURBO_ALL, CheatManager.matchExact("unleash"))
        assertEquals(CheatCodeId.INSTANT_NITRO, CheatManager.matchExact(" NITROMAX "))
        assertNull(CheatManager.matchExact("invalid"))
    }

    @Test
    fun camaro69SkinsAndPalettesMapCorrectly() {
        val camaro = Catalog.findCarById("camaro-ss-69-rat")
        assertEquals(CarBodyStyle.CAMARORAT, camaro.bodyStyle)
        val palettes = Catalog.getCarColorPalettes(camaro)
        assertEquals(6, palettes.size)
        val skins = palettes.map { pal ->
            Catalog.getCamaro69Skin(Catalog.applyCarColorPalette(camaro, pal.id))
        }.toSet()
        assertEquals(Camaro69Skin.entries.toSet(), skins)
    }

    @Test
    fun reformedCarsSkinsAndPalettesMapCorrectly() {
        val unoFirma = Catalog.findCarById("uno-firma")
        val unoSkins = Catalog.getCarColorPalettes(unoFirma).map { pal ->
            Catalog.getUnoSkin(Catalog.applyCarColorPalette(unoFirma, pal.id))
        }.toSet()
        assertEquals(UnoSkin.entries.toSet(), unoSkins)
        assertEquals(UnoSkin.VERMELHO_ESCADA, Catalog.getUnoSkin(Catalog.findCarById("fiat-uno-mille-br")))

        val astra20 = Catalog.findCarById("chevy-astra-20")
        val opelGt = Catalog.findCarById("opel-astra-gt")
        val astraSkins = (Catalog.getCarColorPalettes(astra20).map { Catalog.getAstraSkin(Catalog.applyCarColorPalette(astra20, it.id)) } +
            Catalog.getCarColorPalettes(opelGt).map { Catalog.getAstraSkin(Catalog.applyCarColorPalette(opelGt, it.id)) }).toSet()
        assertEquals(AstraSkin.entries.toSet(), astraSkins)

        val toro = Catalog.findCarById("fiat-toro")
        val toroSkins = Catalog.getCarColorPalettes(toro).map {
            Catalog.getToroSkin(Catalog.applyCarColorPalette(toro, it.id))
        }.toSet()
        assertEquals(ToroSkin.entries.toSet(), toroSkins)

        val impala = Catalog.findCarById("kuroi-low")
        val impalaSkins = Catalog.getCarColorPalettes(impala).map {
            Catalog.getImpala64Skin(Catalog.applyCarColorPalette(impala, it.id))
        }.toSet()
        assertEquals(Impala64Skin.entries.toSet(), impalaSkins)

        val kombi = Catalog.findCarById("kombi-turbo")
        val kombiSkins = Catalog.getCarColorPalettes(kombi).map {
            Catalog.getKombiSkin(Catalog.applyCarColorPalette(kombi, it.id))
        }.toSet()
        assertEquals(KombiSkin.entries.toSet(), kombiSkins)

        val crossFox = Catalog.findCarById("crossfox-16")
        val crossFoxSkins = Catalog.getCarColorPalettes(crossFox).map {
            Catalog.getCrossFoxSkin(Catalog.applyCarColorPalette(crossFox, it.id))
        }.toSet()
        assertEquals(CrossFoxSkin.entries.toSet(), crossFoxSkins)

        val golfGti = Catalog.findCarById("vortex-hatch")
        val golfSkins = Catalog.getCarColorPalettes(golfGti).map {
            Catalog.getGolfGtiSkin(Catalog.applyCarColorPalette(golfGti, it.id))
        }.toSet()
        assertEquals(GolfGtiSkin.entries.toSet(), golfSkins)

        val celtaTunado = Catalog.findCarById("gol-99-tunado")
        assertEquals("Chevrolet Celta Tunado", celtaTunado.name)
        val celtaSkins = Catalog.getCarColorPalettes(celtaTunado).map {
            Catalog.getCeltaTunadoSkin(Catalog.applyCarColorPalette(celtaTunado, it.id))
        }.toSet()
        assertEquals(CeltaTunadoSkin.entries.toSet(), celtaSkins)

        val golTurbo = Catalog.findCarById("gol-gl-turbo")
        val golQuad = Catalog.findCarById("vw-gol-quadrado-br")
        val golSkins = (Catalog.getCarColorPalettes(golTurbo).map { Catalog.getGolQuadradoSkin(Catalog.applyCarColorPalette(golTurbo, it.id)) } +
            Catalog.getCarColorPalettes(golQuad).map { Catalog.getGolQuadradoSkin(Catalog.applyCarColorPalette(golQuad, it.id)) }).toSet()
        assertEquals(GolQuadradoSkin.entries.toSet(), golSkins)
    }
}
