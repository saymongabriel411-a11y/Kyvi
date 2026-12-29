package app.kyvi.core

import kotlin.test.Test
import kotlin.test.assertEquals

class ProfileTest {
    @Test
    fun salvaELeIgual() {
        val controls = listOf(Control(10, 20, 51), Control(30, 40, Profile.JOY))
        assertEquals(controls, Profile.decode(Profile.encode(controls)))
    }

    @Test
    fun ignoraItemInvalido() {
        assertEquals(listOf(Control(1, 2, 3)), Profile.decode("a,b,c;1,2,3;4,5;"))
    }

    @Test
    fun achaTeclaRepetida() {
        assertEquals(setOf(62), Profile.conflicts(listOf(Control(0, 0, 62), Control(1, 1, 62))))
    }

    @Test
    fun achaConflitoComAnalogico() {
        assertEquals(setOf(51), Profile.conflicts(listOf(Control(0, 0, Profile.JOY), Control(1, 1, 51))))
    }
}
