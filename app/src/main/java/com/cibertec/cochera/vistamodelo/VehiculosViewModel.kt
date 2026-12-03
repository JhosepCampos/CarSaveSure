package com.cibertec.cochera.vistamodelo

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cibertec.cochera.R
import com.cibertec.cochera.datos.BaseDatosLocalHelper
import com.cibertec.cochera.datos.FirebaseServicio
import com.cibertec.cochera.datos.RepositorioTarifas
import com.cibertec.cochera.datos.RepositorioVehiculos
import com.cibertec.cochera.datos.TarifaDao
import com.cibertec.cochera.datos.VehiculoDao
import com.cibertec.cochera.modelo.EstadoPago
import com.cibertec.cochera.modelo.EstadoRegistro
import com.cibertec.cochera.modelo.EstadoSolicitud
import com.cibertec.cochera.modelo.RegistroMovimientoModelo
import com.cibertec.cochera.modelo.ResultadoOperacion
import com.cibertec.cochera.modelo.SolicitudVinculacionModelo
import com.cibertec.cochera.modelo.TipoVehiculoModelo
import com.cibertec.cochera.modelo.UsuarioModelo
import com.cibertec.cochera.modelo.VehiculoModelo
import com.cibertec.cochera.utilidades.CalculadoraTarifaUtilidad
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class VehiculosEstadoUI(
    val movimientos: List<RegistroMovimientoModelo> = emptyList(),
    val vehiculosPadron: List<VehiculoModelo> = emptyList(),
    val vehiculosFiltrados: List<VehiculoModelo> = emptyList(),
    val solicitudesPendientes: List<SolicitudVinculacionModelo> = emptyList(),
    val misSolicitudesPendientesCliente: List<SolicitudVinculacionModelo> = emptyList(),
    val vehiculoEncontrado: VehiculoModelo? = null,
    val operacionEstado: ResultadoOperacion<Unit> = ResultadoOperacion.Exito(Unit),
    val busquedaPlaca: String = "",
    val estaCargando: Boolean = false,
    val mensajeInfo: String? = null
)

class VehiculosViewModel(application: Application) : AndroidViewModel(application) {

    private val dbHelper = BaseDatosLocalHelper(application)
    private val vehiculoDao = VehiculoDao(dbHelper)
    private val tarifaDao = TarifaDao(dbHelper)
    private val firebaseServicio = FirebaseServicio()

    private val repositorioVehiculos = RepositorioVehiculos(application, vehiculoDao, firebaseServicio)
    private val repositorioTarifas = RepositorioTarifas(application, tarifaDao, firebaseServicio)

    private val _estadoUI = MutableStateFlow(VehiculosEstadoUI(estaCargando = true))
    val estadoUI: StateFlow<VehiculosEstadoUI> = _estadoUI.asStateFlow()

    init {
        cargarDatos()
    }

    // Variable para rastrear el usuario con el que se está filtrando actualmente
    private var usuarioActualRastreado: UsuarioModelo? = null

    fun establecerUsuarioActual(usuario: UsuarioModelo?) {
        usuarioActualRastreado = usuario
        // Limpiamos la lista filtrada inmediatamente si es cliente para prevenir el parpadeo de datos ajenos
        if (usuario != null && usuario.esCliente()) {
            val soloMios = _estadoUI.value.vehiculosPadron.filter {
                it.clienteEmail.equals(usuario.email, ignoreCase = true)
            }
            _estadoUI.value = _estadoUI.value.copy(
                vehiculosFiltrados = soloMios
            )
        }
    }

