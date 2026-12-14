package com.kiberkot.dailysync.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

internal data class DiaEvolucion(
    val dia: String,
    val etiqueta: String,
    val intensidad: Int?,
    val registroEnEscalaAnterior: Boolean
)

internal fun construirEvolucion(
    registros: List<RegistroHistorial>,
    ambito: AmbitoRegistro,
    dias: Int,
    hoy: Calendar
): List<DiaEvolucion> {
    val formatoDia = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { timeZone = hoy.timeZone }
    val formatoEtiqueta = SimpleDateFormat("dd/MM", Locale.ROOT).apply { timeZone = hoy.timeZone }
    val porDia = registros.asSequence()
        .filter { it.ambito == ambito }
        .groupBy { it.fechaHora.take(10) }

    val fecha = (hoy.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1 - dias) }
    return List(dias) {
        val dia = formatoDia.format(fecha.time)
        val registro = porDia[dia]?.maxByOrNull { it.fechaHora }
        val anterior = registro?.versionEscala == 1
        val punto = DiaEvolucion(
            dia = dia,
            etiqueta = formatoEtiqueta.format(fecha.time),
            intensidad = registro?.intensidad?.takeIf { !anterior && it in 0..4 },
            registroEnEscalaAnterior = anterior
        )
        fecha.add(Calendar.DAY_OF_YEAR, 1)
        punto
    }
}

internal fun RegistroHistorial.intensidadParaHistorial(): String? {
    if (intensidad < 0) return null
    return when (ambito) {
        AmbitoRegistro.ADICCIONES -> textoNivelImpulso(intensidad, versionEscala)
        AmbitoRegistro.NEURODESARROLLO -> textoSobrecargaNeuro(intensidad, versionEscala)
        else -> textoIntensidad(intensidad, versionEscala)
    }
}

internal fun AmbitoRegistro.tituloIntensidadHistorial(): String = when (this) {
    AmbitoRegistro.NEURODESARROLLO -> "Sobrecarga"
    AmbitoRegistro.ADICCIONES -> "Impulso"
    else -> "Intensidad"
}
