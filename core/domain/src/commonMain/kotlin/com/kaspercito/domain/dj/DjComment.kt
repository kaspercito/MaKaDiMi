package com.kaspercito.domain.dj

internal fun signature(line: String) = line.lowercase().replace(Regex("[^a-z0-9áéíóúüñ]+"), " ").trim()

fun freshComment(line: String, recent: List<String>): Boolean {
    val words = signature(line).split(' ')
    if (words.size !in 3..42 || line.length > 270 || "http" in line.lowercase()) return false
    val useful = words.filter { it.length > 3 }.toSet()
    return recent.none {
        val old = signature(it).split(' ')
        old.take(4) == words.take(4) ||
            (useful.size >= 4 && useful.count { word -> word in old } >= useful.size * .8)
    }
}

fun localComment(title: String, artist: String, intro: Boolean, spanish: Boolean, recent: List<String>): String {
    val track = title.substringBefore(" (").trim().take(90)
    val name = artist.trim().take(65)
    val song = when {
        track.isEmpty() -> name
        name.isEmpty() -> track
        spanish -> "$track, de $name"
        else -> "$track by $name"
    }
    val options = when {
        song.isBlank() -> if (spanish) listOf("Te dejo con la música.", "A ver qué te parece esta.") else listOf("Let's listen.")
        !spanish -> listOf("Here's $song.", "I picked this one for you. $song.", "Listen to how this one starts. $song.")
        intro -> listOf("Qué gusto tenerte por aquí. Hoy abro con $song.", "¿Con qué arrancamos? Tengo una en mente. $song.",
            "Me guardé esta para abrir la sesión. $song.", "Hola, soy MaKa. Vamos directo a la primera, $song.")
        else -> listOf("¿Te quedas una más? Te quiero poner $song.", "Aquí voy a dejar que hable la música. $song.",
            "A ver si reconoces esta desde el primer segundo. $song.", "Hay títulos que ya cuentan una historia. $song.",
            "Tenía ganas de poner esta justo aquí. $song.", "Te dejo una para escuchar con calma. $song.",
            "Ahora sí, escucha cómo empieza $song.", "¿La guardarías en tu lista? Dale una vuelta a $song.")
    }
    return options.shuffled().maxBy { candidate ->
        recent.asReversed().indexOfFirst { signature(it).take(18) == signature(candidate).take(18) }
            .let { if (it < 0) Int.MAX_VALUE else it }
    }
}
