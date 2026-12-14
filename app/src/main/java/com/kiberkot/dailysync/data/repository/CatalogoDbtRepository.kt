package com.kiberkot.dailysync.data.repository

import com.kiberkot.dailysync.BuildConfig
import com.kiberkot.dailysync.data.local.dao.DailySyncDao
import com.kiberkot.dailysync.data.remote.CatalogoDbtApi
import com.kiberkot.dailysync.data.remote.CatalogoDbtRemoto
import com.kiberkot.dailysync.data.remote.aCatalogoDbt
import com.kiberkot.dailysync.model.HabilidadDbt
import com.kiberkot.dailysync.data.remote.DatosHabilidadDbt
import com.kiberkot.dailysync.data.remote.HabilidadDbtDto
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class CatalogoDbtRepository internal constructor(
    private val dao: DailySyncDao,
    private val api: () -> CatalogoDbtApi = { CatalogoDbtRemoto.api }
) {
    fun observarCatalogo() = dao.obtenerCatalogoDbt().map { catalogo ->
        catalogo.map { HabilidadDbt(it.idHabilidad, it.nombreHabilidad, it.moduloDbt, it.contenidoPsicoeducativo) }
    }

    companion object {
        private val editable = BuildConfig.DBT_ENDPOINT.endsWith("/api/v1/catalogos/dbt")
        private val operaciones = Mutex()
    }

    suspend fun actualizarCatalogo() = operaciones.withLock {
        val respuesta = api().obtenerCatalogo(BuildConfig.DBT_ENDPOINT)
        val catalogo = if (editable && respuesta.isEmpty()) emptyList() else respuesta.aCatalogoDbt()
        dao.reemplazarCatalogoDbt(catalogo)
    }

    private fun ruta(id: Int): String {
        check(editable)
        require(id > 0)
        return "${BuildConfig.DBT_ENDPOINT}/$id"
    }

    private fun autorizacion(clave: String): String {
        check(editable)
        require(clave.isNotBlank())
        return "Bearer ${clave.trim()}"
    }

    private suspend fun guardarRespuesta(dto: HabilidadDbtDto, id: Int? = null) {
        require(id == null || dto.id == id)
        dao.asegurarCatalogoDbt(listOf(dto).aCatalogoDbt())
    }

    suspend fun obtenerHabilidad(id: Int) = operaciones.withLock {
        guardarRespuesta(CatalogoDbtRemoto.habilidades.obtener(ruta(id)), id)
    }

    suspend fun crearHabilidad(datos: DatosHabilidadDbt, clave: String) = operaciones.withLock {
        guardarRespuesta(CatalogoDbtRemoto.habilidades.crear(BuildConfig.DBT_ENDPOINT, autorizacion(clave), datos))
    }

    suspend fun modificarHabilidad(id: Int, datos: DatosHabilidadDbt, clave: String) = operaciones.withLock {
        guardarRespuesta(CatalogoDbtRemoto.habilidades.modificar(ruta(id), autorizacion(clave), datos), id)
    }

    suspend fun eliminarHabilidad(id: Int, clave: String) = operaciones.withLock {
        CatalogoDbtRemoto.habilidades.eliminar(ruta(id), autorizacion(clave))
        dao.archivarHabilidadDbt(id)
    }
}
