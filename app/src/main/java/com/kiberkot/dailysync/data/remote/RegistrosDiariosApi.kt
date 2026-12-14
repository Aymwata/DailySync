package com.kiberkot.dailysync.data.remote

import androidx.annotation.Keep
import com.kiberkot.dailysync.BuildConfig
import com.kiberkot.dailysync.data.repository.RegistroDiarioVersion
import okhttp3.OkHttpClient
import okhttp3.HttpUrl.Companion.toHttpUrl
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Url
import java.util.concurrent.TimeUnit

@Keep
internal data class LoteRegistrosDiarios(val versiones: List<RegistroDiarioVersion>)

internal interface RegistrosDiariosApi {
    @POST
    suspend fun intercambiar(
        @Url endpoint: String,
        @Header("Authorization") credencial: String,
        @Body lote: LoteRegistrosDiarios
    ): LoteRegistrosDiarios
}

internal object RegistrosDiariosRemoto {
    val api: RegistrosDiariosApi by lazy {
        Retrofit.Builder()
            .baseUrl(BuildConfig.REGISTROS_ENDPOINT.toHttpUrl().newBuilder().encodedPath("/").build())
            .client(OkHttpClient.Builder().callTimeout(8, TimeUnit.SECONDS).build())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(RegistrosDiariosApi::class.java)
    }
}
