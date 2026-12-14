package com.kiberkot.dailysync.data.repository

import com.kiberkot.dailysync.data.local.dao.DailySyncDao
import com.kiberkot.dailysync.data.local.entities.RegistroAdiccionEntity
import com.kiberkot.dailysync.data.local.entities.RegistroNeuroEntity
import java.util.UUID

class RegistroDiarioModificadoException : IllegalStateException("El registro del día cambió. Recárgalo antes de guardar.")

internal object RegistrosDiariosTransacciones {
    suspend fun guardarNeuro(dao: DailySyncDao, borrador: RegistroNeuroEntity, editar: Boolean) {
        val usuario = borrador.idUsuario
        val original = if (editar) dao.buscarNeuroActivo(usuario, borrador.idRegistro) ?: throw RegistroDiarioModificadoException() else null
        val fecha = original?.fechaHora ?: borrador.fechaHora
        val dia = original?.diaRegistro ?: fecha.take(10)
        val anterior = original ?: dao.buscarNeuroDelDia(usuario, dia)
        comprobarGuardado(editar, borrador.modificadoEn, anterior?.modificadoEn, anterior?.eliminado)
        prepararVersion(dao, usuario, original?.aVersionAnterior(dia))
        val registro = borrador.copy(
            idRegistro = anterior?.idRegistro ?: borrador.idRegistro,
            fechaHora = fecha, diaRegistro = dia, modificadoEn = siguienteInstante(anterior?.modificadoEn),
            eliminado = false, editado = editar, pendienteSync = true
        )
        dao.persistirNeuroDiario(registro)
        dao.guardarVersionDiaria(registro.aVersion().validada().paraRoom(usuario))
    }

    suspend fun guardarAdiccion(dao: DailySyncDao, borrador: RegistroAdiccionEntity, editar: Boolean) {
        val usuario = borrador.idUsuario
        val original = if (editar) dao.buscarAdiccionActiva(usuario, borrador.idRegistro) ?: throw RegistroDiarioModificadoException() else null
        val fecha = original?.fechaHora ?: borrador.fechaHora
        val dia = original?.diaRegistro ?: fecha.take(10)
        val anterior = original ?: dao.buscarAdiccionDelDia(usuario, dia)
        comprobarGuardado(editar, borrador.modificadoEn, anterior?.modificadoEn, anterior?.eliminado)
        prepararVersion(dao, usuario, original?.aVersionAnterior(dia))
        val registro = borrador.copy(
            idRegistro = anterior?.idRegistro ?: borrador.idRegistro,
            fechaHora = fecha, diaRegistro = dia, modificadoEn = siguienteInstante(anterior?.modificadoEn),
            eliminado = false, editado = editar, pendienteSync = true
        )
        dao.persistirAdiccionDiaria(registro)
        dao.guardarVersionDiaria(registro.aVersion().validada().paraRoom(usuario))
    }

    suspend fun eliminar(dao: DailySyncDao, usuario: String, ambito: String, id: String): Int = when (ambito) {
        AMBITO_DIARIO_NEURO -> dao.buscarNeuroActivo(usuario, id)?.let { original ->
            val dia = original.diaRegistro ?: original.fechaHora.take(10)
            prepararVersion(dao, usuario, original.aVersionAnterior(dia))
            val eliminado = original.copy(diaRegistro = dia, modificadoEn = siguienteInstante(original.modificadoEn),
                pendienteSync = true, eliminado = true)
            dao.persistirNeuroDiario(eliminado)
            dao.guardarVersionDiaria(eliminado.aVersion().paraRoom(usuario))
            1
        } ?: 0
        AMBITO_DIARIO_ADICCIONES -> dao.buscarAdiccionActiva(usuario, id)?.let { original ->
            val dia = original.diaRegistro ?: original.fechaHora.take(10)
            prepararVersion(dao, usuario, original.aVersionAnterior(dia))
            val eliminado = original.copy(diaRegistro = dia, modificadoEn = siguienteInstante(original.modificadoEn),
                pendienteSync = true, eliminado = true)
            dao.persistirAdiccionDiaria(eliminado)
            dao.guardarVersionDiaria(eliminado.aVersion().paraRoom(usuario))
            1
        } ?: 0
        else -> error("Ámbito sin registro diario")
    }

