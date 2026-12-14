package com.kiberkot.dailysync.data.repository

import com.kiberkot.dailysync.data.local.dao.DailySyncDao
import com.kiberkot.dailysync.data.local.entities.CatalogoDbtEntity
import com.kiberkot.dailysync.data.remote.CatalogoDbtApi
import com.kiberkot.dailysync.data.remote.HabilidadDbtDto
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.MockMakers
import org.mockito.Mockito
import java.io.IOException

class CatalogoDbtRepositoryTest {
    private val dao = Mockito.mock(
        DailySyncDao::class.java,
        Mockito.withSettings().mockMaker(MockMakers.PROXY)
    )
    private val local = CatalogoDbtEntity(2, "STOP guardado", "Tolerancia al Malestar", "Guía local")
    private val remoto = HabilidadDbtDto(2, "STOP", "Tolerancia al Malestar", "Haz una pausa.", listOf("Detente."))

    @Test
    fun falloDeRedConservaElCatalogoLocalDisponible(): Unit = runBlocking {
        Mockito.`when`(dao.obtenerCatalogoDbt()).thenReturn(flowOf(listOf(local)))
        val fallo = IOException("Red no disponible")
        val repositorio = repositorioConApi { throw fallo }
        val antes = repositorio.observarCatalogo().first()

        val error = runCatching { repositorio.actualizarCatalogo() }.exceptionOrNull()

        assertSame(fallo, error)
        assertEquals(local.nombreHabilidad, antes.single().nombre)
        assertEquals(antes, repositorio.observarCatalogo().first())
        Mockito.verify(dao, Mockito.times(2)).obtenerCatalogoDbt()
        Mockito.verifyNoMoreInteractions(dao)
    }

    @Test
    fun unaRespuestaValidaActualizaRoomConElMismoId(): Unit = runBlocking {
        val repositorio = repositorioConApi { listOf(remoto) }

        repositorio.actualizarCatalogo()

        val esperado = CatalogoDbtEntity(2, "STOP", "Tolerancia al Malestar", "Haz una pausa.\n\nPara practicar:\n\nDetente.")
        Mockito.verify(dao).reemplazarCatalogoDbt(listOf(esperado))
    }

    @Test
    fun unaRespuestaConIdsRepetidosSeRechazaAntesDeEscribir(): Unit = runBlocking {
        val repositorio = repositorioConApi { listOf(remoto, remoto.copy(nombre = "Duplicada")) }

        val error = runCatching { repositorio.actualizarCatalogo() }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
        Mockito.verifyNoInteractions(dao)
    }

    private fun repositorioConApi(respuesta: suspend () -> List<HabilidadDbtDto?>): CatalogoDbtRepository {
        return CatalogoDbtRepository(dao) {
            object : CatalogoDbtApi {
                override suspend fun obtenerCatalogo(endpoint: String) = respuesta()
            }
        }
    }
}
