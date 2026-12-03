package com.cibertec.cochera.datos

import android.content.Context
import com.cibertec.cochera.modelo.RegistroMovimientoModelo
import com.cibertec.cochera.modelo.ResultadoOperacion
import com.cibertec.cochera.modelo.SolicitudVinculacionModelo
import com.cibertec.cochera.modelo.VehiculoModelo
import com.cibertec.cochera.utilidades.RedUtilidad
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

class RepositorioVehiculos(
    private val context: Context,
    private val vehiculoDao: VehiculoDao,
    private val firebaseServicio: FirebaseServicio
) {

    // --- Padrón de Vehículos ---
    suspend fun registrarVehiculoPadron(vehiculo: VehiculoModelo): ResultadoOperacion<Unit> = withContext(Dispatchers.IO) {
        try {
            val idFinal = vehiculo.id.ifBlank { UUID.randomUUID().toString() }
            val normalizado = vehiculo.copy(
                id = idFinal,
                nombrePropietario = vehiculo.nombrePropietario.trim(),
                placa = vehiculo.placa.trim().uppercase(),
                clienteEmail = vehiculo.clienteEmail.trim().lowercase()
            )
            vehiculoDao.insertarOActualizarVehiculo(normalizado)
            if (RedUtilidad.hayConexionInternet(context)) {
                try {
                    firebaseServicio.sincronizarVehiculoPadron(normalizado)
                } catch (_: Exception) {}
            }
            ResultadoOperacion.Exito(Unit)
        } catch (e: Exception) {
            ResultadoOperacion.Error("Error al registrar vehículo: ${e.localizedMessage}", e)
        }
    }

    suspend fun obtenerVehiculoPorId(id: String): VehiculoModelo? = withContext(Dispatchers.IO) {
        vehiculoDao.obtenerVehiculoPorId(id) ?: vehiculoDao.obtenerVehiculoPorPlaca(id)
    }

    suspend fun obtenerVehiculoPorPlaca(placa: String): VehiculoModelo? = withContext(Dispatchers.IO) {
        vehiculoDao.obtenerVehiculoPorPlaca(placa)
    }

    suspend fun listarTodosLosVehiculos(): List<VehiculoModelo> = withContext(Dispatchers.IO) {
        if (RedUtilidad.hayConexionInternet(context)) {
            try {
                val remotos = firebaseServicio.obtenerVehiculosPadron()
                remotos.forEach { vehiculoDao.insertarOActualizarVehiculo(it) }
            } catch (_: Exception) {}
        }
        vehiculoDao.listarTodosLosVehiculos()
    }

    suspend fun desvincularClienteDeVehiculo(vehiculoId: String): ResultadoOperacion<Unit> = withContext(Dispatchers.IO) {
        try {
            val veh = vehiculoDao.obtenerVehiculoPorId(vehiculoId)
                ?: vehiculoDao.obtenerVehiculoPorPlaca(vehiculoId)
            if (veh != null) {
                val desvinculado = veh.copy(clienteEmail = "")
                vehiculoDao.insertarOActualizarVehiculo(desvinculado)
                if (RedUtilidad.hayConexionInternet(context)) {
                    try {
                        firebaseServicio.sincronizarVehiculoPadron(desvinculado)
                    } catch (_: Exception) {}
                }
            }
            ResultadoOperacion.Exito(Unit)
        } catch (e: Exception) {
            ResultadoOperacion.Error("Error al desvincular: ${e.localizedMessage}", e)
        }
    }

    // --- Solicitudes de Vinculación ---
    suspend fun enviarSolicitudVinculacion(sol: SolicitudVinculacionModelo): ResultadoOperacion<Unit> = withContext(Dispatchers.IO) {
        try {
            vehiculoDao.insertarOActualizarSolicitud(sol)
            if (RedUtilidad.hayConexionInternet(context)) {
                try {
                    firebaseServicio.sincronizarSolicitud(sol)
                } catch (_: Exception) {}
            }
            ResultadoOperacion.Exito(Unit)
        } catch (e: Exception) {
            ResultadoOperacion.Error("Error al enviar solicitud: ${e.localizedMessage}", e)
        }
    }

    suspend fun obtenerSolicitudes(): List<SolicitudVinculacionModelo> = withContext(Dispatchers.IO) {
        if (RedUtilidad.hayConexionInternet(context)) {
            try {
                val remotas = firebaseServicio.obtenerSolicitudesFirestore()
                remotas.forEach { vehiculoDao.insertarOActualizarSolicitud(it) }
            } catch (_: Exception) {}
        }
        vehiculoDao.listarSolicitudes()
    }

    suspend fun eliminarSolicitud(id: String) = withContext(Dispatchers.IO) {
        vehiculoDao.eliminarSolicitud(id)
        if (RedUtilidad.hayConexionInternet(context)) {
            try {
                firebaseServicio.eliminarSolicitudFirestore(id)
            } catch (_: Exception) {}
        }
    }

    // --- Movimientos ---
    suspend fun obtenerMovimientos(): ResultadoOperacion<List<RegistroMovimientoModelo>> = withContext(Dispatchers.IO) {
        try {
            if (RedUtilidad.hayConexionInternet(context)) {
                try {
                    val remotos = firebaseServicio.obtenerMovimientosFirestore()
                    remotos.forEach { vehiculoDao.insertarOActualizarMovimiento(it) }
                    return@withContext ResultadoOperacion.Exito(remotos)
                } catch (_: Exception) {}
            }
            val locales = vehiculoDao.listarMovimientos()
            ResultadoOperacion.Exito(locales)
        } catch (e: Exception) {
            val locales = vehiculoDao.listarMovimientos()
            if (locales.isNotEmpty()) {
                ResultadoOperacion.Exito(locales)
            } else {
                ResultadoOperacion.Error("Error al cargar movimientos: ${e.localizedMessage}", e)
            }
        }
    }

    suspend fun guardarMovimiento(mov: RegistroMovimientoModelo): ResultadoOperacion<Unit> = withContext(Dispatchers.IO) {
        try {
            val idFinal = if (mov.id.isBlank()) UUID.randomUUID().toString() else mov.id
            val movNormalizado = mov.copy(
                id = idFinal,
                placa = mov.placa.trim().uppercase()
            )

            vehiculoDao.insertarOActualizarMovimiento(movNormalizado)

            if (RedUtilidad.hayConexionInternet(context)) {
                try {
                    firebaseServicio.sincronizarMovimientoFirestore(movNormalizado)
                } catch (_: Exception) {}
            }
            ResultadoOperacion.Exito(Unit)
        } catch (e: Exception) {
            ResultadoOperacion.Error("No se pudo guardar el movimiento: ${e.localizedMessage}", e)
        }
    }

    suspend fun eliminarMovimiento(id: String): ResultadoOperacion<Unit> = withContext(Dispatchers.IO) {
        try {
            vehiculoDao.eliminarMovimiento(id)
            if (RedUtilidad.hayConexionInternet(context)) {
                try {
                    firebaseServicio.eliminarMovimientoFirestore(id)
                } catch (_: Exception) {}
            }
            ResultadoOperacion.Exito(Unit)
        } catch (e: Exception) {
            ResultadoOperacion.Error("Error al eliminar: ${e.localizedMessage}", e)
        }
    }
}
