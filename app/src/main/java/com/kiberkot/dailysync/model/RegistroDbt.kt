package com.kiberkot.dailysync.model

// Valores fuera de las escalas históricas, compatibles con la base de datos existente.
const val DBT_SIN_INTENSIDAD = -1
const val DBT_UTILIDAD_POR_DETERMINAR = 0

internal fun utilidadDbtValida(utilidad: Int): Boolean = utilidad in DBT_UTILIDAD_POR_DETERMINAR..5

data class RegistroDbt(
    val id: String,
    val usuarioId: String,
    val habilidadId: Int,
    val habilidadNombre: String,
    val modulo: String,
    val fechaHora: String,
    val situacion: String,
    val intensidad: Int,
    val utilidad: Int,
    val pendienteSync: Boolean,
    val versionEscala: Int = 2,
    val editado: Boolean = false
)

data class FormularioDbt(
    val habilidadId: Int? = null,
    val situacion: String = "",
    val utilidad: Int = -1
)
