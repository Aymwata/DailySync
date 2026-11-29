package com.kiberkot.dailysync.data.repository

import com.kiberkot.dailysync.BuildConfig
import com.kiberkot.dailysync.data.local.dao.DailySyncDao
import com.kiberkot.dailysync.data.remote.CatalogoDbtApi
import com.kiberkot.dailysync.data.remote.CatalogoDbtRemoto
import com.kiberkot.dailysync.data.remote.aCatalogoDbt
import com.kiberkot.dailysync.model.HabilidadDbt
import kotlinx.coroutines.flow.map

class CatalogoDbtRepository internal constructor(
    private val dao: DailySyncDao,
    private val api: () -> CatalogoDbtApi = { CatalogoDbtRemoto.api }
) {
    fun observarCatalogo() = dao.obtenerCatalogoDbt().map { catalogo ->
        catalogo.map { HabilidadDbt(it.idHabilidad, it.nombreHabilidad, it.moduloDbt, it.contenidoPsicoeducativo) }
    }

    suspend fun actualizarCatalogo() {
        val catalogo = api().obtenerCatalogo(BuildConfig.DBT_ENDPOINT).aCatalogoDbt()
        dao.asegurarCatalogoDbt(catalogo)
    }
}
