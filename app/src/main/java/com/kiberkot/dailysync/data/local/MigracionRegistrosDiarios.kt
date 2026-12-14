package com.kiberkot.dailysync.data.local

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.kiberkot.dailysync.data.repository.AMBITO_DIARIO_ADICCIONES
import com.kiberkot.dailysync.data.repository.AMBITO_DIARIO_NEURO
import com.kiberkot.dailysync.data.repository.DatosAdiccionesDiario
import com.kiberkot.dailysync.data.repository.DatosNeuroDiario
import com.kiberkot.dailysync.data.repository.RegistroDiarioVersion
import com.kiberkot.dailysync.data.repository.instanteDeRegistro
import java.util.UUID

internal val migracionRegistrosDiarios = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""CREATE TABLE IF NOT EXISTS REGISTRO_DIARIO_VERSION (
            id_version TEXT NOT NULL PRIMARY KEY, id_usuario TEXT NOT NULL, ambito TEXT NOT NULL,
            dia_registro TEXT NOT NULL, modificado_en INTEGER NOT NULL, contenido TEXT NOT NULL,
            enviada INTEGER NOT NULL, FOREIGN KEY(id_usuario) REFERENCES USUARIO_PRUEBA(id_usuario)
            ON UPDATE NO ACTION ON DELETE CASCADE)""")
        db.execSQL("""CREATE INDEX IF NOT EXISTS index_REGISTRO_DIARIO_VERSION_id_usuario_ambito_dia_registro_modificado_en
            ON REGISTRO_DIARIO_VERSION(id_usuario, ambito, dia_registro, modificado_en)""")
        db.execSQL("ALTER TABLE REGISTRO_NEURO ADD COLUMN tipo_registro TEXT")
        listOf("REGISTRO_NEURO" to AMBITO_DIARIO_NEURO, "REGISTRO_ADICCION" to AMBITO_DIARIO_ADICCIONES)
            .forEach { (tabla, ambito) ->
                db.execSQL("ALTER TABLE $tabla ADD COLUMN dia_registro TEXT")
                db.execSQL("ALTER TABLE $tabla ADD COLUMN modificado_en INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE $tabla ADD COLUMN eliminado INTEGER NOT NULL DEFAULT 0")
                migrarRegistros(db, tabla, ambito)
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_${tabla}_id_usuario_dia_registro ON $tabla(id_usuario, dia_registro)")
            }
    }
}

private fun migrarRegistros(db: SupportSQLiteDatabase, tabla: String, ambito: String) {
    val instantes = mutableMapOf<Pair<String, String>, Long>()
    // Materializar antes de modificar la tabla que se está leyendo.
    val filas = db.query("SELECT * FROM $tabla ORDER BY fecha_hora DESC, id_registro DESC").use { cursor ->
        buildList {
            while (cursor.moveToNext()) {
                val fecha = cursor.texto("fecha_hora")
                val instante = instanteDeRegistro(fecha) ?: continue
                add(Triple(cursor.texto("id_registro"), cursor.texto("id_usuario"), cursor.version(ambito, fecha, instante)))
            }
        }
    }
    filas.forEach { (id, usuario, base) ->
        val clave = usuario to base.dia
        val anterior = instantes[clave]
        val conservar = anterior == null
        val instante = if (anterior == null) base.modificadoEn else minOf(base.modificadoEn, anterior - 1).coerceAtLeast(1)
        instantes[clave] = instante
        val version = base.copy(modificadoEn = instante).paraRoom(usuario)
        db.insert("REGISTRO_DIARIO_VERSION", SQLiteDatabase.CONFLICT_ABORT, ContentValues().apply {
            put("id_version", version.id)
            put("id_usuario", version.usuarioId)
            put("ambito", version.ambito)
            put("dia_registro", version.dia)
            put("modificado_en", version.modificadoEn)
            put("contenido", version.contenido)
            put("enviada", false)
        })
        db.execSQL("UPDATE $tabla SET dia_registro = ?, modificado_en = ?, eliminado = ?, pendiente_sync = 1 WHERE id_registro = ?",
            arrayOf(if (conservar) base.dia else null, version.modificadoEn, if (conservar) 0 else 1, id))
    }
}

private fun Cursor.version(ambito: String, fecha: String, instante: Long) = RegistroDiarioVersion(
    id = UUID.randomUUID().toString(), ambito = ambito, dia = fecha.take(10), fechaHora = fecha,
    modificadoEn = instante.coerceAtLeast(1), eliminado = false, escala = entero("version_escala"),
    neuro = if (ambito == AMBITO_DIARIO_NEURO) DatosNeuroDiario(
        null, texto("tipo_actividad"), entero("nivel_sobrecarga"), texto("contexto"),
        entero("id_estrategia"), entero("resultado_percibido")
    ) else null,
    adicciones = if (ambito == AMBITO_DIARIO_ADICCIONES) DatosAdiccionesDiario(
        entero("nivel_impulso"), texto("desencadenante"), entero("id_accion_protectora"),
        getString(getColumnIndexOrThrow("otra_accion")), texto("estado_objetivo")
    ) else null
)

private fun Cursor.texto(columna: String): String = getString(getColumnIndexOrThrow(columna))
private fun Cursor.entero(columna: String): Int = getInt(getColumnIndexOrThrow(columna))
