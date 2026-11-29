package com.kiberkot.dailysync.reminders

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HorarioRecordatorioTest {
    @Test
    fun aceptaUnHorarioValido() {
        assertTrue(horaRecordatorioValida("08:30"))
    }

    @Test
    fun aceptaMedianocheYElUltimoMinutoDelDia() {
        assertTrue(horaRecordatorioValida("00:00"))
        assertTrue(horaRecordatorioValida("23:59"))
    }

    @Test
    fun rechazaHorasMinutosYFormatosInvalidos() {
        for (hora in listOf("24:00", "12:60", "8:30", "08:30:00", "")) {
            assertFalse(hora, horaRecordatorioValida(hora))
        }
    }
}
