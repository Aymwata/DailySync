package com.kiberkot.dailysync.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kiberkot.dailysync.data.local.AppDatabase
import com.kiberkot.dailysync.data.local.dao.DailySyncDao
import com.kiberkot.dailysync.data.local.entities.CatalogoNeuroEntity
import com.kiberkot.dailysync.data.local.entities.RegistroNeuroEntity
import com.kiberkot.dailysync.data.repository.RegistroDiarioModificadoException
import com.kiberkot.dailysync.data.repository.RegistrosDiariosRepository
import com.kiberkot.dailysync.model.NEURO_SIN_ESTRATEGIA
import com.kiberkot.dailysync.model.NEURO_UTILIDAD_NO_APLICA
import com.kiberkot.dailysync.model.TipoRegistroNeuro
import com.kiberkot.dailysync.model.utilidadNeuroValida
import com.kiberkot.dailysync.utils.NotificationHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

private const val AVISO_REGISTRO_MODIFICADO = "El registro cambió. Recargar descarta los cambios sin guardar."

data class NeuroUiState(
    val versionEscala: Int = 2,
    val editado: Boolean = false,
    val catalogoEstrategias: List<CatalogoNeuroEntity> = emptyList(),
    val idRegistroExistente: String? = null,
    val editando: Boolean = false,
    val idEstrategiaSeleccionada: Int? = null,
    val tipoRegistro: TipoRegistroNeuro? = null,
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
    val registroModificado: Boolean = false,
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
    private val registros = RegistrosDiariosRepository(dao)
    private val _uiState = MutableStateFlow(NeuroUiState())
    val uiState: StateFlow<NeuroUiState> = _uiState.asStateFlow()
    private var cargaJob: Job? = null
    private var claveCarga: Triple<String, String?, Boolean>? = null
    private var registroOriginal: RegistroNeuroEntity? = null
    private var borradorModificado = false

    fun cargar(usuarioId: String, registroId: String? = null, soloLectura: Boolean = false) {
        val clave = Triple(usuarioId, registroId, soloLectura)
        val actual = _uiState.value
        if (actual.guardando || (claveCarga == clave && cargaJob?.isActive == true &&
                !actual.cargaFallida && !actual.noDisponible && !actual.registroModificado)) return
        cargaJob?.cancel()
        claveCarga = clave
        registroOriginal = null
        borradorModificado = false
        _uiState.value = NeuroUiState(editando = registroId != null)
        cargaJob = viewModelScope.launch {
            try {
                val registroFlow = flow {
                    check(dao.obtenerUsuario(usuarioId) != null)
                    emitAll(registroId?.let { dao.observarRegistroNeuro(it, usuarioId) }
                        ?: registros.observarNeuroDelDia(usuarioId))
                }
                val estrategias = dao.obtenerCatalogoNeuro().distinctUntilChanged()
                    .map { lista -> lista.sortedBy { it.idEstrategia != NEURO_SIN_ESTRATEGIA } }
                combine(estrategias, registroFlow) { catalogo, registro -> catalogo to registro }
                    .flowOn(Dispatchers.Default)
                    .distinctUntilChanged()
                    .collect { (catalogo, registro) ->
                        _uiState.update { actual ->
                            val cambioExterno = registro?.idRegistro != registroOriginal?.idRegistro ||
                                registro?.modificadoEn != registroOriginal?.modificadoEn
                            if (!soloLectura && borradorModificado && cambioExterno) {
                                if (actual.guardando || actual.guardadoExitoso) return@update actual
                                return@update actual.copy(registroModificado = true, errorMsg = AVISO_REGISTRO_MODIFICADO)
                            }
                            if (registro == null && (registroId != null || registroOriginal != null)) {
                                return@update actual.copy(catalogoEstrategias = catalogo, isLoading = false,
                                    noDisponible = true, errorMsg = "El registro ya no está disponible.")
                            }
                            val base = if (registro != null && (!borradorModificado || soloLectura)) {
                                registroOriginal = registro
                                actual.copy(
                                    idRegistroExistente = registro.idRegistro,
                                    editando = true,
                                    tipoRegistro = TipoRegistroNeuro.desdeClave(registro.tipoRegistro),
                                    tipoActividad = registro.tipoActividad,
                                    versionEscala = registro.versionEscala,
                                    editado = registro.editado,
                                    nivelSobrecarga = if (!soloLectura && registro.versionEscala == 1) -1 else registro.nivelSobrecarga,
                                    idEstrategiaSeleccionada = registro.idEstrategia,
                                    contexto = registro.contexto,
                                    resultadoPercibido = registro.resultadoPercibido.takeIf(::utilidadNeuroValida) ?: -1,
                                    fechaHora = registro.fechaHora
                                )
                            } else actual
                            base.copy(catalogoEstrategias = catalogo, isLoading = false,
                                cargaFallida = false, noDisponible = false)
                        }
                    }
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, cargaFallida = true,
                    errorMsg = "No se pudieron cargar los datos. Intenta nuevamente.") }
            }
        }
    }

    private fun cambiar(transformar: (NeuroUiState) -> NeuroUiState) {
        val actual = _uiState.value
        if (actual.isLoading || actual.guardando || actual.guardadoExitoso || actual.cargaFallida || actual.noDisponible) return
        borradorModificado = true
        _uiState.value = transformar(actual).copy(errorMsg = actual.errorMsg.takeIf { actual.registroModificado })
    }

    fun seleccionarTipoRegistro(tipo: TipoRegistroNeuro) = cambiar { it.copy(tipoRegistro = tipo) }

    fun cambiarTipoActividad(valor: String) = cambiar { it.copy(tipoActividad = valor) }

    fun cambiarNivelSobrecarga(valor: Int) = cambiar { it.copy(nivelSobrecarga = valor) }

    fun seleccionarEstrategia(id: Int) = cambiar {
        it.copy(idEstrategiaSeleccionada = id,
            resultadoPercibido = if (id == it.idEstrategiaSeleccionada) it.resultadoPercibido else -1)
    }

    fun cambiarContexto(valor: String) = cambiar { it.copy(contexto = valor) }

    fun cambiarResultadoPercibido(valor: Int) = cambiar { it.copy(resultadoPercibido = valor) }

    fun guardarRegistro(usuarioId: String) {
        val state = _uiState.value
        val clave = claveCarga ?: return
        if (usuarioId != clave.first || clave.third || state.isLoading || state.guardando ||
            state.guardadoExitoso || state.noDisponible || state.cargaFallida || state.registroModificado) return
        val error = if (state.tipoRegistro == null) "Elige qué quieres registrar."
            else if (state.tipoActividad.isBlank()) "Describe brevemente la actividad o situación."
            else if (state.nivelSobrecarga !in 0..4) "Indica cuánta sobrecarga sentiste, de 0 a 4."
            else if (state.catalogoEstrategias.none { it.idEstrategia == state.idEstrategiaSeleccionada }) "Indica qué estrategia usaste o selecciona «No usé una estrategia»."
            else if (state.usoEstrategia && !utilidadNeuroValida(state.resultadoPercibido)) "Indica cómo te resultó la estrategia o selecciona «Aún no lo sé»."
            else null
        if (error != null) {
            _uiState.update { it.copy(errorMsg = error) }
            return
        }
        val original = registroOriginal
        _uiState.update { it.copy(guardando = true, errorMsg = null) }
        viewModelScope.launch {
            try {
                val registro = RegistroNeuroEntity(
                    idRegistro = original?.idRegistro ?: UUID.randomUUID().toString(),
                    idUsuario = usuarioId,
                    idEstrategia = requireNotNull(state.idEstrategiaSeleccionada),
                    fechaHora = original?.fechaHora ?: SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.ROOT).format(Date()),
                    tipoActividad = state.tipoActividad.trim(),
                    nivelSobrecarga = state.nivelSobrecarga,
                    contexto = state.contexto.trim(),
                    resultadoPercibido = if (state.usoEstrategia) state.resultadoPercibido else NEURO_UTILIDAD_NO_APLICA,
                    tipoRegistro = requireNotNull(state.tipoRegistro).clave,
                    diaRegistro = original?.diaRegistro,
                    modificadoEn = original?.modificadoEn ?: 0L
                )
                registros.guardarNeuro(registro, editar = original != null)
            } catch (e: CancellationException) {
                throw e
            } catch (_: RegistroDiarioModificadoException) {
                _uiState.update { it.copy(guardando = false, registroModificado = true, errorMsg = AVISO_REGISTRO_MODIFICADO) }
                return@launch
            } catch (e: Exception) {
                _uiState.update { it.copy(guardando = false, errorMsg = "No se pudo guardar el registro. Intenta nuevamente.") }
                return@launch
            }
            notificationHelper.cancelarSiRegistroDeHoy(usuarioId, original?.fechaHora)
            _uiState.update { it.copy(guardando = false, guardadoExitoso = true) }
        }
    }
}
