package com.mechgotn.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun AdminScreen(onBack: () -> Unit) {
    val db = remember { FirebaseFirestore.getInstance() }
    val scope = rememberCoroutineScope()
    var bookings by remember { mutableStateOf<List<CloudBooking>>(emptyList()) }
    var mechanics by remember { mutableStateOf<List<DocumentSnapshot>>(emptyList()) }
    var error by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var workingUid by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        val bookingRegistration = db.collection("bookings").addSnapshotListener { snapshot, exception ->
            if (exception != null) {
                error = exception.localizedMessage ?: "Could not load bookings."
            } else {
                bookings = snapshot?.documents?.mapNotNull { it.toCloudBooking() } ?: emptyList()
            }
        }
        val mechanicRegistration = db.collection("users")
            .whereEqualTo("role", "mechanic")
            .addSnapshotListener { snapshot, exception ->
                if (exception != null) {
                    error = exception.localizedMessage ?: "Could not load mechanic applications."
                } else {
                    mechanics = snapshot?.documents ?: emptyList()
                }
            }
        onDispose {
            bookingRegistration.remove()
            mechanicRegistration.remove()
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        TextButton(onClick = onBack) { Text("← Back") }
        Text("MECHGO TN Admin", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Mechanic verification and booking management")
        if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
        if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary)

        Spacer(Modifier.height(18.dp))
        Text("Mechanic Applications (${mechanics.size})", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (mechanics.isEmpty()) {
            Text("No mechanic applications found.", modifier = Modifier.padding(top = 10.dp))
        }
        mechanics.forEach { mechanic ->
            val uid = mechanic.id
            val verified = mechanic.getBoolean("verified") == true
            Card(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Text(mechanic.getString("workshopName") ?: mechanic.getString("name") ?: "Workshop", fontWeight = FontWeight.Bold)
                    Text("Owner: ${mechanic.getString("name") ?: "Not provided"}")
                    Text("Phone: ${mechanic.getString("phone") ?: "Not provided"}")
                    Text("Address: ${mechanic.getString("address") ?: "Not provided"}")
                    Text(if (verified) "Status: Verified" else "Status: Waiting for verification")
                    if (!verified) {
                        Button(
                            onClick = {
                                workingUid = uid
                                scope.launch {
                                    try {
                                        db.collection("users").document(uid)
                                            .update("verified", true).await()
                                        message = "Mechanic verified successfully."
                                    } catch (e: Exception) {
                                        message = e.localizedMessage ?: "Could not verify mechanic."
                                    } finally {
                                        workingUid = ""
                                    }
                                }
                            },
                            enabled = workingUid.isBlank()
                        ) {
                            Text(if (workingUid == uid) "PLEASE WAIT..." else "VERIFY MECHANIC")
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        Text("All Bookings (${bookings.size})", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (bookings.isEmpty()) Text("No bookings available yet.", modifier = Modifier.padding(top = 10.dp))
        bookings.forEach { booking ->
            Card(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Text("${booking.customerName} • ${booking.status}", fontWeight = FontWeight.Bold)
                    Text("Booking ID: ${booking.id}")
                    Text("Vehicle: ${booking.brand} ${booking.model}")
                    Text("Service: ${booking.serviceType} (${booking.serviceMode})")
                    Text("Phone: ${booking.phone}")
                    Text("Address: ${booking.address}")
                    Text("Date/time: ${booking.bookingDate} • ${booking.bookingTime}")
                    if (booking.quoteAmount != null) {
                        Text("Quotation: ₹${booking.quoteAmount} • ${booking.quoteStatus}")
                    }
                }
            }
        }
    }
}
