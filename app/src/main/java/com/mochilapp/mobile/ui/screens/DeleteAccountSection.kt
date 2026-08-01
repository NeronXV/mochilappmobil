package com.mochilapp.mobile.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochilapp.mobile.ui.viewmodels.AuthViewModel

// Palabra que hay que teclear para confirmar: el borrado es irreversible y
// un doble toque accidental no debe poder dispararlo.
private const val PALABRA_CONFIRMACION = "ELIMINAR"

/**
 * Entrada de "Eliminar mi cuenta" para las pantallas de perfil. Google Play
 * exige que el titular pueda borrar su cuenta desde la propia app.
 *
 * El servidor puede negarse (reservas pagadas vigentes); en ese caso el motivo
 * se muestra dentro del diálogo y la cuenta sigue intacta.
 */
@Composable
fun DeleteAccountSection(
    authViewModel: AuthViewModel,
    onAccountDeleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }

    TextButton(
        onClick = { showDialog = true },
        modifier = modifier
    ) {
        Icon(
            Icons.Default.DeleteForever,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = Color.Gray
        )
        Spacer(Modifier.width(6.dp))
        Text("Eliminar mi cuenta", fontSize = 12.sp, color = Color.Gray)
    }

    if (showDialog) {
        DeleteAccountDialog(
            authViewModel = authViewModel,
            onDismiss = { showDialog = false },
            onAccountDeleted = onAccountDeleted
        )
    }
}

@Composable
private fun DeleteAccountDialog(
    authViewModel: AuthViewModel,
    onDismiss: () -> Unit,
    onAccountDeleted: () -> Unit
) {
    val isLoading by authViewModel.isLoading.collectAsState()
    var confirmacion by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val puedeBorrar = confirmacion.trim().uppercase() == PALABRA_CONFIRMACION

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        icon = {
            Icon(
                Icons.Default.DeleteForever,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text("Eliminar mi cuenta", fontWeight = FontWeight.Black) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Se borrarán tu perfil, tus fotos y —si eres negocio— tus " +
                        "servicios, promociones y avisos publicados.",
                    fontSize = 14.sp
                )
                Text(
                    "Tus reservas ya pagadas se conservan como comprobante del " +
                        "negocio, pero sin tu nombre ni tu correo. Esta acción " +
                        "no se puede deshacer.",
                    fontSize = 13.sp,
                    color = Color.Gray
                )
                OutlinedTextField(
                    value = confirmacion,
                    onValueChange = { confirmacion = it; error = null },
                    label = { Text("Escribe $PALABRA_CONFIRMACION para confirmar") },
                    singleLine = true,
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = puedeBorrar && !isLoading,
                onClick = {
                    authViewModel.deleteAccount(
                        onSuccess = { onDismiss(); onAccountDeleted() },
                        onError = { error = it }
                    )
                }
            ) {
                Text(
                    if (isLoading) "Eliminando..." else "Eliminar definitivamente",
                    color = if (puedeBorrar && !isLoading) {
                        MaterialTheme.colorScheme.error
                    } else {
                        Color.Gray
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isLoading) {
                Text("Conservar mi cuenta")
            }
        }
    )
}
