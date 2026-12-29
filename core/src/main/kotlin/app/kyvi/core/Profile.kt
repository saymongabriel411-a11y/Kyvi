package app.kyvi.core

/** Um controle na tela. key = 0: sem tecla; key = JOY: analógico WASD. */
data class Control(val x: Int, val y: Int, val key: Int)

object Profile {
    const val JOY = -1

    // KeyEvent do Android: A, D, S, W
    private val MOVE_KEYS = setOf(29, 32, 47, 51)

    /** Mesmo formato que o app já salva: "x,y,tecla;". Itens inválidos são ignorados. */
    fun decode(text: String): List<Control> = text.split(";").mapNotNull { item ->
        val v = item.split(",").mapNotNull { it.toIntOrNull() }
        if (v.size == 3 && item.count { it == ',' } == 2) Control(v[0], v[1], v[2]) else null
    }

    fun encode(controls: List<Control>): String =
        controls.joinToString("") { "${it.x},${it.y},${it.key};" }

    /** Teclas usadas por mais de um controle. */
    fun conflicts(controls: List<Control>): Set<Int> {
        val used = controls.map { it.key }.filter { it > 0 }
        val repeated = used.groupBy { it }.filter { it.value.size > 1 }.keys
        val withJoy = if (controls.any { it.key == JOY }) used.filter { it in MOVE_KEYS } else emptyList()
        return repeated + withJoy
    }
}
