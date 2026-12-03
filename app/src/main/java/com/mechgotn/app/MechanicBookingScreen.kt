package com.mechgotn.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun MechanicBookingScreen(
    ownerUid: String,
    onBack: () -> Unit
) {
    val db = remember { FirebaseFirestore.getInstance() }
    val scope = rememberCoroutineScope()

    var vehicleType by remember { mutableStateOf("Bike") }
    var serviceMode by remember { mutableStateOf("At my location") }
    var brand by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var serviceType by remember { mutableStateOf("General Repair") }
    var problem by remember { mutableStateOf("") }
    var customerName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var bookingDate by remember { mutableStateOf("") }
    var bookingTime by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var confirmed by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    val serviceOptions = when (vehicleType) {
        "Car" -> listOf("General Repair", "Engine Problem", "Brake Repair", "Battery Problem", "AC Repair", "Tyre Problem", "Other")
        "EV" -> listOf("General Repair", "Battery Problem", "Motor Problem", "Charging Problem", "Brake Repair", "Other")
        else -> listOf("General Repair", "Engine Problem", "Brake Repair", "Battery Problem", "Tyre Problem", "Other")
    }

    Column(
        modifier = Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        TextButton(onClick = onBack) { Text("← Back to Home") }
        Text("🔧 Find a Mechanic", fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("Book a nearby mechanic or request help at your location.", color = Color.Gray)
        Spacer(Modifier.height(20.dp))

        Text("1. Vehicle Type", fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Bike", "Car", "EV").forEach { option ->
                FilterChip(
                    selected = vehicleType == option,
                    onClick = {
                        vehicleType = option
                        serviceType = "General Repair"
                    },
                    label = { Text(option) }
                )
            }
        }

        Text("2. Where do you need the mechanic?", fontWeight = FontWeight.Bold)
        listOf("At my location", "Workshop").forEach { option ->
            Row {
                RadioButton(selected = serviceMode == option, onClick = { serviceMode = option })
                Text(option, modifier = Modifier.padding(top = 12.dp))
            }
        }

        HorizontalDivider()
        Spacer(Modifier.height(12.dp))
        Text("3. Vehicle Details", fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = brand, onValueChange = { brand = it },
            label = { Text("Vehicle Brand") }, modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = model, onValueChange = { model = it },
            label = { Text("Vehicle Model") }, modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))
        Text("4. What service do you need?", fontWeight = FontWeight.Bold)
        serviceOptions.forEach { option ->
            Row {
                RadioButton(selected = serviceType == option, onClick = { serviceType = option })
                Text(option, modifier = Modifier.padding(top = 12.dp))
            }
        }
        OutlinedTextField(
            value = problem, onValueChange = { problem = it },
            label = { Text("Describe the problem (optional)") },
            modifier = Modifier.fillMaxWidth(), minLines = 2
        )

        Spacer(Modifier.height(12.dp))
        Text("5. Customer Details", fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = customerName, onValueChange = { customerName = it },
            label = { Text("Customer Name") }, modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = phone, onValueChange = { phone = it.filter(Char::isDigit).take(10) },
            label = { Text("10-digit Mobile Number") }, modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = address, onValueChange = { address = it },
            label = { Text(if (serviceMode == "At my location") "Your Location / Address" else "Preferred Workshop Area") },
            modifier = Modifier.fillMaxWidth(), minLines = 2
        )

        Spacer(Modifier.height(12.dp))
        Text("6. Preferred Schedule", fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = bookingDate, onValueChange = { bookingDate = it },
            label = { Text("Date (DD/MM/YYYY)") }, modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = bookingTime, onValueChange = { bookingTime = it },
            label = { Text("Preferred Time") }, modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                scope.launch {
                    saving = true
                    errorMessage = ""
                    try {
                        db.collection("bookings").add(
                            mapOf(
                                "ownerUid" to ownerUid,
                                "serviceCategory" to "Mechanic",
                                "vehicleType" to vehicleType,
                                "serviceMode" to serviceMode,
                                "brand" to brand,
                                "model" to model,
                                "serviceType" to serviceType,
                                "problemDescription" to problem,
                                "customerName" to customerName,
                                "phone" to phone,
                                "address" to address,
                                "bookingDate" to bookingDate,
                                "bookingTime" to bookingTime,
                                "status" to "Pending",
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                        confirmed = true
                    } catch (e: Exception) {
                        errorMessage = e.localizedMessage ?: "Unable to save booking. Please try again."
                    } finally {
                        saving = false
                    }
                }
            },
            enabled = !saving && !confirmed && brand.isNotBlank() &&
                model.isNotBlank() && customerName.isNotBlank() &&
                phone.length == 10 && address.isNotBlank() &&
                bookingDate.isNotBlank() && bookingTime.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (saving) "SAVING BOOKING..." else "BOOK MECHANIC")
        }

        if (errorMessage.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(errorMessage, color = MaterialTheme.colorScheme.error)
        }
        if (confirmed) {
            Spacer(Modifier.height(16.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFE5F5E9))) {
                Column(Modifier.padding(16.dp)) {
                    Text("Mechanic request saved successfully!", fontWeight = FontWeight.Bold, color = Color(0xFF167A35))
                    Text("Vehicle: $vehicleType - $brand $model")
                    Text("Service: $serviceType")
                    Text("Status: Pending")
                    Text("Your request is saved to your MECHGO TN account.")
                }
            }
        }
        Spacer(Modifier.height(30.dp))
    }
}
