package com.kaspercito.domain.dj

enum class DjVoice(val model: String, val label: String) {
    Gloria("aura-2-gloria-es", "Gloria · CO"),
    Selena("aura-2-selena-es", "Selena · ES/EN"),
    Antonia("aura-2-antonia-es", "Antonia · AR"),
    Estrella("aura-2-estrella-es", "Estrella · MX"),
    Luciano("aura-2-luciano-es", "Luciano · MX"),
    Olivia("aura-2-olivia-es", "Olivia · MX");

    companion object {
        const val KEY = "dj_spanish_voice_v1"
        const val SYSTEM = "dj_system_backup_v1"
        fun selected(value: String?) = entries.firstOrNull { it.name == value } ?: Gloria
    }
}
