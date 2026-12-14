package com.kiberkot.dailysync.data.repository

import androidx.annotation.Keep
import com.google.gson.Gson
import com.kiberkot.dailysync.data.local.entities.RegistroAdiccionEntity
import com.kiberkot.dailysync.data.local.entities.RegistroDiarioVersionEntity
import com.kiberkot.dailysync.data.local.entities.RegistroNeuroEntity
import com.kiberkot.dailysync.model.EstrategiaNeuroBase
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

private val gson = Gson()

const val AMBITO_DIARIO_NEURO = "neurodesarrollo"
const val AMBITO_DIARIO_ADICCIONES = "adicciones"

@Keep
data class RegistroDiarioVersion(
    val id: String,
    val ambito: String,
    val dia: String,
    val fechaHora: String,
    val modificadoEn: Long,
    val eliminado: Boolean,
    val escala: Int,
    val neuro: DatosNeuroDiario? = null,
    val adicciones: DatosAdiccionesDiario? = null
) {
    fun validada(): RegistroDiarioVersion {
        require(id.isNotBlank() && id.length <= 128 && modificadoEn > 0)
        require(dia.length == 10 && fechaHora.startsWith("$dia ") && escala in 1..2)
        require(instanteDeRegistro(fechaHora) != null)
        require(
            (ambito == AMBITO_DIARIO_NEURO && neuro != null && adicciones == null) ||
                (ambito == AMBITO_DIARIO_ADICCIONES && adicciones != null && neuro == null)
        )
        val maximo = if (escala == 1) 10 else 4
        neuro?.let {
            require(it.actividad.isNotBlank() && it.sobrecarga in 0..maximo)
            require(EstrategiaNeuroBase.desdeId(it.estrategiaId) != null && it.utilidad in (if (escala == 1) -1..10 else 0..6))
            require(it.tipo == null || it.tipo in setOf("rutina", "organizacion_tareas", "sobrecarga"))
        }
        adicciones?.let {
            require(it.impulso in 0..maximo && it.accionId in 1..6 && it.objetivo.isNotBlank())
        }
        return this
    }

    fun paraRoom(usuarioId: String, enviada: Boolean = false) =
        RegistroDiarioVersionEntity(id, usuarioId, ambito, dia, modificadoEn, gson.toJson(this), enviada)
}

@Keep
data class DatosNeuroDiario(
    val tipo: String?,
    val actividad: String,
    val sobrecarga: Int,
    val entorno: String,
    val estrategiaId: Int,
    val utilidad: Int
)

@Keep
data class DatosAdiccionesDiario(
    val impulso: Int,
    val desencadenante: String,
    val accionId: Int,
    val otraAccion: String?,
    val objetivo: String
)

internal fun RegistroDiarioVersionEntity.version() =
    requireNotNull(gson.fromJson(contenido, RegistroDiarioVersion::class.java)).validada()

internal fun fechaLocal() = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.ROOT).apply {
    isLenient = false
}

internal fun instanteDeRegistro(fecha: String): Long? {
    val formato = when (fecha.length) {
        23 -> fechaLocal()
        19 -> SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).apply { isLenient = false }
        else -> return null
    }
    formato.timeZone = TimeZone.getTimeZone("UTC")
    val posicion = ParsePosition(0)
    return formato.parse(fecha, posicion)?.time?.takeIf { posicion.index == fecha.length }
}

internal fun diaRegistroActual() = fechaLocal().format(Date()).take(10)

internal fun RegistroNeuroEntity.aVersion(id: String = UUID.randomUUID().toString()) =
    RegistroDiarioVersion(
        id, AMBITO_DIARIO_NEURO, requireNotNull(diaRegistro), fechaHora, modificadoEn,
        eliminado, versionEscala,
        neuro = DatosNeuroDiario(tipoRegistro, tipoActividad, nivelSobrecarga, contexto, idEstrategia, resultadoPercibido)
    )

internal fun RegistroAdiccionEntity.aVersion(id: String = UUID.randomUUID().toString()) =
    RegistroDiarioVersion(
        id, AMBITO_DIARIO_ADICCIONES, requireNotNull(diaRegistro), fechaHora, modificadoEn,
        eliminado, versionEscala,
        adicciones = DatosAdiccionesDiario(nivelImpulso, desencadenante, idAccionProtectora, otraAccion, estadoObjetivo)
    )
