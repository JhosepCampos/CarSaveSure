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

    fun actualizarTarifa(tipoVehiculo: String, precioNoche: Double, precioDia: Double, precioVuelta: Double) {
        viewModelScope.launch {
            _estadoUI.value = _estadoUI.value.copy(estaCargando = true)
            val tarifa = TarifaModelo(tipoVehiculo, precioNoche, precioDia, precioVuelta)
            val res = repositorioTarifas.guardarTarifa(tarifa)
            _estadoUI.value = _estadoUI.value.copy(operacion = res, estaCargando = false)
            cargarTarifas()
        }
    }
}
