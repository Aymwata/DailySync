package com.kiberkot.dailysync.model

import java.util.UUID

internal fun contextoAnimoValido(contexto: String): Boolean = contexto.trim().length in 3..60

// Catálogo sintético de Estado de Ánimo (Lemac DataLab)
data class CategoriaAnimo(
    val id: Int,
    val nombre: String
)

// Modelo de dominio para la capa de UI y ViewModel
data class RegistroAnimo(
    val id: String = UUID.randomUUID().toString(),
    val usuarioId: String,
    val categoriaId: Int,
    val categoriaNombre: String,
    val fechaHora: String,
    val nivelIntensidad: Int,
    val contexto: String,
    val notaOpcional: String? = null,
    val pendienteSync: Boolean = true,
    val versionEscala: Int = 2,
    val editado: Boolean = false
)
