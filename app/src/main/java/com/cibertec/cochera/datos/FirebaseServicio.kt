package com.cibertec.cochera.datos

import com.cibertec.cochera.modelo.RegistroMovimientoModelo
import com.cibertec.cochera.modelo.RolUsuario
import com.cibertec.cochera.modelo.SolicitudVinculacionModelo
import com.cibertec.cochera.modelo.TarifaModelo
import com.cibertec.cochera.modelo.TipoVehiculoModelo
import com.cibertec.cochera.modelo.UsuarioModelo
import com.cibertec.cochera.modelo.VehiculoModelo
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class FirebaseServicio {
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    val usuarioActual: FirebaseUser?
        get() = try { auth.currentUser } catch (e: Exception) { null }

    suspend fun iniciarSesion(email: String, contrasena: String): FirebaseUser {
        val resultado = auth.signInWithEmailAndPassword(email, contrasena).await()
        return resultado.user ?: throw Exception("Usuario no encontrado")
    }

    suspend fun registrarUsuario(nombre: String, email: String, contrasena: String): UsuarioModelo {
        val resultado = auth.createUserWithEmailAndPassword(email, contrasena).await()
        val user = resultado.user ?: throw Exception("Fallo en la creación del usuario")
        
        val usuarioModelo = UsuarioModelo(
            uid = user.uid,
            nombre = nombre,
            email = email,
            rol = RolUsuario.CLIENTE.name
        )
        
        firestore.collection("usuarios")
            .document(user.uid)
            .set(usuarioModelo.toMap())
            .await()

        return usuarioModelo
    }

    suspend fun obtenerUsuarioActualModelo(): UsuarioModelo? {
        val uid = auth.currentUser?.uid ?: return null
        val doc = firestore.collection("usuarios").document(uid).get().await()
        return if (doc.exists()) {
            UsuarioModelo(
                uid = doc.getString("uid") ?: uid,
                nombre = doc.getString("nombre") ?: "",
                email = doc.getString("email") ?: "",
                rol = doc.getString("rol") ?: RolUsuario.CLIENTE.name
            )
        } else null
    }

    fun cerrarSesion() {
        try {
            auth.signOut()
        } catch (_: Exception) {}
    }

    // --- Padrón de Vehículos ---
    suspend fun sincronizarVehiculoPadron(vehiculo: VehiculoModelo) {
        val docId = vehiculo.id.ifBlank { vehiculo.placa.trim().uppercase() }
        require(docId.isNotBlank()) { "El vehículo debe tener un identificador válido." }
        firestore.collection("vehiculos_padron")
            .document(docId)
            .set(vehiculo.copy(id = docId).toMap())
            .await()
    }

    suspend fun obtenerVehiculosPadron(): List<VehiculoModelo> {
        val snapshot = firestore.collection("vehiculos_padron").get().await()
        return snapshot.documents.mapNotNull { doc ->
            try {
                VehiculoModelo(
                    id = doc.getString("id")?.takeIf { it.isNotBlank() } ?: doc.id,
                    nombrePropietario = doc.getString("nombrePropietario") ?: "",
                    placa = doc.getString("placa") ?: "",
                    tipoVehiculo = doc.getString("tipoVehiculo") ?: TipoVehiculoModelo.AUTO.valor,
                    usaTarifaEspecial = doc.getBoolean("usaTarifaEspecial") ?: false,
                    precioNocheEspecial = doc.getDouble("precioNocheEspecial"),
                    precioDiaEspecial = doc.getDouble("precioDiaEspecial"),
                    precioVueltaEspecial = doc.getDouble("precioVueltaEspecial"),
                    clienteEmail = doc.getString("clienteEmail") ?: "",
                    activo = doc.getBoolean("activo") ?: true,
                    fechaRegistro = doc.getLong("fechaRegistro") ?: 0L
                )
            } catch (_: Exception) {
                null
            }
        }
    }

    // --- Solicitudes de Vinculación ---
    suspend fun sincronizarSolicitud(sol: SolicitudVinculacionModelo) {
        firestore.collection("solicitudes_vinculacion")
            .document(sol.id)
            .set(sol.toMap())
            .await()
    }

    suspend fun obtenerSolicitudesFirestore(): List<SolicitudVinculacionModelo> {
        val snapshot = firestore.collection("solicitudes_vinculacion").get().await()
        return snapshot.documents.mapNotNull { doc ->
            try {
                SolicitudVinculacionModelo(
                    id = doc.getString("id") ?: doc.id,
                    placa = doc.getString("placa") ?: "",
                    clienteEmail = doc.getString("clienteEmail") ?: "",
                    clienteNombre = doc.getString("clienteNombre") ?: "",
                    estado = doc.getString("estado") ?: "PENDIENTE",
                    fechaSolicitud = doc.getLong("fechaSolicitud") ?: 0L
                )
            } catch (_: Exception) {
                null
            }
        }
    }

    suspend fun eliminarSolicitudFirestore(id: String) {
        firestore.collection("solicitudes_vinculacion").document(id).delete().await()
    }

    // --- Movimientos ---
    suspend fun sincronizarMovimientoFirestore(mov: RegistroMovimientoModelo) {
        val docRef = if (mov.id.isBlank()) {
            firestore.collection("movimientos").document()
        } else {
            firestore.collection("movimientos").document(mov.id)
        }
        val movConId = if (mov.id.isBlank()) mov.copy(id = docRef.id) else mov
        docRef.set(movConId.toMap()).await()
    }

    suspend fun obtenerMovimientosFirestore(): List<RegistroMovimientoModelo> {
        val snapshot = firestore.collection("movimientos").get().await()
        return snapshot.documents.mapNotNull { doc ->
            try {
                RegistroMovimientoModelo(
                    id = doc.getString("id") ?: doc.id,
                    vehiculoId = doc.getString("vehiculoId") ?: "",
                    placa = doc.getString("placa") ?: "",
                    tipoVehiculo = doc.getString("tipoVehiculo") ?: TipoVehiculoModelo.AUTO.valor,
                    modalidad = doc.getString("modalidad") ?: "NOCHE",
                    horaIngreso = doc.getLong("horaIngreso") ?: 0L,
                    horaSalida = doc.getLong("horaSalida"),
                    montoCobrado = doc.getDouble("montoCobrado") ?: 0.0,
                    estadoPago = doc.getString("estadoPago") ?: "DEBE",
                    estadoRegistro = doc.getString("estadoRegistro") ?: "ACTIVO",
                    nota = doc.getString("nota") ?: "",
                    clienteEmail = doc.getString("clienteEmail") ?: ""
                )
            } catch (_: Exception) {
                null
            }
        }
    }

    suspend fun eliminarMovimientoFirestore(id: String) {
        firestore.collection("movimientos").document(id).delete().await()
    }

    // --- Tarifas Estándar ---
    suspend fun sincronizarTarifasFirestore(tarifas: List<TarifaModelo>) {
        for (tarifa in tarifas) {
            val mapa = mapOf(
                "tipoVehiculo" to tarifa.tipoVehiculo,
                "precioNoche" to tarifa.precioNoche,
                "precioDia" to tarifa.precioDia,
                "precioVuelta" to tarifa.precioVuelta
            )
            firestore.collection("tarifas")
                .document(tarifa.tipoVehiculo)
                .set(mapa)
                .await()
        }
    }

    suspend fun obtenerTarifasFirestore(): List<TarifaModelo> {
        val snapshot = firestore.collection("tarifas").get().await()
        return snapshot.documents.mapNotNull { doc ->
            try {
                TarifaModelo(
                    tipoVehiculo = doc.getString("tipoVehiculo") ?: TipoVehiculoModelo.AUTO.valor,
                    precioNoche = doc.getDouble("precioNoche") ?: 0.0,
                    precioDia = doc.getDouble("precioDia") ?: 0.0,
                    precioVuelta = doc.getDouble("precioVuelta") ?: 0.0
                )
            } catch (_: Exception) {
                null
            }
        }
    }
}
