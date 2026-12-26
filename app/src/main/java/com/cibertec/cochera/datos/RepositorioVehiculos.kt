package com.cibertec.cochera.datos

import android.content.Context
import com.cibertec.cochera.modelo.RegistroMovimientoModelo
import com.cibertec.cochera.modelo.ResultadoOperacion
import com.cibertec.cochera.modelo.SolicitudVinculacionModelo
import com.cibertec.cochera.modelo.VehiculoModelo
import com.cibertec.cochera.utilidades.RedUtilidad
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.UUID

class RepositorioVehiculos(
    private val context: Context,
    private val vehiculoDao: VehiculoDao,
    private val firebaseServicio: FirebaseServicio
) {
    private val syncMutex = Mutex()

    /**
     * Sube todas las eliminaciones, vehículos, movimientos y solicitudes creados o modificados offline.
     * Protegido con Mutex para evitar envíos duplicados entre sync automático y manual.
     */
    suspend fun sincronizarPendientes(): ResultadoOperacion<Int> = withContext(Dispatchers.IO) {
        if (!RedUtilidad.hayConexionInternet(context)) {
            return@withContext ResultadoOperacion.Error("Sin conexión a internet")
        }

        syncMutex.withLock {
            var totalSincronizados = 0
            try {
                // 1. Procesar eliminaciones encoladas antes de descargar datos remotos
                val movsEliminados = vehiculoDao.listarEliminacionesPendientes(VehiculoDao.COLECCION_MOVIMIENTOS)
                for (id in movsEliminados) {
                    firebaseServicio.eliminarMovimientoFirestore(id)
                    vehiculoDao.confirmarEliminacionSincronizada(id, VehiculoDao.COLECCION_MOVIMIENTOS)
                    totalSincronizados++
                }

                val solsEliminadas = vehiculoDao.listarEliminacionesPendientes(VehiculoDao.COLECCION_SOLICITUDES)
                for (id in solsEliminadas) {
                    firebaseServicio.eliminarSolicitudFirestore(id)
                    vehiculoDao.confirmarEliminacionSincronizada(id, VehiculoDao.COLECCION_SOLICITUDES)
                    totalSincronizados++
                }

                // 2. Subir vehículos pendientes
                val vehiculosPendientes = vehiculoDao.listarVehiculosPendientesSync()
                for (veh in vehiculosPendientes) {
                    firebaseServicio.sincronizarVehiculoPadron(veh)
                    vehiculoDao.marcarVehiculoSincronizado(veh.id)
                    totalSincronizados++
                }

                // 3. Subir movimientos pendientes (Noche, Día, Vuelta, ediciones, cobros)
                val movimientosPendientes = vehiculoDao.listarMovimientosPendientesSync()
                for (mov in movimientosPendientes) {
                    firebaseServicio.sincronizarMovimientoFirestore(mov)
                    vehiculoDao.marcarMovimientoSincronizado(mov.id)
                    totalSincronizados++
                }

                // 4. Subir solicitudes pendientes
                val solicitudesPendientes = vehiculoDao.listarSolicitudesPendientesSync()
                for (sol in solicitudesPendientes) {
                    firebaseServicio.sincronizarSolicitud(sol)
                    vehiculoDao.marcarSolicitudSincronizada(sol.id)
                    totalSincronizados++
                }

                ResultadoOperacion.Exito(totalSincronizados)
            } catch (e: Exception) {
                ResultadoOperacion.Error("Error durante la sincronización: ${e.localizedMessage}", e)
            }
        }
    }

    fun contarPendientesSync(): Int = vehiculoDao.contarPendientesSync()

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
            // Guarda siempre primero en SQLite marcado como pendiente (0)
            vehiculoDao.insertarOActualizarVehiculo(normalizado, sincronizado = false)

            if (RedUtilidad.hayConexionInternet(context)) {
                try {
                    firebaseServicio.sincronizarVehiculoPadron(normalizado)
                    vehiculoDao.marcarVehiculoSincronizado(idFinal)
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
            sincronizarPendientes()
            try {
                val remotos = firebaseServicio.obtenerVehiculosPadron()
                vehiculoDao.insertarVehiculosDesdeNube(remotos)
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
                vehiculoDao.insertarOActualizarVehiculo(desvinculado, sincronizado = false)
                if (RedUtilidad.hayConexionInternet(context)) {
                    try {
                        firebaseServicio.sincronizarVehiculoPadron(desvinculado)
                        vehiculoDao.marcarVehiculoSincronizado(desvinculado.id)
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
            vehiculoDao.insertarOActualizarSolicitud(sol, sincronizado = false)
            if (RedUtilidad.hayConexionInternet(context)) {
                try {
                    firebaseServicio.sincronizarSolicitud(sol)
                    vehiculoDao.marcarSolicitudSincronizada(sol.id)
                } catch (_: Exception) {}
            }
            ResultadoOperacion.Exito(Unit)
        } catch (e: Exception) {
            ResultadoOperacion.Error("Error al enviar solicitud: ${e.localizedMessage}", e)
        }
    }

    suspend fun obtenerSolicitudes(): List<SolicitudVinculacionModelo> = withContext(Dispatchers.IO) {
        if (RedUtilidad.hayConexionInternet(context)) {
            sincronizarPendientes()
            try {
                val remotas = firebaseServicio.obtenerSolicitudesFirestore()
                vehiculoDao.insertarSolicitudesDesdeNube(remotas)
            } catch (_: Exception) {}
        }
        vehiculoDao.listarSolicitudes()
    }

    suspend fun eliminarSolicitud(id: String) = withContext(Dispatchers.IO) {
        vehiculoDao.eliminarSolicitud(id)
        vehiculoDao.encolarEliminacion(id, VehiculoDao.COLECCION_SOLICITUDES)
        if (RedUtilidad.hayConexionInternet(context)) {
            try {
                firebaseServicio.eliminarSolicitudFirestore(id)
                vehiculoDao.confirmarEliminacionSincronizada(id, VehiculoDao.COLECCION_SOLICITUDES)
            } catch (_: Exception) {}
        }
    }

    // --- Movimientos ---
    suspend fun obtenerMovimientos(): ResultadoOperacion<List<RegistroMovimientoModelo>> = withContext(Dispatchers.IO) {
        try {
            if (RedUtilidad.hayConexionInternet(context)) {
                sincronizarPendientes()
                try {
                    val remotos = firebaseServicio.obtenerMovimientosFirestore()
                    vehiculoDao.insertarMovimientosDesdeNube(remotos)
                } catch (_: Exception) {}
            }
            // Devuelve siempre la fuente SQLite consolidada (nube + pendientes locales)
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

            // Persistencia inmediata en SQLite (pendiente = 0) para sobrevivir cierre de app offline
            vehiculoDao.insertarOActualizarMovimiento(movNormalizado, sincronizado = false)

            if (RedUtilidad.hayConexionInternet(context)) {
                try {
                    firebaseServicio.sincronizarMovimientoFirestore(movNormalizado)
                    vehiculoDao.marcarMovimientoSincronizado(idFinal)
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
            vehiculoDao.encolarEliminacion(id, VehiculoDao.COLECCION_MOVIMIENTOS)
            if (RedUtilidad.hayConexionInternet(context)) {
                try {
                    firebaseServicio.eliminarMovimientoFirestore(id)
                    vehiculoDao.confirmarEliminacionSincronizada(id, VehiculoDao.COLECCION_MOVIMIENTOS)
                } catch (_: Exception) {}
            }
            ResultadoOperacion.Exito(Unit)
        } catch (e: Exception) {
            ResultadoOperacion.Error("Error al eliminar: ${e.localizedMessage}", e)
        }
    }
}
