package com.cibertec.cochera.vistamodelo

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cibertec.cochera.R
import com.cibertec.cochera.datos.BaseDatosLocalHelper
import com.cibertec.cochera.datos.FirebaseServicio
import com.cibertec.cochera.datos.UsuarioDao
import com.cibertec.cochera.modelo.ResultadoOperacion
import com.cibertec.cochera.modelo.RolUsuario
import com.cibertec.cochera.modelo.UsuarioModelo
import com.cibertec.cochera.utilidades.RedUtilidad
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthEstadoUI(
    val resultado: ResultadoOperacion<UsuarioModelo?> = ResultadoOperacion.Exito(null),
    val usuario: UsuarioModelo? = null,
    val sesionActiva: Boolean = false
)

class AutenticacionViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val dbHelper: BaseDatosLocalHelper by lazy { BaseDatosLocalHelper(getApplication()) }
    private val usuarioDao: UsuarioDao by lazy { UsuarioDao(dbHelper) }
    private val firebaseServicio: FirebaseServicio by lazy { FirebaseServicio() }

    private val _estadoUI = MutableStateFlow(AuthEstadoUI())
    val estadoUI: StateFlow<AuthEstadoUI> = _estadoUI.asStateFlow()

    init {
        verificarSesionExistente()
    }

    private fun verificarSesionExistente() {
        try {
            val user = firebaseServicio.usuarioActual
            val sesionLocal = usuarioDao.obtenerSesionGuardada()

            // Solo habilita el acceso offline si el usuario ya contaba con una sesión iniciada previamente
            if (user != null) {
                viewModelScope.launch {
                    val modelo = if (RedUtilidad.hayConexionInternet(getApplication())) {
                        try {
                            val remoto = firebaseServicio.obtenerUsuarioActualModelo()
                            if (remoto != null) {
                                usuarioDao.guardarSesion(remoto)
                                remoto
                            } else {
                                sesionLocal ?: UsuarioModelo(
                                    uid = user.uid,
                                    email = user.email ?: "",
                                    nombre = user.displayName ?: "Usuario",
                                    rol = RolUsuario.CLIENTE.name
                                )
                            }
                        } catch (_: Exception) {
                            sesionLocal
                        }
                    } else {
                        sesionLocal
                    }

                    if (modelo != null) {
                        _estadoUI.value = AuthEstadoUI(
                            resultado = ResultadoOperacion.Exito(modelo),
                            usuario = modelo,
                            sesionActiva = true
                        )
                    }
                }
            }
        } catch (_: Exception) {}
    }

    fun iniciarSesion(email: String, clave: String) {
        if (email.isBlank() || clave.isBlank()) {
            _estadoUI.value = _estadoUI.value.copy(
                resultado = ResultadoOperacion.Error("Completa todos los campos")
            )
            return
        }

        val app = getApplication<Application>()
        viewModelScope.launch {
            _estadoUI.value = _estadoUI.value.copy(resultado = ResultadoOperacion.Cargando)
            try {
                if (!RedUtilidad.hayConexionInternet(app)) {
                    _estadoUI.value = _estadoUI.value.copy(
                        resultado = ResultadoOperacion.Error(app.getString(R.string.error_internet_login))
                    )
                    return@launch
                }

                firebaseServicio.iniciarSesion(email.trim(), clave.trim())
                val usuarioModelo = firebaseServicio.obtenerUsuarioActualModelo() ?: UsuarioModelo(
                    uid = firebaseServicio.usuarioActual?.uid ?: "",
                    email = email.trim(),
                    nombre = firebaseServicio.usuarioActual?.displayName ?: "Usuario",
                    rol = RolUsuario.CLIENTE.name
                )

                // Guarda la sesión en SQLite para permitir trabajo offline posterior
                usuarioDao.guardarSesion(usuarioModelo)

                _estadoUI.value = AuthEstadoUI(
                    resultado = ResultadoOperacion.Exito(usuarioModelo),
                    usuario = usuarioModelo,
                    sesionActiva = true
                )
            } catch (e: Exception) {
                _estadoUI.value = _estadoUI.value.copy(
                    resultado = ResultadoOperacion.Error(e.localizedMessage ?: "Error al autenticar")
                )
            }
        }
    }

    fun registrar(nombre: String, email: String, clave: String) {
        if (nombre.isBlank() || email.isBlank() || clave.isBlank()) {
            _estadoUI.value = _estadoUI.value.copy(
                resultado = ResultadoOperacion.Error("Completa todos los campos obligatorios")
            )
            return
        }

        viewModelScope.launch {
            _estadoUI.value = _estadoUI.value.copy(resultado = ResultadoOperacion.Cargando)
            try {
                if (!RedUtilidad.hayConexionInternet(getApplication())) {
                    _estadoUI.value = _estadoUI.value.copy(
                        resultado = ResultadoOperacion.Error("Se requiere internet para registrar una nueva cuenta")
                    )
                    return@launch
                }

                val nuevoUsuario = firebaseServicio.registrarUsuario(nombre.trim(), email.trim(), clave.trim())
                usuarioDao.guardarSesion(nuevoUsuario)

                _estadoUI.value = AuthEstadoUI(
                    resultado = ResultadoOperacion.Exito(nuevoUsuario),
                    usuario = nuevoUsuario,
                    sesionActiva = true
                )
            } catch (e: Exception) {
                _estadoUI.value = _estadoUI.value.copy(
                    resultado = ResultadoOperacion.Error(e.localizedMessage ?: "Error al registrar")
                )
            }
        }
    }

    fun cerrarSesion() {
        try {
            firebaseServicio.cerrarSesion()
            usuarioDao.limpiarSesion()
        } catch (_: Exception) {}
        _estadoUI.value = AuthEstadoUI(sesionActiva = false, usuario = null)
    }

    fun limpiarEstadoError() {
        _estadoUI.value = _estadoUI.value.copy(resultado = ResultadoOperacion.Exito(_estadoUI.value.usuario))
    }
}