    fun cargarDatos(usuario: UsuarioModelo? = null) {
        if (usuario != null) {
            usuarioActualRastreado = usuario
        }
        val usuarioParaFiltro = usuario ?: usuarioActualRastreado

        viewModelScope.launch {
            _estadoUI.value = _estadoUI.value.copy(estaCargando = true)
            val padron = repositorioVehiculos.listarTodosLosVehiculos()
            val solicitudes = repositorioVehiculos.obtenerSolicitudes()

            when (val resultado = repositorioVehiculos.obtenerMovimientos()) {
                is ResultadoOperacion.Exito -> {
                    val padronFiltrado = if (usuarioParaFiltro != null && usuarioParaFiltro.esCliente()) {
                        // CLIENTE: ÚNICAMENTE los vehículos que ya han sido confirmados y aprobados con su email
                        padron.filter { it.clienteEmail.equals(usuarioParaFiltro.email, ignoreCase = true) }
                    } else if (usuarioParaFiltro == null) {
                        // Si aún no se sabe el rol y no se ha pasado usuario, no mostramos padrón general si pudiera ser cliente
                        emptyList()
                    } else {
                        // TRABAJADOR / ADMIN: Todo el padrón
                        padron
                    }

                    val misSols = if (usuarioParaFiltro != null && usuarioParaFiltro.esCliente()) {
                        solicitudes.filter {
                            it.clienteEmail.equals(usuarioParaFiltro.email, ignoreCase = true) &&
                                    it.estado == EstadoSolicitud.PENDIENTE.name
                        }
                    } else emptyList()

                    val solsPendientesTrabajador = if (usuarioParaFiltro != null && !usuarioParaFiltro.esCliente()) {
                        solicitudes.filter { it.estado == EstadoSolicitud.PENDIENTE.name }
                    } else emptyList()

                    _estadoUI.value = _estadoUI.value.copy(
                        movimientos = resultado.datos,
                        vehiculosPadron = padronFiltrado,
                        vehiculosFiltrados = padronFiltrado,
                        solicitudesPendientes = solsPendientesTrabajador,
                        misSolicitudesPendientesCliente = misSols,
                        estaCargando = false
                    )
                    aplicarFiltroPlaca()
                }
                is ResultadoOperacion.Error -> {
                    val padronFiltrado = if (usuarioParaFiltro != null && usuarioParaFiltro.esCliente()) {
                        padron.filter { it.clienteEmail.equals(usuarioParaFiltro.email, ignoreCase = true) }
                    } else if (usuarioParaFiltro == null) {
                        emptyList()
                    } else {
                        padron
                    }

                    _estadoUI.value = _estadoUI.value.copy(
                        vehiculosPadron = padronFiltrado,
                        vehiculosFiltrados = padronFiltrado,
                        estaCargando = false,
                        mensajeInfo = resultado.mensaje
                    )
                }
                is ResultadoOperacion.Cargando -> {}
            }
        }
    }

    // EL CLIENTE SOLICITA VINCULAR UNA PLACA
    fun solicitarVinculacionPlaca(
        placa: String,
        usuario: UsuarioModelo,
        alTerminar: (Boolean, String) -> Unit
    ) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            val placaUpper = placa.trim().uppercase()
            if (placaUpper.isBlank()) {
                alTerminar(false, app.getString(R.string.error_placa_vacia_solicitud))
                return@launch
            }

            val vehiculo = repositorioVehiculos.obtenerVehiculoPorPlaca(placaUpper)

            if (vehiculo == null) {
                alTerminar(false, app.getString(R.string.error_placa_no_encontrada, placaUpper))
                return@launch
            }

            if (vehiculo.clienteEmail.equals(usuario.email, ignoreCase = true)) {
                alTerminar(false, app.getString(R.string.error_placa_ya_vinculada))
                return@launch
            }

            if (vehiculo.clienteEmail.isNotBlank()) {
                alTerminar(false, app.getString(R.string.error_placa_otro_cliente))
                return@launch
            }

            // Crear ID único de solicitud por placa y usuario para no duplicar
            val solId = "sol_${placaUpper}_${usuario.uid}"
            val solicitud = SolicitudVinculacionModelo(
                id = solId,
                placa = placaUpper,
                clienteEmail = usuario.email.trim().lowercase(),
                clienteNombre = usuario.nombre.trim(),
                estado = EstadoSolicitud.PENDIENTE.name,
                fechaSolicitud = System.currentTimeMillis()
            )

