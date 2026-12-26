package com.cibertec.cochera.vistamodelo

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cibertec.cochera.datos.BaseDatosLocalHelper
import com.cibertec.cochera.datos.FirebaseServicio
import com.cibertec.cochera.datos.RepositorioTarifas
import com.cibertec.cochera.datos.TarifaDao
import com.cibertec.cochera.modelo.ResultadoOperacion
import com.cibertec.cochera.modelo.TarifaModelo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class TarifasEstadoUI(
    val tarifas: List<TarifaModelo> = emptyList(),
    val operacion: ResultadoOperacion<Unit> = ResultadoOperacion.Exito(Unit),
    val estaCargando: Boolean = false
)

class TarifasViewModel(application: Application) : AndroidViewModel(application) {

    private val dbHelper = BaseDatosLocalHelper(application)
    private val tarifaDao = TarifaDao(dbHelper)
    private val firebaseServicio = FirebaseServicio()
    private val repositorioTarifas = RepositorioTarifas(application, tarifaDao, firebaseServicio)

    private val _estadoUI = MutableStateFlow(TarifasEstadoUI())
    val estadoUI: StateFlow<TarifasEstadoUI> = _estadoUI.asStateFlow()

    init {
        cargarTarifas()
    }

    fun cargarTarifas() {
        viewModelScope.launch {
            _estadoUI.value = _estadoUI.value.copy(estaCargando = true)
            when (val res = repositorioTarifas.obtenerTarifas()) {
                is ResultadoOperacion.Exito -> {
                    _estadoUI.value = _estadoUI.value.copy(tarifas = res.datos, estaCargando = false)
                }
                is ResultadoOperacion.Error -> {
                    _estadoUI.value = _estadoUI.value.copy(estaCargando = false)
                }
                is ResultadoOperacion.Cargando -> {}
            }
        }
    }

    /** Guarda todas las tarifas estándar de forma atómica y recarga la lista sin carreras de corrutinas. */
    fun guardarTodasLasTarifas(
        tarifas: List<TarifaModelo>,
        alTerminar: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            _estadoUI.value = _estadoUI.value.copy(estaCargando = true)
            val res = repositorioTarifas.guardarTarifas(tarifas)
            val recarga = repositorioTarifas.obtenerTarifas()
            val listaActualizada = if (recarga is ResultadoOperacion.Exito) recarga.datos else tarifas
            _estadoUI.value = _estadoUI.value.copy(
                tarifas = listaActualizada,
                operacion = res,
                estaCargando = false
            )
            if (res is ResultadoOperacion.Exito) {
                alTerminar(true, "Tarifas estándar actualizadas. Se aplicarán a los nuevos registros.")
            } else {
                val msg = (res as? ResultadoOperacion.Error)?.mensaje ?: "No se pudieron guardar las tarifas"
                alTerminar(false, msg)
            }
        }
    }

    /** Sube tarifas estándar guardadas offline sin bloquear la UI si vuelve la conexión. */
    fun sincronizarPendientesEnSegundoPlano() {
        viewModelScope.launch {
            val res = repositorioTarifas.obtenerTarifas()
            if (res is ResultadoOperacion.Exito) {
                _estadoUI.value = _estadoUI.value.copy(tarifas = res.datos)
            }
        }
    }

    fun actualizarTarifa(tipoVehiculo: String, precioNoche: Double, precioDia: Double, precioVuelta: Double) {
        viewModelScope.launch {
            _estadoUI.value = _estadoUI.value.copy(estaCargando = true)
            val tarifa = TarifaModelo(tipoVehiculo, precioNoche, precioDia, precioVuelta)
            val res = repositorioTarifas.guardarTarifa(tarifa)
            val recarga = repositorioTarifas.obtenerTarifas()
            val listaActualizada = if (recarga is ResultadoOperacion.Exito) recarga.datos else _estadoUI.value.tarifas
            _estadoUI.value = _estadoUI.value.copy(
                tarifas = listaActualizada,
                operacion = res,
                estaCargando = false
            )
        }
    }
}
