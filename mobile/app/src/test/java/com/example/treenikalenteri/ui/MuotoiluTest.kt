package com.example.treenikalenteri.ui

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MuotoiluTest {

    @Test
    fun lyhytPaivaTeksti_suomalainenMuoto() {
        assertEquals("to 17.12.2026", lyhytPaivaTeksti(LocalDate.of(2026, 12, 17)))
        assertEquals("ma 4.1.2027", lyhytPaivaTeksti(LocalDate.of(2027, 1, 4)))
        assertEquals("su 20.12.2026", lyhytPaivaTeksti(LocalDate.of(2026, 12, 20)))
    }

    @Test
    fun pitkaPaivaTeksti_suomalainenMuoto() {
        assertEquals("torstai 17.12.2026", pitkaPaivaTeksti(LocalDate.of(2026, 12, 17)))
    }

    @Test
    fun kestoTeksti_eriPituudet() {
        assertEquals("1 h 30 min", kestoTeksti("18:00", "19:30"))
        assertEquals("45 min", kestoTeksti("18:00", "18:45"))
        assertEquals("2 h", kestoTeksti("17:00", "19:00"))
    }

    @Test
    fun kestoTeksti_puuttuvaTaiVirheellinenLoppu() {
        assertNull(kestoTeksti("18:00", null))
        assertNull(kestoTeksti("18:00", "17:00"))
        assertNull(kestoTeksti("18:00", "huomenna"))
    }

    @Test
    fun aikavali_loppuajanKanssaJaIlman() {
        assertEquals("18:00–19:30", aikavali("18:00", "19:30"))
        assertEquals("18:00", aikavali("18:00", null))
    }
}
