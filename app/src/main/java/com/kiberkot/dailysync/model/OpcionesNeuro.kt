package com.kiberkot.dailysync.model

const val NEURO_SIN_ESTRATEGIA = 5
const val NEURO_UTILIDAD_NO_APLICA = 0
const val NEURO_UTILIDAD_AUN_NO_SE = 6

internal enum class EstrategiaNeuroBase(val id: Int, val etiqueta: String) {
    REDUCIR_ESTIMULOS(1, "Reducir estímulos"),
    DIVIDIR_TAREA(2, "Dividir la tarea en pasos"),
    RESPIRACION(3, "Respiración 4×4"),
    APOYO_VISUAL(4, "Lista o apoyo visual"),
    SIN_ESTRATEGIA(NEURO_SIN_ESTRATEGIA, "No usé una estrategia"),
    TEMPORIZADOR(6, "Usar un temporizador"),
    APOYO(7, "Pedir apoyo o un ajuste");

    companion object {
        fun desdeId(id: Int): EstrategiaNeuroBase? = entries.firstOrNull { it.id == id }
    }
}

enum class TipoRegistroNeuro(val clave: String, val etiqueta: String, val ejemploActividad: String) {
    RUTINA("rutina", "Rutina", "Ej. Preparé mi mochila"),
    ORGANIZACION_TAREAS("organizacion_tareas", "Organización de tareas", "Ej. Organicé los pasos de una entrega"),
    SOBRECARGA("sobrecarga", "Sobrecarga", "Ej. Estuve en una reunión muy ruidosa");

    companion object {
        fun desdeClave(clave: String?): TipoRegistroNeuro? = entries.firstOrNull { it.clave == clave }
    }
}

fun utilidadNeuroValida(valor: Int): Boolean = valor in 1..5 || valor == NEURO_UTILIDAD_AUN_NO_SE

fun etiquetaUtilidadNeuro(valor: Int): String = when (valor) {
    1 -> "Sin efecto"
    2 -> "Poco útil"
    3 -> "Algo útil"
    4 -> "Útil"
    5 -> "Muy útil"
    NEURO_UTILIDAD_AUN_NO_SE -> "Aún no lo sé"
    else -> "Selecciona una respuesta"
}

fun etiquetaSobrecargaNeuro(nivel: Int): String =
    if (nivel == 0) "Ninguna" else etiquetaIntensidad(nivel)

fun textoSobrecargaNeuro(nivel: Int, version: Int): String = when {
    version == 1 -> textoIntensidad(nivel, version)
    nivel in 0..4 -> "$nivel / 4 · ${etiquetaSobrecargaNeuro(nivel)}"
    else -> "Sin información"
}