            repositorioVehiculos.enviarSolicitudVinculacion(solicitud)
            cargarDatos(usuario)
            alTerminar(true, app.getString(R.string.exito_solicitud_enviada, placaUpper))
        }
    }

    // EL TRABAJADOR / ADMIN CONFIRMA LA SOLICITUD Y SINCRONIZA CORREO + NOMBRE DEL PROPIETARIO
    fun responderSolicitudVinculacion(
        solicitud: SolicitudVinculacionModelo,
        aceptar: Boolean,
        usuarioActual: UsuarioModelo? = null
    ) {
        viewModelScope.launch {
            _estadoUI.value = _estadoUI.value.copy(estaCargando = true)
            if (aceptar) {
                val vehiculo = repositorioVehiculos.obtenerVehiculoPorPlaca(solicitud.placa)
                if (vehiculo != null) {
                    val correoNormalizado = solicitud.clienteEmail.trim().lowercase()
                    val nombreSincronizado = solicitud.clienteNombre.trim().ifBlank { vehiculo.nombrePropietario }
                    val actualizado = vehiculo.copy(
                        clienteEmail = correoNormalizado,
                        nombrePropietario = nombreSincronizado
                    )
                    repositorioVehiculos.registrarVehiculoPadron(actualizado)
                }
            }
            // Elimina la solicitud resuelta
            repositorioVehiculos.eliminarSolicitud(solicitud.id)
            cargarDatos(usuarioActual)
        }
    }

    fun desasociarVehiculo(vehiculoId: String, emailCliente: String) {
        viewModelScope.launch {
            val vehiculo = repositorioVehiculos.obtenerVehiculoPorId(vehiculoId)
            if (vehiculo != null && vehiculo.clienteEmail.equals(emailCliente, ignoreCase = true)) {
                repositorioVehiculos.desvincularClienteDeVehiculo(vehiculo.id)
                cargarDatos()
            }
        }
    }

    fun registrarNuevoVehiculo(
        nombrePropietario: String,
        placa: String,
        tipoVehiculo: String,
        usaEspecial: Boolean,
        nocheEsp: Double?,
        diaEsp: Double?,
        vueltaEsp: Double?,
        clienteEmail: String
    ) {
        val app = getApplication<Application>()
        val propietarioLimpio = nombrePropietario.trim()
        if (propietarioLimpio.isBlank()) {
            _estadoUI.value = _estadoUI.value.copy(
                operacionEstado = ResultadoOperacion.Error(app.getString(R.string.error_nombre_propietario_obligatorio))
            )
            return
        }

        val placaFormateada = placa.trim().uppercase()

        viewModelScope.launch {
            _estadoUI.value = _estadoUI.value.copy(estaCargando = true)

            if (placaFormateada.isNotBlank()) {
                val existente = repositorioVehiculos.obtenerVehiculoPorPlaca(placaFormateada)
                if (existente != null) {
                    _estadoUI.value = _estadoUI.value.copy(
                        operacionEstado = ResultadoOperacion.Error(
                            app.getString(R.string.error_placa_duplicada, placaFormateada)
                        ),
                        estaCargando = false
                    )
                    return@launch
                }
            }

            val nuevoVehiculo = VehiculoModelo(
                nombrePropietario = propietarioLimpio,
                placa = placaFormateada,
                tipoVehiculo = tipoVehiculo,
                usaTarifaEspecial = usaEspecial,
                precioNocheEspecial = if (usaEspecial) nocheEsp else null,
                precioDiaEspecial = if (usaEspecial) diaEsp else null,
                precioVueltaEspecial = if (usaEspecial) vueltaEsp else null,
                clienteEmail = clienteEmail.trim().lowercase(),
                fechaRegistro = System.currentTimeMillis()
            )

            val resultado = repositorioVehiculos.registrarVehiculoPadron(nuevoVehiculo)
            _estadoUI.value = _estadoUI.value.copy(
                operacionEstado = resultado,
                estaCargando = false
            )
            cargarDatos()
        }
    }

    fun registrarTurnoEnFecha(
        vehiculoId: String,
        modalidad: String,
        fechaTimestamp: Long = System.currentTimeMillis()
    ) {
        viewModelScope.launch {
            _estadoUI.value = _estadoUI.value.copy(estaCargando = true)

            val vehiculo = repositorioVehiculos.obtenerVehiculoPorId(vehiculoId)
            val tipo = vehiculo?.tipoVehiculo ?: TipoVehiculoModelo.AUTO.valor
            val tarifaEstandar = repositorioTarifas.obtenerTarifaLocalPorTipo(tipo)

            val montoCalculado = CalculadoraTarifaUtilidad.calcularMontoParaVehiculo(
                modalidad = modalidad,
                vehiculo = vehiculo,
                tarifaEstandar = tarifaEstandar
            )

            val movimiento = RegistroMovimientoModelo(
                vehiculoId = vehiculo?.id ?: vehiculoId,
                placa = vehiculo?.placa ?: "",
                tipoVehiculo = tipo,
                modalidad = modalidad,
                horaIngreso = fechaTimestamp,
                montoCobrado = montoCalculado,
                estadoPago = EstadoPago.DEBE.name,
                estadoRegistro = EstadoRegistro.ACTIVO.name,
                clienteEmail = vehiculo?.clienteEmail ?: ""
            )

            val resultado = repositorioVehiculos.guardarMovimiento(movimiento)
            _estadoUI.value = _estadoUI.value.copy(
                operacionEstado = resultado,
                estaCargando = false
            )
            cargarDatos()
        }
    }

    fun procesarSalida(
        movimiento: RegistroMovimientoModelo,
        estadoPago: String,
        montoFinal: Double? = null
    ) {
        viewModelScope.launch {
            _estadoUI.value = _estadoUI.value.copy(estaCargando = true)
            val horaSalidaActual = System.currentTimeMillis()
            val monto = montoFinal ?: movimiento.montoCobrado

            val movimientoActualizado = movimiento.copy(
                horaSalida = horaSalidaActual,
                montoCobrado = monto,
                estadoPago = estadoPago,
                estadoRegistro = EstadoRegistro.INACTIVO.name
            )

            val resultado = repositorioVehiculos.guardarMovimiento(movimientoActualizado)
            _estadoUI.value = _estadoUI.value.copy(
                operacionEstado = resultado,
                estaCargando = false
            )
            cargarDatos()
        }
    }

    fun eliminarMovimiento(id: String) {
        viewModelScope.launch {
            _estadoUI.value = _estadoUI.value.copy(estaCargando = true)
            val res = repositorioVehiculos.eliminarMovimiento(id)
            _estadoUI.value = _estadoUI.value.copy(operacionEstado = res, estaCargando = false)
            cargarDatos()
        }
    }

    fun buscarPorPlaca(texto: String) {
        _estadoUI.value = _estadoUI.value.copy(busquedaPlaca = texto.uppercase())
        aplicarFiltroPlaca()
    }

    private fun aplicarFiltroPlaca() {
        val query = _estadoUI.value.busquedaPlaca.trim()
        val base = _estadoUI.value.vehiculosPadron
        val filtrados = if (query.isBlank()) {
            base
        } else {
            base.filter {
                it.placa.contains(query, ignoreCase = true) ||
                    it.nombrePropietario.contains(query, ignoreCase = true)
            }
        }
        _estadoUI.value = _estadoUI.value.copy(vehiculosFiltrados = filtrados)
    }

    fun limpiarOperacionEstado() {
        _estadoUI.value = _estadoUI.value.copy(operacionEstado = ResultadoOperacion.Exito(Unit), mensajeInfo = null)
    }

    // Actualizar solo los precios de tarifa especial de un vehículo (no afecta movimientos anteriores)
    fun actualizarTarifaEspecial(
        vehiculoId: String,
        nocheEsp: Double,
        diaEsp: Double,
        vueltaEsp: Double,
        usuario: UsuarioModelo? = null,
        alTerminar: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            _estadoUI.value = _estadoUI.value.copy(estaCargando = true)
            val vehiculo = repositorioVehiculos.obtenerVehiculoPorId(vehiculoId)
            if (vehiculo == null) {
                _estadoUI.value = _estadoUI.value.copy(estaCargando = false)
                alTerminar(false, "No se encontró el vehículo seleccionado")
                return@launch
            }
            if (!vehiculo.usaTarifaEspecial) {
                _estadoUI.value = _estadoUI.value.copy(estaCargando = false)
                alTerminar(false, "Este vehículo no tiene tarifa especial activa")
                return@launch
            }
            val actualizado = vehiculo.copy(
                precioNocheEspecial = nocheEsp,
                precioDiaEspecial = diaEsp,
                precioVueltaEspecial = vueltaEsp
            )
            val resultado = repositorioVehiculos.registrarVehiculoPadron(actualizado)
            cargarDatos(usuario)
            if (resultado is ResultadoOperacion.Exito) {
                alTerminar(true, "Tarifa especial actualizada correctamente. Los nuevos registros usarán estos precios.")
            } else {
                alTerminar(false, "Error al actualizar la tarifa especial")
            }
        }
    }
}
