package com.kiberkot.dailysync.viewmodel

import com.kiberkot.dailysync.utils.NotificationHelper

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kiberkot.dailysync.data.local.AppDatabase
import com.kiberkot.dailysync.data.local.entities.CatalogoNeuroEntity
import com.kiberkot.dailysync.data.local.entities.RegistroNeuroEntity
import com.kiberkot.dailysync.data.local.dao.DailySyncDao
import com.kiberkot.dailysync.model.NEURO_SIN_ESTRATEGIA
import com.kiberkot.dailysync.model.NEURO_UTILIDAD_NO_APLICA
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

data class NeuroUiState(
    val versionEscala: Int = 2,
    val editado: Boolean = false,
    val catalogoEstrategias: List<CatalogoNeuroEntity> = emptyList(),
    val idRegistroExistente: String? = null,
    val editando: Boolean = false,
    val idEstrategiaSeleccionada: Int? = null,
    val tipoActividad: String = "",
    val nivelSobrecarga: Int = -1,
    val contexto: String = "",
    val resultadoPercibido: Int = -1,
    val fechaHora: String = "",
    val errorMsg: String? = null,
    val isLoading: Boolean = true,
    val guardando: Boolean = false,
    val cargaFallida: Boolean = false,
    val noDisponible: Boolean = false,
    val guardadoExitoso: Boolean = false
) {
    val usoEstrategia: Boolean
        get() = idEstrategiaSeleccionada != null && idEstrategiaSeleccionada != NEURO_SIN_ESTRATEGIA
}

