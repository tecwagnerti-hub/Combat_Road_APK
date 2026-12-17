package com.example.combatroad.game

enum class CheatCodeId(
    val code: String,
    val title: String,
    val description: String
) {
    TURBO_ALL("UNLEASH", "Todos os Carros Liberados", "Desbloqueia todas as classes e lendários na garagem."),
    GOD_ARMOR("BLINDADO", "Blindagem Reforçada", "Concede +50% de HP máximo na corrida atual."),
    INSTANT_NITRO("NITROMAX", "Nitro Infinito", "Recarrega continuamente o tanque de nitro do jogador."),
    COP_MAGNET("PROCURADO", "Alerta Policial Máximo", "Força perseguição policial imediata na pista."),
    SNOW_STORM("NEVASCA", "Bola de Neve Gigante", "Preenche o slot ativo com Bola de Neve Congelante.")
}

object CheatManager {
    private val buffer = StringBuilder()

    fun feedCharacter(ch: Char): CheatCodeId? {
        if (!ch.isLetter()) return null
        buffer.append(ch.uppercaseChar())
        if (buffer.length > 24) {
            buffer.delete(0, buffer.length - 24)
        }
        val text = buffer.toString()
        for (cheat in CheatCodeId.entries) {
            if (text.endsWith(cheat.code)) {
                buffer.clear()
                return cheat
            }
        }
        return null
    }

    fun matchExact(rawInput: String): CheatCodeId? {
        val cleaned = rawInput.trim().uppercase()
        return CheatCodeId.entries.firstOrNull { it.code == cleaned }
    }
}
