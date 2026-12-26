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
import com.cibertec.cochera.modelo.TarifaModelo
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
    val tarifasEstandar: List<TarifaModelo> = emptyList(),
    val pendientesSync: Int = 0,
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
            recargarDatosInterno(usuarioParaFiltro)
        }
    }

    private suspend fun recargarDatosInterno(usuarioParaFiltro: UsuarioModelo?) {
        val padron = repositorioVehiculos.listarTodosLosVehiculos()
        val solicitudes = repositorioVehiculos.obtenerSolicitudes()
        val tarifasRes = repositorioTarifas.obtenerTarifas()
        val tarifasActuales = if (tarifasRes is ResultadoOperacion.Exito) {
            tarifasRes.datos
        } else {
            _estadoUI.value.tarifasEstandar
        }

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
                    tarifasEstandar = tarifasActuales,
                    pendientesSync = repositorioVehiculos.contarPendientesSync(),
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
                    tarifasEstandar = tarifasActuales,
                    pendientesSync = repositorioVehiculos.contarPendientesSync(),
                    estaCargando = false,
                    mensajeInfo = resultado.mensaje
                )
            }
            is ResultadoOperacion.Cargando -> {}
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

            _estadoUI.value = _estadoUI.value.copy(estaCargando = true)
            val vehiculo = repositorioVehiculos.obtenerVehiculoPorPlaca(placaUpper)

            if (vehiculo == null) {
                _estadoUI.value = _estadoUI.value.copy(estaCargando = false)
                alTerminar(false, app.getString(R.string.error_placa_no_encontrada, placaUpper))
                return@launch
            }

            if (vehiculo.clienteEmail.equals(usuario.email, ignoreCase = true)) {
                _estadoUI.value = _estadoUI.value.copy(estaCargando = false)
                alTerminar(false, app.getString(R.string.error_placa_ya_vinculada))
                return@launch
            }

            if (vehiculo.clienteEmail.isNotBlank()) {
                _estadoUI.value = _estadoUI.value.copy(estaCargando = false)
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
            recargarDatosInterno(usuario)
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
            recargarDatosInterno(usuarioActual ?: usuarioActualRastreado)
        }
    }

    fun desasociarVehiculo(vehiculoId: String, emailCliente: String) {
        viewModelScope.launch {
            _estadoUI.value = _estadoUI.value.copy(estaCargando = true)
            val vehiculo = repositorioVehiculos.obtenerVehiculoPorId(vehiculoId)
            if (vehiculo != null && vehiculo.clienteEmail.equals(emailCliente, ignoreCase = true)) {
                repositorioVehiculos.desvincularClienteDeVehiculo(vehiculo.id)
            }
            recargarDatosInterno(usuarioActualRastreado)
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
                activo = true,
                fechaRegistro = System.currentTimeMillis()
            )

            val resultado = repositorioVehiculos.registrarVehiculoPadron(nuevoVehiculo)
            _estadoUI.value = _estadoUI.value.copy(operacionEstado = resultado)
            recargarDatosInterno(usuarioActualRastreado)
        }
    }

    /** Edita los datos de un vehículo existente (acción exclusiva de Administrador). */
    fun actualizarVehiculo(
        vehiculoId: String,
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

            val actual = repositorioVehiculos.obtenerVehiculoPorId(vehiculoId)
            if (actual == null) {
                _estadoUI.value = _estadoUI.value.copy(
                    operacionEstado = ResultadoOperacion.Error("No se encontró el vehículo a editar."),
                    estaCargando = false
                )
                return@launch
            }

            if (placaFormateada.isNotBlank()) {
                val existente = repositorioVehiculos.obtenerVehiculoPorPlaca(placaFormateada)
                if (existente != null && existente.id != actual.id) {
                    _estadoUI.value = _estadoUI.value.copy(
                        operacionEstado = ResultadoOperacion.Error(
                            app.getString(R.string.error_placa_duplicada, placaFormateada)
                        ),
                        estaCargando = false
                    )
                    return@launch
                }
            }

            val actualizado = actual.copy(
                nombrePropietario = propietarioLimpio,
                placa = placaFormateada,
                tipoVehiculo = tipoVehiculo,
                usaTarifaEspecial = usaEspecial,
                precioNocheEspecial = if (usaEspecial) nocheEsp else null,
                precioDiaEspecial = if (usaEspecial) diaEsp else null,
                precioVueltaEspecial = if (usaEspecial) vueltaEsp else null,
                clienteEmail = clienteEmail.trim().lowercase()
            )

            val resultado = repositorioVehiculos.registrarVehiculoPadron(actualizado)
            _estadoUI.value = _estadoUI.value.copy(operacionEstado = resultado)
            recargarDatosInterno(usuarioActualRastreado)
        }
    }

    /** Activa o desactiva un vehículo en el padrón (acción exclusiva de Administrador). */
    fun cambiarEstadoActivoVehiculo(
        vehiculoId: String,
        nuevoEstado: Boolean,
        usuario: UsuarioModelo? = null
    ) {
        viewModelScope.launch {
            _estadoUI.value = _estadoUI.value.copy(estaCargando = true)
            val vehiculo = repositorioVehiculos.obtenerVehiculoPorId(vehiculoId)
            if (vehiculo != null) {
                val actualizado = vehiculo.copy(activo = nuevoEstado)
                val res = repositorioVehiculos.registrarVehiculoPadron(actualizado)
                _estadoUI.value = _estadoUI.value.copy(operacionEstado = res)
            }
            recargarDatosInterno(usuario ?: usuarioActualRastreado)
        }
    }

    fun registrarTurnoEnFecha(
        vehiculoId: String,
        modalidad: String,
        fechaTimestamp: Long = System.currentTimeMillis(),
        usuario: UsuarioModelo? = null
    ) {
        val app = getApplication<Application>()
        val usuarioActivo = usuario ?: usuarioActualRastreado

        if (usuarioActivo != null && !usuarioActivo.esAdmin() &&
            !CalculadoraTarifaUtilidad.esMismoDia(fechaTimestamp, System.currentTimeMillis())
        ) {
            _estadoUI.value = _estadoUI.value.copy(
                operacionEstado = ResultadoOperacion.Error(app.getString(R.string.error_solo_admin_fecha))
            )
            return
        }

        viewModelScope.launch {
            _estadoUI.value = _estadoUI.value.copy(estaCargando = true)

            val vehiculo = repositorioVehiculos.obtenerVehiculoPorId(vehiculoId)
            if (vehiculo != null && !vehiculo.activo) {
                _estadoUI.value = _estadoUI.value.copy(
                    operacionEstado = ResultadoOperacion.Error(app.getString(R.string.error_vehiculo_desactivado)),
                    estaCargando = false
                )
                return@launch
            }

            // Asegura usar siempre la tarifa estándar más reciente (local + Firestore) para nuevos ingresos
            repositorioTarifas.obtenerTarifas()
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
            _estadoUI.value = _estadoUI.value.copy(operacionEstado = resultado)
            recargarDatosInterno(usuarioActivo)
        }
    }

    /** Permite al trabajador y administrador editar la modalidad (Noche/Día/Vuelta), monto y nota de una entrada. */
    fun editarRegistroEntrada(
        movimiento: RegistroMovimientoModelo,
        nuevaModalidad: String,
        nuevoMonto: Double,
        nuevaNota: String,
        usuario: UsuarioModelo? = null
    ) {
        viewModelScope.launch {
            _estadoUI.value = _estadoUI.value.copy(estaCargando = true)
            val actualizado = movimiento.copy(
                modalidad = nuevaModalidad,
                montoCobrado = nuevoMonto,
                nota = nuevaNota.trim()
            )
            val resultado = repositorioVehiculos.guardarMovimiento(actualizado)
            _estadoUI.value = _estadoUI.value.copy(operacionEstado = resultado)
            recargarDatosInterno(usuario ?: usuarioActualRastreado)
        }
    }

    fun calcularMontoSugerido(vehiculo: VehiculoModelo?, modalidad: String): Double {
        val tipo = vehiculo?.tipoVehiculo ?: TipoVehiculoModelo.AUTO.valor
        val tarifaEstandar = _estadoUI.value.tarifasEstandar.firstOrNull {
            it.tipoVehiculo.equals(tipo, ignoreCase = true)
        } ?: repositorioTarifas.obtenerTarifaLocalPorTipo(tipo)

        return CalculadoraTarifaUtilidad.calcularMontoParaVehiculo(
            modalidad = modalidad,
            vehiculo = vehiculo,
            tarifaEstandar = tarifaEstandar
        )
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
            _estadoUI.value = _estadoUI.value.copy(operacionEstado = resultado)
            recargarDatosInterno(usuarioActualRastreado)
        }
    }

    fun eliminarMovimiento(id: String) {
        viewModelScope.launch {
            _estadoUI.value = _estadoUI.value.copy(estaCargando = true)
            val res = repositorioVehiculos.eliminarMovimiento(id)
            _estadoUI.value = _estadoUI.value.copy(operacionEstado = res)
            recargarDatosInterno(usuarioActualRastreado)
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
            recargarDatosInterno(usuario ?: usuarioActualRastreado)
            if (resultado is ResultadoOperacion.Exito) {
                alTerminar(true, "Tarifa especial actualizada correctamente. Los nuevos registros usarán estos precios.")
            } else {
                alTerminar(false, "Error al actualizar la tarifa especial")
            }
        }
    }

    /** Actualiza el conteo de registros locales pendientes de sincronización. */
    fun actualizarConteoPendientes() {
        _estadoUI.value = _estadoUI.value.copy(
            pendientesSync = repositorioVehiculos.contarPendientesSync()
        )
    }

    /** Sincroniza silenciosamente en segundo plano al recuperar conexión a internet. */
    fun sincronizarAutomaticamenteEnSegundoPlano(usuario: UsuarioModelo?) {
        if (usuario == null) return
        viewModelScope.launch {
            repositorioTarifas.sincronizarPendientes()
            val resSync = repositorioVehiculos.sincronizarPendientes()
            if (resSync is ResultadoOperacion.Exito) {
                recargarDatosInterno(usuario)
            } else {
                actualizarConteoPendientes()
            }
        }
    }

    /** Sincronización manual disparada por el usuario desde el botón en Inicio. */
    fun sincronizarManualmente(
        usuario: UsuarioModelo?,
        alTerminar: (Boolean, String) -> Unit
    ) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            _estadoUI.value = _estadoUI.value.copy(estaCargando = true)
            repositorioTarifas.sincronizarPendientes()
            val resSync = repositorioVehiculos.sincronizarPendientes()
            recargarDatosInterno(usuario ?: usuarioActualRastreado)

            if (resSync is ResultadoOperacion.Exito) {
                alTerminar(true, app.getString(R.string.sync_exitosa))
            } else {
                alTerminar(false, app.getString(R.string.sync_sin_internet))
            }
        }
    }
}
