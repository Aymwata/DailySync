package com.kiberkot.dailysync.model

import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EvolucionHistorialTest {
    private val hoy = Calendar.getInstance(TimeZone.getTimeZone("America/Santiago")).apply {
        clear()
        set(2026, Calendar.DECEMBER, 9, 12, 0)
    }

    @Test
    fun `el cero se conserva y la escala anterior deja un espacio sin punto`() {
        val serie = construirEvolucion(
            listOf(registro("2026-12-09", 0), registro("2026-12-05", 3, escala = 1)),
            AmbitoRegistro.ADICCIONES, 7, hoy
        )

        assertEquals("2026-12-03", serie.first().dia)
        assertEquals(0, serie.last().intensidad)
        assertTrue(serie[2].registroEnEscalaAnterior)
        assertNull(serie[2].intensidad)
        assertFalse(serie[3].registroEnEscalaAnterior)
        assertNull(serie[3].intensidad)
    }

    @Test
    fun `limita el periodo a treinta dias y elige la entrada mas reciente del ambito`() {
        val serie = construirEvolucion(
            listOf(
                registro("2026-11-09", 4),
                registro("2026-11-10", 1),
                registro("2026-12-09", 3),
                registro("2026-12-09", 2, hora = "16:00"),
                registro("2026-12-09", 4, hora = "20:00", ambito = AmbitoRegistro.NEURODESARROLLO)
            ),
            AmbitoRegistro.ADICCIONES, 30, hoy
        )

        assertEquals(30, serie.size)
        assertEquals("2026-11-10", serie.first().dia)
        assertEquals(1, serie.first().intensidad)
        assertEquals(2, serie.last().intensidad)
    }

    private fun registro(
        dia: String,
        nivel: Int,
        hora: String = "08:00",
        escala: Int = 2,
        ambito: AmbitoRegistro = AmbitoRegistro.ADICCIONES
    ) = RegistroHistorial(
        id = "$ambito-$dia-$hora",
        ambito = ambito,
        titulo = "Registro de prueba",
        descripcion = "",
        fechaHora = "$dia $hora:00.000",
        intensidad = nivel,
        versionEscala = escala
    )
}
