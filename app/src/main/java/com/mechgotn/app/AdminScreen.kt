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

@Composable
fun AdminScreen(onBack: () -> Unit) {
    val db = remember { FirebaseFirestore.getInstance() }
    var bookings by remember { mutableStateOf<List<CloudBooking>>(emptyList()) }
    var mechanics by remember { mutableStateOf<List<DocumentSnapshot>>(emptyList()) }
    var error by remember { mutableStateOf("") }
    var workingUid by remember { mutableStateOf("") }

    DisposableEffect(db) {
        val bookingListener = db.collection("bookings").addSnapshotListener { snapshot, exception ->
            if (exception != null) {
                error = exception.localizedMessage ?: "Could not load bookings."
            } else {
                error = ""
                bookings = snapshot?.documents?.mapNotNull { it.toCloudBooking() } ?: emptyList()
            }
        }
        val mechanicListener = db.collection("users")
            .whereEqualTo("role", "mechanic")
            .addSnapshotListener { snapshot, exception ->
                if (exception != null) {
                    error = exception.localizedMessage ?: "Could not load mechanic applications."
                } else {
                    mechanics = snapshot?.documents ?: emptyList()
                }
            }
        onDispose {
            bookingListener.remove()
            mechanicListener.remove()
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        TextButton(onClick = onBack) { Text("← Back") }
        Text("Admin dashboard", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))

        Text("Mechanic applications", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (mechanics.isEmpty()) {
            Text("No mechanic accounts yet.", modifier = Modifier.padding(top = 8.dp))
        }
        mechanics.forEach { mechanic ->
            val verified = mechanic.getBoolean("verified") == true
            Card(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Text(mechanic.getString("workshopName") ?: mechanic.getString("name") ?: "Workshop", fontWeight = FontWeight.Bold)
                    Text(mechanic.getString("email") ?: "")
                    Text(mechanic.getString("phone") ?: "")
                    Text(mechanic.getString("address") ?: "")
                    Spacer(Modifier.height(8.dp))
                    if (verified) {
                        Text("Approved", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    } else {
                        Button(
                            enabled = workingUid.isBlank(),
                            onClick = {
                                workingUid = mechanic.id
                                db.collection("users").document(mechanic.id)
                                    .update("verified", true)
                                    .addOnCompleteListener { result ->
                                        workingUid = ""
                                        if (!result.isSuccessful) {
                                            error = result.exception?.localizedMessage ?: "Could not approve this mechanic."
                                        }
                                    }
                            }
                        ) {
                            Text(if (workingUid == mechanic.id) "APPROVING..." else "APPROVE MECHANIC")
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        Text("Bookings · ${bookings.size}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (error.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(error, color = MaterialTheme.colorScheme.error)
        }
        if (bookings.isEmpty()) {
            Text("No bookings available yet.", modifier = Modifier.padding(top = 8.dp))
        }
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
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            db.collection("bookings").document(booking.id).update("status", "Accepted")
                        }) { Text("Accept") }
                        OutlinedButton(onClick = {
                            db.collection("bookings").document(booking.id).update("status", "Completed")
                        }) { Text("Complete") }
                    }
                }
            }
        }
    }
}
