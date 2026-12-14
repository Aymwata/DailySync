package com.kiberkot.dailysync.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kiberkot.dailysync.data.local.AppDatabase
import com.kiberkot.dailysync.data.local.dao.DailySyncDao
import com.kiberkot.dailysync.data.local.entities.CatalogoAdiccionEntity
import com.kiberkot.dailysync.data.local.entities.RegistroAdiccionEntity
import com.kiberkot.dailysync.data.repository.RegistrosDiariosRepository
import com.kiberkot.dailysync.data.repository.RegistroDiarioModificadoException
import com.kiberkot.dailysync.data.repository.fechaLocal
import com.kiberkot.dailysync.model.ADICCION_OTRA_ACCION
import com.kiberkot.dailysync.model.ADICCION_OTRO_DESENCADENANTE
import com.kiberkot.dailysync.model.ADICCION_SIN_ACCION
import com.kiberkot.dailysync.model.CampoAdiccion
import com.kiberkot.dailysync.model.DESENCADENANTES_ADICCION
import com.kiberkot.dailysync.model.ESTADOS_OBJETIVO
import com.kiberkot.dailysync.model.validarRegistroAdiccion
import com.kiberkot.dailysync.utils.NotificationHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Date
import java.util.UUID

data class AdiccionUiState(
    val versionEscala: Int = 2,
    val editado: Boolean = false,
    val objetivoPersonal: String = "",
    val otroDesencadenante: Boolean = false,
    val otraAccion: String = "",
    val mostrarApoyo: Boolean = false,
    val catalogoAcciones: List<CatalogoAdiccionEntity> = emptyList(),
    val idRegistroExistente: String? = null,
    val editando: Boolean = false,
    val idAccionSeleccionada: Int? = null,
    val nivelImpulso: Int = -1,
    val desencadenante: String = "",
    val estadoObjetivo: String = "",
    val fechaHora: String = "",
    val errorMsg: String? = null,
    val campoError: CampoAdiccion? = null,
    val isLoading: Boolean = true,
    val guardando: Boolean = false,
    val cargaFallida: Boolean = false,
    val noDisponible: Boolean = false,
    val requiereRecarga: Boolean = false,
    val guardadoExitoso: Boolean = false
) {
    val tieneImpulso: Boolean get() = nivelImpulso > 0
}

