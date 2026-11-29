package com.kiberkot.dailysync.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidacionesAutorregistroTest {
    @Test
    fun contextoDeAnimoAceptaUnaDescripcion() {
        assertTrue(contextoAnimoValido("Terminé una tarea en casa"))
    }

    @Test
    fun contextoDeAnimoRechazaVacioYCuentaElTextoSinEspaciosExteriores() {
        for (contexto in listOf("", "   ", "  ab  ")) {
            assertFalse(contextoAnimoValido(contexto))
        }
    }

    @Test
    fun contextoDeAnimoRespetaLosLimitesDeLongitud() {
        assertTrue(contextoAnimoValido("  Hoy  "))
        assertTrue(contextoAnimoValido("a".repeat(60)))
        assertFalse(contextoAnimoValido("a".repeat(61)))
    }

    @Test
    fun utilidadDbtAceptaAunNoLoSe() {
        assertTrue(utilidadDbtValida(DBT_UTILIDAD_POR_DETERMINAR))
    }

    @Test
    fun utilidadDbtAceptaLaEscalaDelUnoAlCinco() {
        for (utilidad in 1..5) assertTrue(utilidadDbtValida(utilidad))
    }

    @Test
    fun utilidadDbtRechazaUnaRespuestaSinElegirOYFueraDeRango() {
        assertFalse(utilidadDbtValida(FormularioDbt().utilidad))
        assertFalse(utilidadDbtValida(6))
    }
}
