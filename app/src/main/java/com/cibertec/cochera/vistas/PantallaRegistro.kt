package com.cibertec.cochera.vistas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.cibertec.cochera.modelo.ResultadoOperacion
import com.cibertec.cochera.vistamodelo.AutenticacionViewModel

@Composable
fun PantallaRegistro(
    authViewModel: AutenticacionViewModel,
    alVolver: () -> Unit,
    alRegistroExitoso: () -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val estadoAuth by authViewModel.estadoUI.collectAsState()

    LaunchedEffect(estadoAuth.sesionActiva) {
        if (estadoAuth.sesionActiva) {
            alRegistroExitoso()
        }
    }

    Scaffold(
        topBar = { TopBarPersonalizada("Crear Cuenta", alVolver = alVolver) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it },
                label = { Text("Nombre Completo") },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Correo Electrónico") },
                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Contraseña") },
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(24.dp))

            val cargando = estadoAuth.resultado is ResultadoOperacion.Cargando
            Button(
                onClick = { authViewModel.registrar(nombre, email, password) },
                enabled = !cargando,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Registrarse", fontWeight = FontWeight.Bold)
            }

            if (estadoAuth.resultado is ResultadoOperacion.Error) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = (estadoAuth.resultado as ResultadoOperacion.Error).mensaje,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }

    OverlayCargandoBloqueante(visible = estadoAuth.resultado is ResultadoOperacion.Cargando)
}

