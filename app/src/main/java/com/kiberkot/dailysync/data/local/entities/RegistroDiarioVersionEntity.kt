package com.kiberkot.dailysync.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "REGISTRO_DIARIO_VERSION",
    foreignKeys = [
        ForeignKey(
            entity = UsuarioPruebaEntity::class,
            parentColumns = ["id_usuario"],
            childColumns = ["id_usuario"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["id_usuario", "ambito", "dia_registro", "modificado_en"])]
)
data class RegistroDiarioVersionEntity(
    @PrimaryKey @ColumnInfo(name = "id_version") val id: String,
    @ColumnInfo(name = "id_usuario") val usuarioId: String,
    val ambito: String,
    @ColumnInfo(name = "dia_registro") val dia: String,
    @ColumnInfo(name = "modificado_en") val modificadoEn: Long,
    val contenido: String,
    val enviada: Boolean = false
)
