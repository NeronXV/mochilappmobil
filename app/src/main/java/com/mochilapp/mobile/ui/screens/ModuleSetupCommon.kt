package com.mochilapp.mobile.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Paleta ámbar de "falta configurar", compartida por los módulos operativos.
private val SetupBg = Color(0xFFFDEBD0)
private val SetupBorder = Color(0xFFF5CBA7)
private val SetupAccent = Color(0xFFD68910)
private val SetupTitle = Color(0xFF9C640C)
private val SetupBody = Color(0xFFB9770E)

/**
 * Aviso de "esto no está configurado" para los módulos de empresa.
 *
 * Existe para no inventar datos de operación: antes, un tour sin horarios
 * mostraba tres salidas de mentira y una van sin asientos mostraba 14, así que
 * el viajero podía reservar contra cupos que el negocio nunca definió. Cuando
 * falta el dato, el módulo lo pide en vez de suponerlo.
 */
@Composable
fun ModuleSetupNotice(
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SetupBg,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, SetupBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Tune, contentDescription = null, tint = SetupAccent)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, fontWeight = FontWeight.Black, fontSize = 13.sp, color = SetupTitle)
                    Text(message, fontSize = 11.sp, color = SetupBody)
                }
            }
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SetupAccent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(actionLabel, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * Captura del aforo de una unidad (embarcación, van, grupo de tour).
 * `occupied` solo sirve para advertir si el nuevo aforo deja reservas fuera.
 */
@Composable
fun CapacityDialog(
    title: String,
    question: String,
    fieldLabel: String,
    initial: Int,
    occupied: Int = 0,
    onSave: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember { mutableStateOf(if (initial > 0) initial.toString() else "") }
    val parsed = input.toIntOrNull() ?: 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Black) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(question, fontSize = 13.sp)
                OutlinedTextField(
                    value = input,
                    onValueChange = { v -> if (v.all { it.isDigit() } && v.length <= 3) input = v },
                    label = { Text(fieldLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (occupied > 0 && parsed in 1 until occupied) {
                    Text(
                        "Ojo: ya tienes $occupied lugar(es) reservados en la selección actual.",
                        fontSize = 11.sp,
                        color = Color(0xFFC0392B)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (parsed > 0) onSave(parsed); onDismiss() },
                enabled = parsed > 0
            ) { Text("Guardar", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

/**
 * Alta y baja de horarios de salida sin salir del módulo. Los horarios se
 * guardan ordenados y sin repetir, en formato HH:MM de 24 h.
 */
@Composable
fun DepartureTimesDialog(
    initial: List<String>,
    onSave: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var times by remember { mutableStateOf(initial.sorted()) }
    var nuevo by remember { mutableStateOf("") }
    val normalizado = normalizarHora(nuevo)
    val puedeAgregar = normalizado != null && normalizado !in times

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Horarios de salida", fontWeight = FontWeight.Black) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Cada horario es una salida con su propio cupo. Sin horarios " +
                        "el módulo no puede repartir las reservas.",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
                if (times.isEmpty()) {
                    Text("Todavía no hay horarios.", fontSize = 13.sp, color = Color.Gray)
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(times) { hora ->
                            Surface(
                                color = Color(0xFFEAF2F8),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(hora, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    TextButton(
                                        onClick = { times = times - hora },
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Quitar $hora",
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = nuevo,
                        onValueChange = { if (it.length <= 5) nuevo = it },
                        label = { Text("Nuevo horario (HH:MM)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            normalizado?.let { times = (times + it).sorted() }
                            nuevo = ""
                        },
                        enabled = puedeAgregar,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Agregar horario")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(times); onDismiss() },
                enabled = times.isNotEmpty()
            ) { Text("Guardar", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

// "9:5" → "09:05"; devuelve null si no es una hora válida de 24 h.
private fun normalizarHora(entrada: String): String? {
    val limpio = entrada.trim()
    val partes = when {
        ":" in limpio -> limpio.split(":")
        limpio.length == 4 && limpio.all { it.isDigit() } ->
            listOf(limpio.substring(0, 2), limpio.substring(2))
        else -> return null
    }
    if (partes.size != 2) return null
    val horas = partes[0].toIntOrNull() ?: return null
    val minutos = partes[1].toIntOrNull() ?: return null
    if (horas !in 0..23 || minutos !in 0..59) return null
    return "%02d:%02d".format(horas, minutos)
}
