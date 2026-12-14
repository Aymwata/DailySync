package com.kiberkot.dailysync.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import com.kiberkot.dailysync.BuildConfig
import com.kiberkot.dailysync.data.local.AppDatabase
import com.kiberkot.dailysync.data.local.dao.DailySyncDao
import com.kiberkot.dailysync.data.local.entities.RegistroAdiccionEntity
import com.kiberkot.dailysync.data.local.entities.RegistroNeuroEntity
import com.kiberkot.dailysync.data.remote.LoteRegistrosDiarios
import com.kiberkot.dailysync.data.remote.RegistrosDiariosRemoto
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Credentials
import java.io.IOException

class RegistrosDiariosRepository(private val dao: DailySyncDao) {
    constructor(base: AppDatabase) : this(base.dailySyncDao())

    fun observarNeuroDelDia(usuarioId: String) = dao.observarNeuroDelDia(usuarioId, diaRegistroActual())

    fun observarAdiccionDelDia(usuarioId: String) = dao.observarAdiccionDelDia(usuarioId, diaRegistroActual())

    suspend fun guardarNeuro(registro: RegistroNeuroEntity, editar: Boolean) = dao.guardarNeuroDiario(registro, editar)

    suspend fun guardarAdiccion(registro: RegistroAdiccionEntity, editar: Boolean) = dao.guardarAdiccionDiaria(registro, editar)

    fun observarVersionesAnteriores(usuarioId: String, ambito: String, dia: String) =
        dao.observarVersionesDiarias(usuarioId, ambito, dia).map { versiones ->
            versiones.drop(1).map { it.version() }
        }

    fun observarPendientes(usuarioId: String) = dao.observarVersionesDiariasPendientes(usuarioId)

    suspend fun sincronizar(usuarioId: String) = sincronizacion.withLock {
        check(disponible)
        val usuario = requireNotNull(dao.obtenerUsuario(usuarioId))
        require(':' !in usuarioId && usuario.password.isNotBlank())
        val credencial = Credentials.basic(usuarioId, usuario.password, Charsets.UTF_8)
        do {
            val enviadas = dao.versionesDiariasPendientes(usuarioId).map { it.version() }
            val recibidas = RegistrosDiariosRemoto.api.intercambiar(
                BuildConfig.REGISTROS_ENDPOINT, credencial, LoteRegistrosDiarios(enviadas)
            ).versiones
            val porId = recibidas.associateBy(RegistroDiarioVersion::id)
            if (porId.size != recibidas.size || enviadas.any { version -> porId[version.id] != version }) {
                throw IOException("El servidor no confirmó el lote de registros.")
            }
            dao.incorporarVersionesDiarias(usuarioId, recibidas)
        } while (enviadas.size == 200)
    }

    companion object {
        private val sincronizacion = Mutex()
        val disponible: Boolean get() = BuildConfig.REGISTROS_ENDPOINT.isNotBlank()
    }
}

internal fun cambiosDeRed(context: Context) = callbackFlow {
    val conectividad = context.getSystemService(ConnectivityManager::class.java)
    val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) { trySend(Unit) }
    }
    conectividad.registerDefaultNetworkCallback(callback)
    awaitClose { conectividad.unregisterNetworkCallback(callback) }
}
