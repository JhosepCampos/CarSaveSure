package com.cibertec.cochera.datos

import android.content.Context
import com.cibertec.cochera.modelo.ResultadoOperacion
import com.cibertec.cochera.modelo.TarifaModelo
import com.cibertec.cochera.utilidades.RedUtilidad
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class RepositorioTarifas(
    private val context: Context,
    private val tarifaDao: TarifaDao,
    private val firebaseServicio: FirebaseServicio
) {
    private val syncMutex = Mutex()

    suspend fun sincronizarPendientes(): ResultadoOperacion<Unit> = withContext(Dispatchers.IO) {
        if (!RedUtilidad.hayConexionInternet(context)) {
            return@withContext ResultadoOperacion.Error("Sin internet")
        }
        syncMutex.withLock {
            try {
                val pendientes = tarifaDao.listarPendientesSync()
                if (pendientes.isNotEmpty()) {
                    firebaseServicio.sincronizarTarifasFirestore(pendientes)
                    tarifaDao.marcarSincronizadas(pendientes.map { it.tipoVehiculo })
                }
                ResultadoOperacion.Exito(Unit)
            } catch (e: Exception) {
                ResultadoOperacion.Error("Error al sincronizar tarifas: ${e.localizedMessage}", e)
            }
        }
    }

    suspend fun obtenerTarifas(): ResultadoOperacion<List<TarifaModelo>> = withContext(Dispatchers.IO) {
        try {
            if (RedUtilidad.hayConexionInternet(context)) {
                sincronizarPendientes()
                try {
                    val remotas = firebaseServicio.obtenerTarifasFirestore()
                    if (remotas.isNotEmpty()) {
                        tarifaDao.guardarDesdeNube(remotas)
                    }
                } catch (_: Exception) {}
            }
            val locales = tarifaDao.obtenerTarifas()
            ResultadoOperacion.Exito(locales)
        } catch (e: Exception) {
            val locales = tarifaDao.obtenerTarifas()
            if (locales.isNotEmpty()) {
                ResultadoOperacion.Exito(locales)
            } else {
                ResultadoOperacion.Error("Error al obtener tarifas: ${e.localizedMessage}", e)
            }
        }
    }

    suspend fun guardarTarifas(tarifas: List<TarifaModelo>): ResultadoOperacion<Unit> = withContext(Dispatchers.IO) {
        try {
            tarifas.forEach { tarifaDao.guardarOActualizar(it, sincronizado = false) }
            if (RedUtilidad.hayConexionInternet(context)) {
                try {
                    firebaseServicio.sincronizarTarifasFirestore(tarifas)
                    tarifaDao.marcarSincronizadas(tarifas.map { it.tipoVehiculo })
                } catch (_: Exception) {}
            }
            ResultadoOperacion.Exito(Unit)
        } catch (e: Exception) {
            ResultadoOperacion.Error("Error al guardar tarifas: ${e.localizedMessage}", e)
        }
    }

    suspend fun guardarTarifa(tarifa: TarifaModelo): ResultadoOperacion<Unit> {
        return guardarTarifas(listOf(tarifa))
    }

    fun obtenerTarifaLocalPorTipo(tipo: String): TarifaModelo? {
        return tarifaDao.obtenerPorTipo(tipo)
    }
}
