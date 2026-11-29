package com.kiberkot.dailysync.data.remote

import androidx.annotation.Keep
import com.google.gson.annotations.SerializedName
import com.kiberkot.dailysync.BuildConfig
import com.kiberkot.dailysync.data.local.entities.CatalogoDbtEntity
import okhttp3.OkHttpClient
import okhttp3.HttpUrl.Companion.toHttpUrl
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Url
import java.util.concurrent.TimeUnit

internal interface CatalogoDbtApi {
    @GET
    suspend fun obtenerCatalogo(@Url endpoint: String): List<HabilidadDbtDto?>
}

internal object CatalogoDbtRemoto {
    val api: CatalogoDbtApi by lazy {
        val servidor = BuildConfig.DBT_ENDPOINT.toHttpUrl().newBuilder().encodedPath("/").build()
        Retrofit.Builder()
            .baseUrl(servidor)
            .client(OkHttpClient.Builder().callTimeout(8, TimeUnit.SECONDS).build())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(CatalogoDbtApi::class.java)
    }
}

@Keep
internal data class HabilidadDbtDto(
    @SerializedName("id") val id: Int?,
    @SerializedName("nombre") val nombre: String?,
    @SerializedName("modulo") val modulo: String?,
    @SerializedName("resumen") val resumen: String?,
    @SerializedName("pasos") val pasos: List<String?>?
)

internal fun List<HabilidadDbtDto?>.aCatalogoDbt(): List<CatalogoDbtEntity> {
    require(isNotEmpty()) { "El catálogo está vacío." }
    val ids = mutableSetOf<Int>()
    return map { habilidad ->
        val dto = requireNotNull(habilidad)
        val id = requireNotNull(dto.id)
        require(id > 0 && ids.add(id)) { "Identificador de habilidad inválido o repetido." }
        val pasos = requireNotNull(dto.pasos)
        require(pasos.isNotEmpty()) { "La habilidad debe incluir pasos." }
        val contenido = listOf(dto.resumen.requerido(), "Para practicar:") + pasos.map { it.requerido() }
        CatalogoDbtEntity(id, dto.nombre.requerido(), dto.modulo.requerido(), contenido.joinToString("\n\n"))
    }
}

private fun String?.requerido(): String = requireNotNull(this?.trim()?.takeIf { it.isNotEmpty() })
