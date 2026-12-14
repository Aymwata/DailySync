package com.kiberkot.dailysync.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OpcionesAdiccionTest {
    private val acciones = listOf(1, ADICCION_OTRA_ACCION, ADICCION_SIN_ACCION)

    @Test
    fun distinguirSinSeleccionDeAusenciaDeImpulso() {
        val incompleto = validarRegistroAdiccion(-1, "", null, acciones, "", "Cumplido")
        assertEquals(CampoAdiccion.IMPULSO, incompleto?.campo)

        assertNull(validarRegistroAdiccion(0, "", null, acciones, "", "Cumplido"))

        val sinObjetivo = validarRegistroAdiccion(0, "", null, acciones, "", "")
        assertEquals(CampoAdiccion.OBJETIVO, sinObjetivo?.campo)
    }

    @Test
    fun registraImpulsoSinInventarDesencadenanteNiAccion() {
        assertNull(validarRegistroAdiccion(4, ADICCION_DESENCADENANTE_NO_IDENTIFICADO,
            ADICCION_SIN_ACCION, acciones, "", "Parcialmente cumplido"))

        val sinDescripcion = validarRegistroAdiccion(2, "Estrés", ADICCION_OTRA_ACCION, acciones, "", "Cumplido")
        assertEquals(CampoAdiccion.ACCION, sinDescripcion?.campo)
    }
}
