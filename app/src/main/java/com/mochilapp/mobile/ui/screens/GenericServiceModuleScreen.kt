package com.mochilapp.mobile.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochilapp.mobile.data.holdsSeats
import com.mochilapp.mobile.data.vendeUnidadCompleta
import com.mochilapp.mobile.ui.viewmodels.CompanyViewModel
import java.text.SimpleDateFormat
import java.util.*

private val GenericAccent = Color(0xFF0EA5E9) // sky-500

/**
 * Panel para servicios de categoría OTHER ("Experiencia").
 *
 * Antes era la única categoría sin módulo: quien publicaba una experiencia veía
 * el dashboard general y nada más. Este panel no inventa una operación que no
 * conocemos —no hay asientos, habitaciones ni comandas que suponer— y se limita
 * a lo que toda reserva tiene: quién viene, cuántos son, qué pagaron y en qué
 * estado está.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GenericServiceModuleScreen(
    viewModel: CompanyViewModel,
    onBack: () -> Unit
) {
    val services by viewModel.myServices.collectAsState()
    val bookings by viewModel.myBookings.collectAsState()

    val otherServices = remember(services) {
        services.filter { it.type == "OTHER" && it.isVisible }
    }

    val sdf = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }
    var selectedServiceId by remember { mutableStateOf("") }
    var selectedDate by remember { mutableStateOf(sdf.format(Date())) }
    var showDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(otherServices) {
        if (otherServices.isNotEmpty() && otherServices.none { it.id == selectedServiceId }) {
            selectedServiceId = otherServices.first().id
        }
    }
    val selectedService = otherServices.find { it.id == selectedServiceId }
    val esPrivado = selectedService?.vendeUnidadCompleta == true

    // holdsSeats: mismo hold de 30 min que el resto de los módulos
    val dayBookings = remember(bookings, selectedServiceId, selectedDate) {
        bookings.filter {
            it.serviceId == selectedServiceId && it.date == selectedDate && it.holdsSeats()
        }.sortedBy { it.departureTime }
    }
    val personas = dayBookings.sumOf { maxOf(it.personas, it.slots) }
    val dayRevenue = dayBookings.sumOf { it.totalPrice }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Mis Experiencias", fontWeight = FontWeight.Black, fontSize = 18.sp)
                        Text(
                            "Reservas del día y personas esperadas",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { padding ->
        if (otherServices.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding).padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(64.dp), tint = GenericAccent)
                    Spacer(Modifier.height(16.dp))
                    Text("Sin experiencias registradas", fontWeight = FontWeight.Black, fontSize = 16.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Este módulo requiere al menos un servicio registrado con la categoría Experiencia.",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                }
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (otherServices.size > 1) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(otherServices) { service ->
                            FilterChip(
                                selected = selectedServiceId == service.id,
                                onClick = { selectedServiceId = service.id },
                                label = { Text(service.name, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                                leadingIcon = {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                                },
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = GenericAccent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Día de Operación", fontWeight = FontWeight.Black, fontSize = 13.sp)
                        }
                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Event, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(selectedDate, fontWeight = FontWeight.Bold)
                        }

                        val today = sdf.format(Date())
                        val upcomingDates = bookings
                            .filter { it.serviceId == selectedServiceId && it.holdsSeats() && it.date >= today }
                            .groupBy { it.date }
                            .toSortedMap()
                            .entries.take(14)
                        if (upcomingDates.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(upcomingDates.toList()) { (date, dateBookings) ->
                                    FilterChip(
                                        selected = selectedDate == date,
                                        onClick = { selectedDate = date },
                                        label = {
                                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                                Text(if (date == today) "Hoy" else date.substring(5), fontSize = 12.sp, fontWeight = FontWeight.Black)
                                                Text("${dateBookings.sumOf { it.slots }} pers.", fontSize = 10.sp)
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GenericKpiCard(Modifier.weight(1f), "RESERVAS", dayBookings.size.toString())
                    GenericKpiCard(Modifier.weight(1f), "PERSONAS", personas.toString())
                    GenericKpiCard(Modifier.weight(1.4f), "INGRESOS", formatMxn(dayRevenue))
                }
            }

            if (esPrivado) {
                item {
                    Text(
                        "Esta experiencia se vende completa a un solo grupo.",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Groups, contentDescription = null, tint = GenericAccent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Quiénes vienen (${dayBookings.size})", fontWeight = FontWeight.Black, fontSize = 13.sp)
                }
            }

            if (dayBookings.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Sin reservas para esta fecha.",
                            modifier = Modifier.padding(24.dp).fillMaxWidth(),
                            fontSize = 12.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(dayBookings) { booking ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                            if (booking.departureTime.isNotEmpty()) {
                                Text(
                                    booking.departureTime,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    color = GenericAccent,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                            DeparturePassengerRow(booking, "persona(s)")
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = runCatching { sdf.parse(selectedDate)?.time }.getOrNull()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        // DatePicker entrega millis en UTC: formatear en UTC para no desfasar el día
                        val utcSdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).apply {
                            timeZone = TimeZone.getTimeZone("UTC")
                        }
                        selectedDate = utcSdf.format(Date(millis))
                    }
                    showDatePicker = false
                }) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun GenericKpiCard(modifier: Modifier, label: String, value: String) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, fontSize = 8.sp, fontWeight = FontWeight.Black, color = Color.Gray, letterSpacing = 1.sp)
            Spacer(Modifier.height(4.dp))
            Text(value, fontWeight = FontWeight.Black, fontSize = 18.sp, maxLines = 1)
        }
    }
}
