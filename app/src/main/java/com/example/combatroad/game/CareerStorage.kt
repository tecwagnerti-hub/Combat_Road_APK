package com.example.combatroad.game

import android.content.Context
import com.example.combatroad.model.*
import org.json.JSONArray
import org.json.JSONObject

class CareerStorage(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): CareerRecords {
        val raw = prefs.getString(KEY_DATA, null) ?: return CareerRecords()
        return try {
            val json = JSONObject(raw)

            val bestLaps = mutableMapOf<String, BestLapRecord>()
            json.optJSONObject("bestLapsByTrack")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val rec = obj.optJSONObject(k)
                    if (rec != null) {
                        val t = rec.optDouble("timeSec", 0.0).toFloat()
                        val c = rec.optString("carName", "")
                        if (t > 0f) bestLaps[k] = BestLapRecord(t, c)
                    }
                }
            }

            val trophies = mutableListOf<CupTrophyRecord>()
            json.optJSONArray("trophies")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val t = arr.optJSONObject(i) ?: continue
                    trophies.add(
                        CupTrophyRecord(
                            category = CarCategoryId.fromId(t.optString("category", "D")),
                            cupName = t.optString("cupName", "Copa"),
                            difficulty = DifficultyLevel.fromId(t.optString("difficulty", "pro")),
                            rank = t.optInt("rank", 1),
                            points = t.optInt("points", 0),
                            carName = t.optString("carName", ""),
                            dateIso = t.optString("dateIso", "")
                        )
                    )
                }
            }

            val palettes = mutableMapOf<String, String>()
            json.optJSONObject("selectedPalettesByCar")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    palettes[k] = obj.optString(k, "")
                }
            }

            val medals = mutableMapOf<String, CareerMedal>()
            json.optJSONObject("careerMedalsByTrack")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val m = CareerMedal.entries.firstOrNull { it.id == obj.optString(k, "none") }
                        ?: CareerMedal.NONE
                    medals[k] = m
                }
            }

            val completedMissions = mutableMapOf<String, Boolean>()
            json.optJSONObject("careerMissionCompletedByTrack")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    completedMissions[k] = obj.optBoolean(k, false)
                }
            }

            val activeMissions = mutableMapOf<String, CareerMissionSpec>()
            json.optJSONObject("careerActiveMissionsByTrack")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val m = obj.optJSONObject(k) ?: continue
                    val mDiffStr = m.optString("missionDifficulty", "")
                    val mDiff = CareerMissionDifficulty.entries.firstOrNull { it.id == mDiffStr }
                    val pwStr = m.optString("powerUpType", "")
                    val pw = PowerUpType.entries.firstOrNull { it.id == pwStr }
                    activeMissions[k] = CareerMissionSpec(
                        id = m.optString("id", ""),
                        type = CareerMissionType.fromId(m.optString("type", "rings")),
                        missionDifficulty = mDiff,
                        title = m.optString("title", ""),
                        description = m.optString("description", ""),
                        targetValue = m.optDouble("targetValue", 1.0).toFloat(),
                        powerUpType = pw,
                        rankThreshold = if (m.has("rankThreshold")) m.optInt("rankThreshold") else null,
                        bonusPoints = m.optInt("bonusPoints", 100)
                    )
                }
            }

            val cheats = mutableSetOf<String>()
            json.optJSONArray("unlockedCheats")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i, "")
                    if (s.isNotEmpty()) cheats.add(s)
                }
            }

            CareerRecords(
                bestLapsByTrack = bestLaps,
                trophies = trophies,
                totalRaces = json.optInt("totalRaces", 0),
                totalWins = json.optInt("totalWins", 0),
                careerPoints = json.optInt("careerPoints", 0),
                selectedPalettesByCar = palettes,
                careerMedalsByTrack = medals,
                careerMissionCompletedByTrack = completedMissions,
                careerActiveMissionsByTrack = activeMissions,
                unlockedCheats = cheats
            )
        } catch (_: Exception) {
            CareerRecords()
        }
    }

    fun save(records: CareerRecords) {
        val json = JSONObject().apply {
            put("totalRaces", records.totalRaces)
            put("totalWins", records.totalWins)
            put("careerPoints", records.careerPoints)

            val bestObj = JSONObject()
            records.bestLapsByTrack.forEach { (k, v) ->
                bestObj.put(k, JSONObject().apply {
                    put("timeSec", v.timeSec.toDouble())
                    put("carName", v.carName)
                })
            }
            put("bestLapsByTrack", bestObj)

            val trophiesArr = JSONArray()
            records.trophies.forEach { t ->
                trophiesArr.put(JSONObject().apply {
                    put("category", t.category.id)
                    put("cupName", t.cupName)
                    put("difficulty", t.difficulty.id)
                    put("rank", t.rank)
                    put("points", t.points)
                    put("carName", t.carName)
                    put("dateIso", t.dateIso)
                })
            }
            put("trophies", trophiesArr)

            val palObj = JSONObject()
            records.selectedPalettesByCar.forEach { (k, v) -> palObj.put(k, v) }
            put("selectedPalettesByCar", palObj)

            val medObj = JSONObject()
            records.careerMedalsByTrack.forEach { (k, v) -> medObj.put(k, v.id) }
            put("careerMedalsByTrack", medObj)

            val compObj = JSONObject()
            records.careerMissionCompletedByTrack.forEach { (k, v) -> compObj.put(k, v) }
            put("careerMissionCompletedByTrack", compObj)

            val actObj = JSONObject()
            records.careerActiveMissionsByTrack.forEach { (k, v) ->
                actObj.put(k, JSONObject().apply {
                    put("id", v.id)
                    put("type", v.type.id)
                    v.missionDifficulty?.let { put("missionDifficulty", it.id) }
                    put("title", v.title)
                    put("description", v.description)
                    put("targetValue", v.targetValue.toDouble())
                    v.powerUpType?.let { put("powerUpType", it.id) }
                    v.rankThreshold?.let { put("rankThreshold", it) }
                    put("bonusPoints", v.bonusPoints)
                })
            }
            put("careerActiveMissionsByTrack", actObj)

            val cheatsArr = JSONArray()
            records.unlockedCheats.forEach { cheatsArr.put(it) }
            put("unlockedCheats", cheatsArr)
        }
        prefs.edit().putString(KEY_DATA, json.toString()).apply()
    }

    fun reset() {
        prefs.edit().remove(KEY_DATA).apply()
    }

    companion object {
        private const val PREFS_NAME = "apex_blur_horizon_career_v1"
        private const val KEY_DATA = "records_json"
    }
}
