package com.kiberkot.dailysync.viewmodel

import com.kiberkot.dailysync.model.CategoriaAnimo
import com.kiberkot.dailysync.model.RegistroAnimo
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoriaAnimoTest {
    private val activa = CategoriaAnimo(1, "Tranquilo")
    private val retirada = CategoriaAnimo(7, "Gratitud")
    private val registro = RegistroAnimo(
        id = "registro-anterior",
        usuarioId = "cuenta-de-prueba",
        categoriaId = retirada.id,
        categoriaNombre = retirada.nombre,
        fechaHora = "2026-11-01 09:00:00",
        nivelIntensidad = 2,
        contexto = "Una caminata"
    )
    private val edicion = AnimoUiState(
        categorias = listOf(activa),
        historial = listOf(registro),
        idRegistroExistente = registro.id,
        editando = true,
        categoriaSeleccionada = retirada
    )

    @Test
    fun permiteEditarUnRegistroQueConservaSuEmocionRetirada() {
        assertTrue(edicion.categoriaValidaParaGuardar)
    }

    @Test
    fun permiteCambiarLaEmocionPorUnaActiva() {
        assertTrue(edicion.copy(categoriaSeleccionada = activa).categoriaValidaParaGuardar)
    }

    @Test
    fun rechazaLaEmocionRetiradaAlCrearUnRegistroNuevo() {
        val nuevo = AnimoUiState(categorias = listOf(activa), categoriaSeleccionada = retirada)
        assertFalse(nuevo.categoriaValidaParaGuardar)
    }

    @Test
    fun rechazaUnaEmocionRetiradaDistintaDeLaOriginal() {
        val otra = CategoriaAnimo(9, "Esperanza")
        assertFalse(edicion.copy(categoriaSeleccionada = otra).categoriaValidaParaGuardar)
    }
}
