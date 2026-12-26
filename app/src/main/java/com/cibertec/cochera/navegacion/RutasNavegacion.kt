package com.cibertec.cochera.navegacion

sealed class RutasNavegacion(val ruta: String) {
    object Splash : RutasNavegacion("splash")
    object Login : RutasNavegacion("login")
    object Registro : RutasNavegacion("registro")
    object Inicio : RutasNavegacion("inicio")
    object ListaVehiculos : RutasNavegacion("lista_vehiculos")
    object CalendarioVehiculo : RutasNavegacion("calendario_vehiculo/{vehiculoId}") {
        fun crearRuta(vehiculoId: String) = "calendario_vehiculo/$vehiculoId"
    }
    object FormularioVehiculo : RutasNavegacion("formulario_vehiculo")
    object EditarVehiculo : RutasNavegacion("editar_vehiculo/{vehiculoId}") {
        fun crearRuta(vehiculoId: String) = "editar_vehiculo/$vehiculoId"
    }
    object ContabilidadLista : RutasNavegacion("contabilidad_lista")
    object ContabilidadVehiculo : RutasNavegacion("contabilidad_vehiculo/{vehiculoId}") {
        fun crearRuta(vehiculoId: String) = "contabilidad_vehiculo/$vehiculoId"
    }
    object Tarifas : RutasNavegacion("tarifas")
}