    suspend fun incorporar(dao: DailySyncDao, usuario: String, versiones: List<RegistroDiarioVersion>) {
        versiones.forEach { version ->
            version.validada()
            dao.guardarVersionDiaria(version.paraRoom(usuario, enviada = true))
            dao.marcarVersionDiariaEnviada(usuario, version.id)
        }
        versiones.map { it.ambito to it.dia }.distinct().forEach { (ambito, dia) ->
            val ganadora = requireNotNull(dao.ultimaVersionDiaria(usuario, ambito, dia))
            aplicarVersion(dao, usuario, ganadora.version(), pendiente = !ganadora.enviada)
        }
    }

    private suspend fun aplicarVersion(dao: DailySyncDao, usuario: String, revision: RegistroDiarioVersion, pendiente: Boolean) {
        val editado = dao.contarVersionesDiarias(usuario, revision.ambito, revision.dia) > 1
        revision.neuro?.let { datos ->
            val actual = dao.buscarNeuroDelDia(usuario, revision.dia)
            if (actual != null && actual.aVersion(revision.id) == revision && actual.pendienteSync == pendiente && actual.editado == editado) return
            dao.persistirNeuroDiario(RegistroNeuroEntity(
                idRegistro = actual?.idRegistro ?: UUID.randomUUID().toString(), idUsuario = usuario,
                idEstrategia = datos.estrategiaId, fechaHora = revision.fechaHora, tipoActividad = datos.actividad,
                nivelSobrecarga = datos.sobrecarga, contexto = datos.entorno, resultadoPercibido = datos.utilidad,
                pendienteSync = pendiente, versionEscala = revision.escala,
                editado = actual?.editado == true || editado,
                tipoRegistro = datos.tipo, diaRegistro = revision.dia, modificadoEn = revision.modificadoEn,
                eliminado = revision.eliminado
            ))
        }
        revision.adicciones?.let { datos ->
            val actual = dao.buscarAdiccionDelDia(usuario, revision.dia)
            if (actual != null && actual.aVersion(revision.id) == revision && actual.pendienteSync == pendiente && actual.editado == editado) return
            dao.persistirAdiccionDiaria(RegistroAdiccionEntity(
                idRegistro = actual?.idRegistro ?: UUID.randomUUID().toString(), idUsuario = usuario,
                idAccionProtectora = datos.accionId, fechaHora = revision.fechaHora, nivelImpulso = datos.impulso,
                desencadenante = datos.desencadenante, estadoObjetivo = datos.objetivo, otraAccion = datos.otraAccion,
                pendienteSync = pendiente, versionEscala = revision.escala,
                editado = actual?.editado == true || editado,
                diaRegistro = revision.dia, modificadoEn = revision.modificadoEn, eliminado = revision.eliminado
            ))
        }
    }

    private suspend fun prepararVersion(dao: DailySyncDao, usuario: String, anterior: RegistroDiarioVersion?) {
        if (anterior != null && dao.ultimaVersionDiaria(usuario, anterior.ambito, anterior.dia) == null) {
            dao.guardarVersionDiaria(anterior.paraRoom(usuario))
        }
    }

    private fun comprobarGuardado(editar: Boolean, borrador: Long, actual: Long?, eliminado: Boolean?) {
        val disponible = if (editar) actual == borrador else actual == null || eliminado == true
        if (!disponible) throw RegistroDiarioModificadoException()
    }

    private fun siguienteInstante(anterior: Long?) = maxOf(System.currentTimeMillis(), (anterior ?: 0) + 1)

    private fun RegistroNeuroEntity.aVersionAnterior(dia: String) =
        copy(diaRegistro = dia, modificadoEn = modificadoEn.takeIf { it > 0 } ?: instanteAnterior(fechaHora)).aVersion()

    private fun RegistroAdiccionEntity.aVersionAnterior(dia: String) =
        copy(diaRegistro = dia, modificadoEn = modificadoEn.takeIf { it > 0 } ?: instanteAnterior(fechaHora)).aVersion()

    private fun instanteAnterior(fecha: String) = instanteDeRegistro(fecha)?.coerceAtLeast(1) ?: 1
}