class NeuroViewModel @JvmOverloads constructor(
    application: Application,
    private val dao: DailySyncDao = AppDatabase.getDatabase(application).dailySyncDao()
) : AndroidViewModel(application) {
    private val notificationHelper = NotificationHelper(application)
    private val _uiState = MutableStateFlow(NeuroUiState())
    val uiState: StateFlow<NeuroUiState> = _uiState.asStateFlow()
    private var cargaJob: Job? = null
    private var claveCarga: Triple<String, String?, Boolean>? = null

    fun cargar(usuarioId: String, registroId: String? = null, soloLectura: Boolean = false) {
        val clave = Triple(usuarioId, registroId, soloLectura)
        if (_uiState.value.guardando || (claveCarga == clave && cargaJob?.isActive == true && !_uiState.value.cargaFallida && !_uiState.value.noDisponible)) return
        cargaJob?.cancel()
        claveCarga = clave
        _uiState.value = NeuroUiState(editando = registroId != null)
        cargaJob = viewModelScope.launch {
            try {
                check(dao.obtenerUsuario(usuarioId) != null)
                var inicializado = false
                val registroFlow = registroId?.let { dao.observarRegistroNeuro(it, usuarioId) } ?: flowOf(null)
                combine(dao.obtenerCatalogoNeuro(), registroFlow) { catalogo, registro -> catalogo to registro }
                    .collect { (catalogo, registro) ->
                        _uiState.update { actual ->
                            val base = if ((!inicializado || soloLectura) && registro != null) actual.copy(
                                idRegistroExistente = registro.idRegistro, tipoActividad = registro.tipoActividad,
                                versionEscala = registro.versionEscala, editado = registro.editado,
                                nivelSobrecarga = if (!soloLectura && registro.versionEscala == 1) -1 else registro.nivelSobrecarga,
                                idEstrategiaSeleccionada = registro.idEstrategia, contexto = registro.contexto,
                                resultadoPercibido = registro.resultadoPercibido.takeIf { it in 1..5 } ?: -1,
                                fechaHora = registro.fechaHora
                            ) else actual
                            if (registroId != null && registro == null) {
                                NeuroUiState(catalogoEstrategias = catalogo, editando = true, isLoading = false,
                                    noDisponible = true, errorMsg = "No se encontró el registro solicitado.")
                            } else base.copy(catalogoEstrategias = catalogo, isLoading = false, cargaFallida = false)
                        }
                        inicializado = true
                    }
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, cargaFallida = true,
                    errorMsg = "No se pudieron cargar los datos. Intenta nuevamente.") }
            }
        }
    }

    fun cambiarTipoActividad(valor: String) {
        _uiState.update { if (it.isLoading || it.guardando || it.guardadoExitoso || it.cargaFallida || it.noDisponible) it else it.copy(tipoActividad = valor, errorMsg = null) }
    }

    fun cambiarNivelSobrecarga(valor: Int) {
        _uiState.update { if (it.isLoading || it.guardando || it.guardadoExitoso || it.cargaFallida || it.noDisponible) it else it.copy(nivelSobrecarga = valor, errorMsg = null) }
    }

    fun seleccionarEstrategia(id: Int) {
        _uiState.update {
            if (it.isLoading || it.guardando || it.guardadoExitoso || it.cargaFallida || it.noDisponible) it
            else it.copy(idEstrategiaSeleccionada = id,
                resultadoPercibido = if (id == it.idEstrategiaSeleccionada) it.resultadoPercibido else -1,
                errorMsg = null)
        }
    }

    fun cambiarContexto(valor: String) {
        _uiState.update { if (it.isLoading || it.guardando || it.guardadoExitoso || it.cargaFallida || it.noDisponible) it else it.copy(contexto = valor) }
    }

    fun cambiarResultadoPercibido(valor: Int) {
        _uiState.update { if (it.isLoading || it.guardando || it.guardadoExitoso || it.cargaFallida || it.noDisponible) it else it.copy(resultadoPercibido = valor, errorMsg = null) }
    }

    fun guardarRegistro(usuarioId: String) {
        val state = _uiState.value
        val clave = claveCarga ?: return
        if (usuarioId != clave.first || state.isLoading || state.guardando || state.guardadoExitoso || state.noDisponible || state.cargaFallida) return
        val error = if (state.tipoActividad.trim().isEmpty()) "Especifica el tipo de actividad o rutina."
            else if (state.nivelSobrecarga !in 0..4) "Indica cuánta sobrecarga sentiste, de 0 a 4."
            else if (state.catalogoEstrategias.none { it.idEstrategia == state.idEstrategiaSeleccionada }) "Indica qué estrategia usaste o selecciona «No usé una estrategia»."
            else if (state.usoEstrategia && state.resultadoPercibido !in 1..5) "Indica qué tan útil fue la estrategia, de 1 a 5."
            else null
        if (error != null) {
            _uiState.update { it.copy(errorMsg = error) }
            return
        }
        _uiState.update { it.copy(guardando = true, errorMsg = null) }
        viewModelScope.launch {
            try {
                check(dao.obtenerUsuario(usuarioId) != null)
                val id = clave.second
                val resultado = if (state.usoEstrategia) state.resultadoPercibido else NEURO_UTILIDAD_NO_APLICA
                if (id != null) {
                    check(dao.actualizarNeuroDelUsuario(id, usuarioId, requireNotNull(state.idEstrategiaSeleccionada), state.tipoActividad.trim(), state.nivelSobrecarga, state.contexto.trim(), resultado) == 1)
                } else {
                    val fecha = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.ROOT).format(Date())
                    dao.insertarRegistroNeuro(RegistroNeuroEntity(idRegistro = UUID.randomUUID().toString(), idUsuario = usuarioId,
                        idEstrategia = requireNotNull(state.idEstrategiaSeleccionada), fechaHora = fecha,
                        tipoActividad = state.tipoActividad.trim(), nivelSobrecarga = state.nivelSobrecarga,
                        contexto = state.contexto.trim(), resultadoPercibido = resultado))
                }
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(guardando = false, errorMsg = "No se pudo guardar el registro. Intenta nuevamente.") }
                return@launch
            }
            notificationHelper.cancelarSiRegistroDeHoy(usuarioId, state.fechaHora.takeIf { state.editando })
            _uiState.update { it.copy(guardando = false, guardadoExitoso = true) }
        }
    }
}
