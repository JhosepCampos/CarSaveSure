package com.cibertec.cochera.modelo

enum class RolUsuario {
    ADMIN,
    TRABAJADOR,
    CLIENTE
}

data class UsuarioModelo(
    val uid: String = "",
    val nombre: String = "",
    val email: String = "",
    val rol: String = RolUsuario.CLIENTE.name
) {
    fun esAdmin(): Boolean = rol.equals(RolUsuario.ADMIN.name, ignoreCase = true)
    fun esTrabajador(): Boolean = rol.equals(RolUsuario.TRABAJADOR.name, ignoreCase = true)
    fun esCliente(): Boolean = rol.equals(RolUsuario.CLIENTE.name, ignoreCase = true)

    fun toMap(): Map<String, Any?> = mapOf(
        "uid" to uid,
        "nombre" to nombre,
        "email" to email,
        "rol" to rol
    )
}

