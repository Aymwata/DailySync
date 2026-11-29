package com.kiberkot.dailysync.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kiberkot.dailysync.data.local.AppDatabase
import com.kiberkot.dailysync.data.local.dao.DailySyncDao
import com.kiberkot.dailysync.data.repository.CatalogoDbtRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.kiberkot.dailysync.model.HabilidadDbt

data class DbtUiState(
    val catalogo: List<HabilidadDbt> = emptyList(),
    val moduloSeleccionado: String? = null,
    val cargando: Boolean = true,
    val error: String? = null,
    val actualizando: Boolean = false,
    val errorRemoto: String? = null,
    val actualizado: Boolean = false
) {
    val modulosDisponibles: List<String>
        get() = catalogo
            .map { it.modulo }
            .distinct()

    val habilidadesVisibles: List<HabilidadDbt>
        get() = catalogo.filter { habilidad ->
            moduloSeleccionado == null ||
                    habilidad.modulo == moduloSeleccionado
        }
}

class DbtViewModel @JvmOverloads constructor(
    application: Application,
    dao: DailySyncDao = AppDatabase.getDatabase(application).dailySyncDao(),
    private val repositorio: CatalogoDbtRepository = CatalogoDbtRepository(dao)
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(DbtUiState())
    val uiState = _uiState.asStateFlow()

    private var observacionCatalogo: Job? = null
    private var cargaRemotaIniciada = false

    init {
        cargarCatalogo()
    }

    fun cargarCatalogo() {
        observacionCatalogo?.cancel()

        _uiState.update {
            it.copy(
                cargando = true,
                error = null
            )
        }

        observacionCatalogo = viewModelScope.launch {
            try {
                repositorio.observarCatalogo()
                    .collect { habilidades ->
                        _uiState.update {
                            it.copy(
                                catalogo = habilidades,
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
                        error = "No se pudo cargar el catálogo DBT."
                    )
                }
            }
        }
    }

    fun cargarCatalogoRemotoAlEntrar() {
        if (!cargaRemotaIniciada) actualizarCatalogo()
    }

    fun actualizarCatalogo() {
        if (_uiState.value.actualizando) return
        cargaRemotaIniciada = true
        _uiState.update { it.copy(actualizando = true, errorRemoto = null, actualizado = false) }
        viewModelScope.launch {
            try {
                repositorio.actualizarCatalogo()
                _uiState.update { it.copy(actualizando = false, actualizado = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(actualizando = false, errorRemoto = "No se pudo actualizar el catálogo desde el servidor.")
                }
            }
        }
    }

    fun seleccionarModulo(modulo: String?) {
        _uiState.update {
            it.copy(moduloSeleccionado = modulo)
        }
    }
}
