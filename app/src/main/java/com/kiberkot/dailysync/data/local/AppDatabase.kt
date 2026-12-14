package com.kiberkot.dailysync.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.google.gson.Gson
import com.kiberkot.dailysync.data.local.dao.DailySyncDao
import com.kiberkot.dailysync.data.remote.HabilidadDbtDto
import com.kiberkot.dailysync.data.remote.aCatalogoDbt
import com.kiberkot.dailysync.model.EstrategiaNeuroBase

// --- IMPORTS EXPLÍCITOS DE ENTIDADES ---
import com.kiberkot.dailysync.data.local.entities.UsuarioPruebaEntity
import com.kiberkot.dailysync.data.local.entities.CatalogoAnimoEntity
import com.kiberkot.dailysync.data.local.entities.RegistroAnimoEntity
import com.kiberkot.dailysync.data.local.entities.CatalogoDbtEntity
import com.kiberkot.dailysync.data.local.entities.RegistroDbtEntity
import com.kiberkot.dailysync.data.local.entities.CatalogoNeuroEntity
import com.kiberkot.dailysync.data.local.entities.RegistroNeuroEntity
import com.kiberkot.dailysync.data.local.entities.CatalogoAdiccionEntity
import com.kiberkot.dailysync.data.local.entities.RegistroAdiccionEntity
import com.kiberkot.dailysync.data.local.entities.RegistroDiarioVersionEntity
@Database(
    entities = [
        UsuarioPruebaEntity::class,
        CatalogoAnimoEntity::class,
        RegistroAnimoEntity::class,
        CatalogoDbtEntity::class,
        RegistroDbtEntity::class,
        CatalogoNeuroEntity::class,
        RegistroNeuroEntity::class,
        CatalogoAdiccionEntity::class,
        RegistroAdiccionEntity::class,
        RegistroDiarioVersionEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun dailySyncDao(): DailySyncDao

    companion object {
        val MIGRATION_4_5 = object : androidx.room.migration.Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Antes eran datos de ejemplo sin programación real. La nueva función requiere activación explícita.
                db.execSQL("UPDATE USUARIO_PRUEBA SET recordatorio_activo = 0")
            }
        }

        val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf("REGISTRO_ANIMO", "REGISTRO_DBT", "REGISTRO_NEURO", "REGISTRO_ADICCION").forEach { tabla ->
                    db.execSQL("ALTER TABLE $tabla ADD COLUMN version_escala INTEGER NOT NULL DEFAULT 1")
                    db.execSQL("ALTER TABLE $tabla ADD COLUMN editado INTEGER NOT NULL DEFAULT 0")
                }
                db.execSQL("ALTER TABLE REGISTRO_ADICCION ADD COLUMN otra_accion TEXT")
                db.execSQL("ALTER TABLE USUARIO_PRUEBA ADD COLUMN objetivo_adiccion TEXT NOT NULL DEFAULT 'Aplicar una acción protectora ante un impulso'")
            }
        }

        val MIGRATION_5_6 = migracionRegistrosDiarios

        val MIGRATION_6_7 = object : androidx.room.migration.Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE CATALOGO_DBT ADD COLUMN activa INTEGER NOT NULL DEFAULT 1")
            }
        }

        const val USUARIO_DEMO = "usr_demo_01"

        val catalogoAnimoInicial = listOf(
            CatalogoAnimoEntity(1, "Tranquilo"),
            CatalogoAnimoEntity(2, "Motivado"),
            CatalogoAnimoEntity(3, "Ansioso"),
            CatalogoAnimoEntity(11, "Enojado"),
            CatalogoAnimoEntity(4, "Estresado"),
            CatalogoAnimoEntity(5, "Desanimado"),
            CatalogoAnimoEntity(6, "Alegre"),
            CatalogoAnimoEntity(8, "Aliviado"),
            CatalogoAnimoEntity(12, "Frustrado"),
            CatalogoAnimoEntity(18, "Preocupado")
        )

        val catalogoNeuroInicial = EstrategiaNeuroBase.entries.map { estrategia ->
            CatalogoNeuroEntity(estrategia.id, estrategia.etiqueta)
        }

        val catalogoAdiccionInicial = listOf(
            CatalogoAdiccionEntity(idAccionProtectora = 1, nombreAccion = "Surfear el impulso (Urge Surfing - 10 min)"),
            CatalogoAdiccionEntity(idAccionProtectora = 2, nombreAccion = "Contacto con red de apoyo"),
            CatalogoAdiccionEntity(idAccionProtectora = 3, nombreAccion = "Cambio de entorno / Actividad física breve"),
            CatalogoAdiccionEntity(idAccionProtectora = 4, nombreAccion = "Distracción cognitiva inmediata"),
            CatalogoAdiccionEntity(idAccionProtectora = 5, nombreAccion = "Otra (especificar)"),
            CatalogoAdiccionEntity(idAccionProtectora = 6, nombreAccion = "No usé una acción protectora")
        )
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "dailysync_offline_db"
                )
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .addCallback(PrepopulateCallback(context.applicationContext))
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }

    // Se ejecuta antes de entregar la base abierta al DAO: no hay cargas en paralelo.
    internal class PrepopulateCallback(context: Context) : RoomDatabase.Callback() {
        private val catalogoDbtInicial by lazy {
            context.assets.open("catalogo_dbt.json").bufferedReader(Charsets.UTF_8).use { reader ->
                Gson().fromJson(reader, Array<HabilidadDbtDto>::class.java).toList().aCatalogoDbt()
            }
        }

        override fun onOpen(db: SupportSQLiteDatabase) {
            super.onOpen(db)
            db.beginTransaction()
            try {
                poblarDatosIniciales(db)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }

        private fun poblarDatosIniciales(db: SupportSQLiteDatabase) {
            val usuario = ContentValues().apply {
                put("id_usuario", USUARIO_DEMO)
                put("alias_ficticio", "UsuarioPrueba")
                put("correo", "demo@dailysync.app")
                put("password", "1234")
                put("token_sesion", "token_ficticio_123")
                put("recordatorio_activo", false)
                put("hora_recordatorio", "20:00")
            }
            db.insert("USUARIO_PRUEBA", SQLiteDatabase.CONFLICT_IGNORE, usuario)
            // Completar instalaciones antiguas sin reemplazar el usuario ni borrar sus registros.
            db.execSQL("""
                UPDATE USUARIO_PRUEBA SET
                    correo = CASE WHEN correo = '' THEN ? ELSE correo END,
                    password = CASE WHEN password = '' THEN ? ELSE password END
                WHERE id_usuario = ?
            """, arrayOf("demo@dailysync.app", "1234", USUARIO_DEMO))

            catalogoAnimoInicial.forEach { categoria ->
                actualizarCatalogo(db, "CATALOGO_ANIMO", "id_categoria", categoria.idCategoria,
                    ContentValues().apply { put("nombre_categoria", categoria.nombreCategoria) })
            }
            catalogoDbtInicial.forEach { habilidad ->
                // La semilla completa las filas ausentes y conserva las actualizaciones remotas.
                db.insert("CATALOGO_DBT", SQLiteDatabase.CONFLICT_IGNORE, ContentValues().apply {
                    put("id_habilidad", habilidad.idHabilidad)
                    put("nombre_habilidad", habilidad.nombreHabilidad)
                    put("modulo_dbt", habilidad.moduloDbt)
                    put("contenido_psicoeducativo", habilidad.contenidoPsicoeducativo)
                })
            }
            catalogoNeuroInicial.forEach { estrategia ->
                actualizarCatalogo(db, "CATALOGO_NEURO", "id_estrategia", estrategia.idEstrategia,
                    ContentValues().apply { put("nombre_estrategia", estrategia.nombreEstrategia) })
            }
            catalogoAdiccionInicial.forEach { accion ->
                actualizarCatalogo(db, "CATALOGO_ADICCION", "id_accion_protectora", accion.idAccionProtectora,
                    ContentValues().apply { put("nombre_accion", accion.nombreAccion) })
            }
        }

        private fun actualizarCatalogo(
            db: SupportSQLiteDatabase, tabla: String, columnaId: String,
            id: Int, valores: ContentValues
        ) {
            valores.put(columnaId, id)
            db.insert(tabla, SQLiteDatabase.CONFLICT_IGNORE, valores)
            // Actualizar la fila existente evita el DELETE implícito de REPLACE y su CASCADE.
            db.update(tabla, SQLiteDatabase.CONFLICT_ABORT, valores,
                "$columnaId = ?", arrayOf(id))
        }
    }
}
