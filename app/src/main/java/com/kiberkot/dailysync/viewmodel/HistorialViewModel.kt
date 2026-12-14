package com.kiberkot.dailysync.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kiberkot.dailysync.data.local.AppDatabase
import com.kiberkot.dailysync.data.repository.HistorialRepository
import com.kiberkot.dailysync.data.repository.RegistrosDiariosRepository
import com.kiberkot.dailysync.model.AmbitoRegistro
import com.kiberkot.dailysync.model.RegistroHistorial
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HistorialUiState(
    val registros: List<RegistroHistorial> = emptyList(),
    val filtroSeleccionado: AmbitoRegistro? = null,
    val fechaSeleccionada: String? = null,
    val cargando: Boolean = true,
    val error: String? = null,
    val mensaje: String? = null,
    val registroAEliminar: RegistroHistorial? = null,
    val eliminando: Boolean = false,
    val sincronizando: Boolean = false,
    val estadoSincronizacion: String? = null
) {
    val registrosVisibles: List<RegistroHistorial>
        get() = registros.filter { registro ->
            (filtroSeleccionado == null || registro.ambito == filtroSeleccionado) &&
                (fechaSeleccionada == null || registro.fechaHora.take(10) == fechaSeleccionada)
        }
}

class HistorialViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val repository = HistorialRepository(
        AppDatabase.getDatabase(application).dailySyncDao()
    )

    private val diarios = RegistrosDiariosRepository(AppDatabase.getDatabase(application))

    private val _uiState = MutableStateFlow(HistorialUiState())
    val uiState = _uiState.asStateFlow()

    private var observacion: Job? = null
    private var usuarioActual: String = ""

    fun cargar(usuarioId: String) {
        if (_uiState.value.eliminando) return

        observacion?.cancel()
        val mismoUsuario = usuarioActual == usuarioId
        usuarioActual = usuarioId
        _uiState.value = if (mismoUsuario) _uiState.value.copy(cargando = true, error = null) else HistorialUiState()

        observacion = viewModelScope.launch {
            try {
                repository.observarHistorial(usuarioId)
                    .collect { registros ->
                        _uiState.update {
                            it.copy(
                                registros = registros,
                                cargando = false
                            )
                        }
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        cargando = false,
                        error = "No se pudo cargar el historial."
                    )
                }
            }
        }
    }

    fun sincronizar() {
        val usuario = usuarioActual
        if (usuario.isBlank() || _uiState.value.sincronizando || !RegistrosDiariosRepository.disponible) return
        _uiState.update { it.copy(sincronizando = true, estadoSincronizacion = null) }
        viewModelScope.launch {
            val mensaje = try {
                diarios.sincronizar(usuario)
                "Neurodesarrollo y Adicciones se sincronizaron."
            } catch (e: CancellationException) {
                throw e
            } catch (e: retrofit2.HttpException) {
                if (e.code() == 401) "Esta cuenta requiere autorización en el servidor de prueba."
                else "No se pudo sincronizar. Tus registros siguen en el dispositivo."
            } catch (_: Exception) {
                "No se pudo sincronizar. Tus registros siguen en el dispositivo."
            }
            if (usuarioActual == usuario) _uiState.update {
                it.copy(sincronizando = false, estadoSincronizacion = mensaje)
            }
        }
    }

    fun seleccionarFiltro(ambito: AmbitoRegistro?) {
        _uiState.update {
            it.copy(filtroSeleccionado = ambito)
        }
    }

    fun seleccionarFecha(fecha: String?) {
        _uiState.update { it.copy(fechaSeleccionada = fecha) }
    }

    fun solicitarEliminacion(registro: RegistroHistorial) {
        if (_uiState.value.eliminando) return

        _uiState.update {
            it.copy(
                registroAEliminar = registro,
                error = null,
                mensaje = null
            )
        }
    }

    fun cancelarEliminacion() {
        if (_uiState.value.eliminando) return

        _uiState.update {
            it.copy(registroAEliminar = null)
        }
    }

    fun confirmarEliminacion() {
        val state = _uiState.value
        val registro = state.registroAEliminar ?: return
        if (state.eliminando) return

        val usuarioId = usuarioActual

        _uiState.update {
            it.copy(eliminando = true, error = null)
        }

        viewModelScope.launch {
            try {
                repository.eliminar(registro, usuarioId)

                _uiState.update {
                    it.copy(
                        eliminando = false,
                        registroAEliminar = null,
                        mensaje = "Registro eliminado."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        eliminando = false,
                        registroAEliminar = null,
                        error = "No se pudo eliminar el registro."
                    )
                }
            }
        }
    }
}