class AdiccionViewModel @JvmOverloads constructor(
    application: Application,
    private val dao: DailySyncDao = AppDatabase.getDatabase(application).dailySyncDao()
) : AndroidViewModel(application) {
    private val notificationHelper = NotificationHelper(application)
    private val repositorio = RegistrosDiariosRepository(dao)
    private val _uiState = MutableStateFlow(AdiccionUiState())
    val uiState: StateFlow<AdiccionUiState> = _uiState.asStateFlow()
    private var cargaJob: Job? = null
    private var claveCarga: Triple<String, String?, Boolean>? = null
    private var registroBase: RegistroAdiccionEntity? = null

    fun cargar(usuarioId: String, registroId: String? = null, soloLectura: Boolean = false) {
        val clave = Triple(usuarioId, registroId, soloLectura)
        val estado = uiState.value
        if (estado.guardando || (claveCarga == clave && cargaJob?.isActive == true &&
                !estado.cargaFallida && !estado.noDisponible && !estado.guardadoExitoso && !estado.requiereRecarga)
        ) return
        cargaJob?.cancel()
        claveCarga = clave
        registroBase = null
        _uiState.value = AdiccionUiState(editando = registroId != null)
        cargaJob = viewModelScope.launch {
            try {
                val usuario = requireNotNull(dao.obtenerUsuario(usuarioId))
                var inicializado = false
                val registroFlow = registroId?.let { dao.observarRegistroAdiccion(it, usuarioId) }
                    ?: repositorio.observarAdiccionDelDia(usuarioId)
                combine(dao.obtenerCatalogoAdiccion(), registroFlow) { catalogo, registro -> catalogo to registro }
                    .collect { (catalogo, registro) ->
                        val datos = registro?.takeIf { !inicializado || soloLectura }
                        if (datos != null) registroBase = datos
                        _uiState.update { actual ->
                            val base = if (datos != null) actual.conRegistro(datos, soloLectura) else actual
                            val noDisponible = registro == null && (registroId != null || base.idRegistroExistente != null)
                            base.copy(
                                catalogoAcciones = catalogo,
                                objetivoPersonal = usuario.objetivoAdiccion,
                                isLoading = false,
                                cargaFallida = false,
                                noDisponible = noDisponible,
                                errorMsg = if (noDisponible) "No se encontró el registro solicitado." else base.errorMsg
                            )
                        }
                        inicializado = true
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, cargaFallida = true,
                    errorMsg = "No se pudieron cargar los datos. Intenta nuevamente.") }
            }
        }
    }

    private fun AdiccionUiState.conRegistro(registro: RegistroAdiccionEntity, soloLectura: Boolean): AdiccionUiState {
        val sinImpulsoRegistrado = !soloLectura && registro.nivelImpulso == 0 &&
            registro.desencadenante.isBlank() && registro.idAccionProtectora == ADICCION_SIN_ACCION
        return copy(
            idRegistroExistente = registro.idRegistro,
            editando = true,
            versionEscala = registro.versionEscala,
            editado = registro.editado,
            nivelImpulso = if (!soloLectura && registro.versionEscala == 1) -1 else registro.nivelImpulso,
            desencadenante = registro.desencadenante,
            otroDesencadenante = registro.desencadenante.isNotBlank() &&
                registro.desencadenante !in DESENCADENANTES_ADICCION.dropLast(1),
            otraAccion = registro.otraAccion.orEmpty(),
            idAccionSeleccionada = registro.idAccionProtectora.takeUnless { sinImpulsoRegistrado },
            estadoObjetivo = registro.estadoObjetivo.takeIf { soloLectura || it in ESTADOS_OBJETIVO }.orEmpty(),
            fechaHora = registro.fechaHora
        )
    }

    private fun cambiar(campo: CampoAdiccion, transformar: (AdiccionUiState) -> AdiccionUiState) {
        _uiState.update { actual ->
            if (actual.isLoading || actual.guardando || actual.guardadoExitoso || actual.cargaFallida || actual.noDisponible) {
                actual
            } else {
                val nuevo = transformar(actual)
                if (!actual.requiereRecarga && (actual.campoError == campo || campo == CampoAdiccion.IMPULSO)) {
                    nuevo.copy(errorMsg = null, campoError = null)
                } else nuevo
            }
        }
    }

    fun cambiarNivelImpulso(valor: Int) = cambiar(CampoAdiccion.IMPULSO) { it.copy(nivelImpulso = valor) }

    fun cambiarDesencadenante(valor: String) = cambiar(CampoAdiccion.DESENCADENANTE) { it.copy(desencadenante = valor) }

    fun seleccionarDesencadenante(valor: String) {
        cambiar(CampoAdiccion.DESENCADENANTE) {
            val otro = valor == ADICCION_OTRO_DESENCADENANTE
            val desencadenante = if (otro && it.otroDesencadenante) it.desencadenante else if (otro) "" else valor
            it.copy(otroDesencadenante = otro, desencadenante = desencadenante)
        }
    }

    fun cambiarOtraAccion(valor: String) = cambiar(CampoAdiccion.ACCION) { it.copy(otraAccion = valor) }

    fun cerrarApoyo() { _uiState.update { it.copy(mostrarApoyo = false) } }

    fun seleccionarAccion(id: Int) = cambiar(CampoAdiccion.ACCION) { it.copy(idAccionSeleccionada = id) }

    fun cambiarEstadoObjetivo(valor: String) = cambiar(CampoAdiccion.OBJETIVO) { it.copy(estadoObjetivo = valor) }

    fun guardarRegistro(usuarioId: String) {
        val state = uiState.value
        val clave = claveCarga ?: return
        if (usuarioId != clave.first || clave.third || state.isLoading || state.guardando ||
            state.guardadoExitoso || state.noDisponible || state.cargaFallida || state.requiereRecarga
        ) return
        val error = validarRegistroAdiccion(
            state.nivelImpulso, state.desencadenante, state.idAccionSeleccionada,
            state.catalogoAcciones.map { it.idAccionProtectora }, state.otraAccion, state.estadoObjetivo
        )
        if (error != null) {
            _uiState.update { it.copy(errorMsg = error.mensaje, campoError = error.campo) }
            return
        }

        val previo = registroBase
        _uiState.update { it.copy(guardando = true, errorMsg = null, campoError = null) }
        viewModelScope.launch {
            try {
                val accion = if (state.tieneImpulso) requireNotNull(state.idAccionSeleccionada) else ADICCION_SIN_ACCION
                val desencadenante = if (state.tieneImpulso) state.desencadenante.trim() else ""
                val otraAccion = state.otraAccion.trim().takeIf { accion == ADICCION_OTRA_ACCION }
                val registro = previo?.copy(
                    idAccionProtectora = accion, nivelImpulso = state.nivelImpulso, desencadenante = desencadenante,
                    estadoObjetivo = state.estadoObjetivo, otraAccion = otraAccion, versionEscala = 2
                ) ?: RegistroAdiccionEntity(
                    idRegistro = UUID.randomUUID().toString(), idUsuario = usuarioId, idAccionProtectora = accion,
                    fechaHora = fechaLocal().format(Date()),
                    nivelImpulso = state.nivelImpulso, desencadenante = desencadenante,
                    estadoObjetivo = state.estadoObjetivo, otraAccion = otraAccion
                )
                repositorio.guardarAdiccion(registro, editar = previo != null)
            } catch (e: CancellationException) {
                throw e
            } catch (_: RegistroDiarioModificadoException) {
                _uiState.update {
                    it.copy(guardando = false, requiereRecarga = true,
                        errorMsg = "El registro del día cambió. Al volver a cargar, se descartarán los cambios sin guardar.")
                }
                return@launch
            } catch (e: Exception) {
                _uiState.update { it.copy(guardando = false, errorMsg = "No se pudo guardar el registro. Intenta nuevamente.") }
                return@launch
            }
            notificationHelper.cancelarSiRegistroDeHoy(usuarioId, previo?.fechaHora)
            _uiState.update { it.copy(guardando = false, guardadoExitoso = true, mostrarApoyo = state.nivelImpulso == 4) }
        }
    }
}
