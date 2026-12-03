package com.cibertec.cochera.vistamodelo

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cibertec.cochera.datos.FirebaseServicio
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

    private val firebaseServicio: FirebaseServicio by lazy { FirebaseServicio() }

    private val _estadoUI = MutableStateFlow(AuthEstadoUI())
    val estadoUI: StateFlow<AuthEstadoUI> = _estadoUI.asStateFlow()

    init {
        verificarSesionExistente()
    }

    private fun verificarSesionExistente() {
        try {
            val user = firebaseServicio.usuarioActual
            if (user != null) {
                viewModelScope.launch {
                    val modelo = if (RedUtilidad.hayConexionInternet(getApplication())) {
                        try {
                            firebaseServicio.obtenerUsuarioActualModelo() ?: UsuarioModelo(
                                uid = user.uid,
                                email = user.email ?: "",
                                nombre = user.displayName ?: "Usuario",
                                rol = RolUsuario.TRABAJADOR.name
                            )
                        } catch (_: Exception) {
                            UsuarioModelo(
                                uid = user.uid,
                                email = user.email ?: "",
                                nombre = "Usuario (Local)",
                                rol = RolUsuario.TRABAJADOR.name
                            )
                        }
                    } else {
                        UsuarioModelo(
                            uid = user.uid,
                            email = user.email ?: "",
                            nombre = "Modo Offline",
                            rol = RolUsuario.TRABAJADOR.name
                        )
                    }
                    _estadoUI.value = AuthEstadoUI(
                        resultado = ResultadoOperacion.Exito(modelo),
                        usuario = modelo,
                        sesionActiva = true
                    )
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

        viewModelScope.launch {
            _estadoUI.value = _estadoUI.value.copy(resultado = ResultadoOperacion.Cargando)
            try {
                if (!RedUtilidad.hayConexionInternet(getApplication())) {
                    val usuarioOffline = UsuarioModelo(
                        uid = "offline_user",
                        nombre = "Operador Local",
                        email = email.trim(),
                        rol = RolUsuario.TRABAJADOR.name
                    )
                    _estadoUI.value = AuthEstadoUI(
                        resultado = ResultadoOperacion.Exito(usuarioOffline),
                        usuario = usuarioOffline,
                        sesionActiva = true
                    )
                    return@launch
                }

                firebaseServicio.iniciarSesion(email.trim(), clave.trim())
                val usuarioModelo = firebaseServicio.obtenerUsuarioActualModelo() ?: UsuarioModelo(
                    uid = firebaseServicio.usuarioActual?.uid ?: "",
                    email = email.trim(),
                    nombre = "Usuario",
                    rol = RolUsuario.CLIENTE.name
                )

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
        } catch (_: Exception) {}
        _estadoUI.value = AuthEstadoUI(sesionActiva = false, usuario = null)
    }

    fun limpiarEstadoError() {
        _estadoUI.value = _estadoUI.value.copy(resultado = ResultadoOperacion.Exito(_estadoUI.value.usuario))
    }
}
