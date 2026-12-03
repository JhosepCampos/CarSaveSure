package com.cibertec.cochera.datos

import android.content.Context
import com.cibertec.cochera.modelo.ResultadoOperacion
import com.cibertec.cochera.modelo.TarifaModelo
import com.cibertec.cochera.utilidades.RedUtilidad
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class RepositorioTarifas(
    private val context: Context,
    private val tarifaDao: TarifaDao,
    private val firebaseServicio: FirebaseServicio
) {

    suspend fun obtenerTarifas(): ResultadoOperacion<List<TarifaModelo>> = withContext(Dispatchers.IO) {
        try {
            if (RedUtilidad.hayConexionInternet(context)) {
                try {
                    val remotas = firebaseServicio.obtenerTarifasFirestore()
                    if (remotas.isNotEmpty()) {
                        remotas.forEach { tarifaDao.guardarOActualizar(it) }
                        return@withContext ResultadoOperacion.Exito(remotas)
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

    suspend fun guardarTarifa(tarifa: TarifaModelo): ResultadoOperacion<Unit> = withContext(Dispatchers.IO) {
        try {
            tarifaDao.guardarOActualizar(tarifa)
            if (RedUtilidad.hayConexionInternet(context)) {
                try {
                    firebaseServicio.sincronizarTarifasFirestore(listOf(tarifa))
                } catch (_: Exception) {}
            }
            ResultadoOperacion.Exito(Unit)
        } catch (e: Exception) {
            ResultadoOperacion.Error("Error al guardar tarifa: ${e.localizedMessage}", e)
        }
    }

    fun obtenerTarifaLocalPorTipo(tipo: String): TarifaModelo? {
        return tarifaDao.obtenerPorTipo(tipo)
    }
}

