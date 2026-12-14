package com.kiberkot.dailysync.model

const val ADICCION_OTRA_ACCION = 5
const val ADICCION_SIN_ACCION = 6
const val ADICCION_OTRO_DESENCADENANTE = "Otro (especificar)"
const val ADICCION_DESENCADENANTE_NO_IDENTIFICADO = "No identifiqué qué lo desencadenó"

val DESENCADENANTES_ADICCION = listOf(
    "Estrés",
    "Conflicto interpersonal",
    "Entorno asociado al consumo",
    "Aburrimiento",
    ADICCION_DESENCADENANTE_NO_IDENTIFICADO,
    ADICCION_OTRO_DESENCADENANTE
)

val ESTADOS_OBJETIVO = listOf("Cumplido", "Parcialmente cumplido", "No cumplido")

enum class CampoAdiccion { IMPULSO, DESENCADENANTE, ACCION, OBJETIVO }

internal data class ErrorRegistroAdiccion(val campo: CampoAdiccion, val mensaje: String)

internal fun validarRegistroAdiccion(
    intensidad: Int,
    desencadenante: String,
    accionId: Int?,
    accionesDisponibles: Collection<Int>,
    otraAccion: String,
    estadoObjetivo: String
): ErrorRegistroAdiccion? {
    if (intensidad !in 0..4) {
        return ErrorRegistroAdiccion(CampoAdiccion.IMPULSO, "Selecciona un nivel de impulso de 0 a 4.")
    }
    if (intensidad > 0) {
        when {
            desencadenante.isBlank() -> return ErrorRegistroAdiccion(
                CampoAdiccion.DESENCADENANTE, "Selecciona un desencadenante o indica que no lo identificaste."
            )
            desencadenante.trim().length > 250 -> return ErrorRegistroAdiccion(
                CampoAdiccion.DESENCADENANTE, "El desencadenante admite hasta 250 caracteres."
            )
            accionId == null || accionId !in accionesDisponibles -> return ErrorRegistroAdiccion(
                CampoAdiccion.ACCION, "Selecciona una acción o indica que no usaste una."
            )
            accionId == ADICCION_OTRA_ACCION && otraAccion.trim().length !in 3..250 -> {
                return ErrorRegistroAdiccion(CampoAdiccion.ACCION, "Describe la otra acción (3 a 250 caracteres).")
            }
        }
    }
    return if (estadoObjetivo in ESTADOS_OBJETIVO) null
    else ErrorRegistroAdiccion(CampoAdiccion.OBJETIVO, "Indica cómo te fue con el objetivo.")
}

fun etiquetaImpulso(nivel: Int): String = if (nivel == 0) "Sin impulso" else etiquetaIntensidad(nivel)

fun textoNivelImpulso(nivel: Int, versionEscala: Int): String =
    if (versionEscala != 1 && nivel == 0) "0 / 4 · Sin impulso"
    else textoIntensidad(nivel, versionEscala, maximoAnterior = 10)
