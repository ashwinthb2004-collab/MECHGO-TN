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
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun MechanicDashboardScreen(
    mechanicUid: String,
    workshopName: String,
    onBack: () -> Unit
) {
    val db = remember { FirebaseFirestore.getInstance() }
    val scope = rememberCoroutineScope()
    var bookings by remember { mutableStateOf<List<DocumentSnapshot>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var workingId by remember { mutableStateOf("") }
    var quoteAmounts by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var quoteNotes by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    DisposableEffect(mechanicUid) {
        val listener = db.collection("bookings")
            .whereEqualTo("serviceCategory", "Mechanic")
            .addSnapshotListener { snapshot, exception ->
                if (exception != null) {
                    error = exception.localizedMessage ?: "Could not load mechanic requests."
                    loading = false
                } else {
                    error = ""
                    bookings = snapshot?.documents ?: emptyList()
                    loading = false
                }
            }
        onDispose { listener.remove() }
    }

    val visibleBookings = bookings.filter { booking ->
        val status = booking.getString("status") ?: "Pending"
        val assignedMechanic = booking.getString("mechanicUid")
        val rejectedBy = (booking.get("rejectedBy") as? List<*>)?.contains(mechanicUid) == true
        (status == "Pending" && assignedMechanic.isNullOrBlank() && !rejectedBy) ||
            (assignedMechanic == mechanicUid && status in listOf("Accepted", "In Progress", "Completed"))
    }

    Column(
        modifier = Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp)
    ) {
        Text("MECHGO TN", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Color(0xFF123B70))
        Text("Mechanic Partner Dashboard", color = Color.Gray)
        if (workshopName.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(workshopName, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(20.dp))
        Text("Available & Assigned Jobs", fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))

        if (loading) {
            CircularProgressIndicator()
        } else if (error.isNotBlank()) {
            Text(error, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = onBack) { Text("Back") }
        } else if (visibleBookings.isEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(22.dp)) {
                    Text("No mechanic jobs right now", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("New customer mechanic requests will appear here.", color = Color.Gray)
                }
            }
        } else {
            visibleBookings.forEach { booking ->
                val status = booking.getString("status") ?: "Pending"
                val quoteStatus = booking.getString("quoteStatus") ?: ""
                val vehicleType = booking.getString("vehicleType") ?: "Vehicle"
                val brand = booking.getString("brand") ?: ""
                val model = booking.getString("model") ?: ""
                val serviceType = booking.getString("serviceType") ?: "General Repair"
                val customer = booking.getString("customerName") ?: ""
                val phone = booking.getString("phone") ?: ""
                val address = booking.getString("address") ?: ""
                val date = booking.getString("bookingDate") ?: ""
                val time = booking.getString("bookingTime") ?: ""
                val problem = booking.getString("problemDescription") ?: ""

                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF7F9FC))
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("$vehicleType • $brand $model", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text("Service: $serviceType")
                        if (problem.isNotBlank()) Text("Problem: $problem")
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        Text("Customer: $customer")
                        Text("Mobile: $phone")
                        Text("Address: $address")
                        Text("Schedule: $date at $time")
                        Spacer(Modifier.height(10.dp))
                        Text("Status: $status", fontWeight = FontWeight.Bold, color = Color(0xFF123B70))
                        if (quoteStatus.isNotBlank()) {
                            Text("Quotation: $quoteStatus", fontWeight = FontWeight.SemiBold)
                            booking.getLong("quoteAmount")?.let { Text("Submitted amount: ₹$it") }
                        }

                        if (status == "Accepted" && quoteStatus.isBlank()) {
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = quoteAmounts[booking.id] ?: "",
                                onValueChange = { value -> quoteAmounts = quoteAmounts + (booking.id to value.filter(Char::isDigit).take(7)) },
                                label = { Text("Quotation amount (₹)") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = quoteNotes[booking.id] ?: "",
                                onValueChange = { value -> quoteNotes = quoteNotes + (booking.id to value.take(300)) },
                                label = { Text("Work details / parts included") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2
                            )
                            Button(
                                onClick = {
                                    val amount = quoteAmounts[booking.id]?.toLongOrNull()
                                    if (amount == null || amount <= 0L) {
                                        message = "Enter a valid quotation amount."
                                    } else {
                                        workingId = booking.id
                                        message = ""
                                        scope.launch {
                                            try {
                                                val ref = db.collection("bookings").document(booking.id)
                                                db.runTransaction { transaction ->
                                                    val latest = transaction.get(ref)
                                                    if (latest.getString("mechanicUid") == mechanicUid &&
                                                        latest.getString("status") == "Accepted" &&
                                                        latest.getString("quoteStatus").isNullOrBlank()
                                                    ) {
                                                        transaction.update(ref, "quoteAmount", amount)
                                                        transaction.update(ref, "quoteNote", quoteNotes[booking.id].orEmpty())
                                                        transaction.update(ref, "quoteStatus", "Pending")
                                                        transaction.update(ref, "quoteSubmittedAt", FieldValue.serverTimestamp())
                                                        true
                                                    } else false
                                                }.await().also { submitted ->
                                                    message = if (submitted) "Quotation sent to customer." else "This booking has changed. Refresh and try again."
                                                }
                                            } catch (e: Exception) {
                                                message = e.localizedMessage ?: "Could not submit quotation."
                                            } finally {
                                                workingId = ""
                                            }
                                        }
                                    }
                                },
                                enabled = workingId.isBlank()
                            ) { Text(if (workingId == booking.id) "SENDING..." else "SEND QUOTATION") }
                        } else if (status == "Accepted" && quoteStatus == "Pending") {
                            Text("Waiting for customer to approve the quotation.", color = Color(0xFF9A6500))
                        } else if (status == "Accepted" && quoteStatus == "Rejected") {
                            Text("Customer rejected the quotation. Contact the customer before proceeding.")
                        }

                        if (status == "Pending") {
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        workingId = booking.id
                                        message = ""
                                        scope.launch {
                                            try {
                                                val ref = db.collection("bookings").document(booking.id)
                                                val accepted = db.runTransaction { transaction ->
                                                    val latest = transaction.get(ref)
                                                    if ((latest.getString("status") ?: "Pending") == "Pending" &&
                                                        latest.getString("mechanicUid").isNullOrBlank()
                                                    ) {
                                                        transaction.update(ref, "status", "Accepted")
                                                        transaction.update(ref, "mechanicUid", mechanicUid)
                                                        transaction.update(ref, "mechanicName", workshopName)
                                                        true
                                                    } else {
                                                        false
                                                    }
                                                }.await()
                                                message = if (accepted) "Job accepted successfully." else "This job was already taken."
                                            } catch (e: Exception) {
                                                message = e.localizedMessage ?: "Could not accept this job."
                                            } finally {
                                                workingId = ""
                                            }
                                        }
                                    },
                                    enabled = workingId.isBlank()
                                ) {
                                    Text(if (workingId == booking.id) "PLEASE WAIT" else "ACCEPT JOB")
                                }
                                OutlinedButton(
                                    onClick = {
                                        workingId = booking.id
                                        message = ""
                                        scope.launch {
                                            try {
                                                db.collection("bookings").document(booking.id)
                                                    .update("rejectedBy", FieldValue.arrayUnion(mechanicUid))
                                                    .await()
                                                message = "Job hidden from your dashboard."
                                            } catch (e: Exception) {
                                                message = e.localizedMessage ?: "Could not reject this job."
                                            } finally {
                                                workingId = ""
                                            }
                                        }
                                    },
                                    enabled = workingId.isBlank()
                                ) {
                                    Text("REJECT")
                                }
                            }
                        } else if ((status == "Accepted" && quoteStatus == "Approved") || status == "In Progress") {
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    workingId = booking.id
                                    message = ""
                                    val nextStatus = if (status == "Accepted") "In Progress" else "Completed"
                                    scope.launch {
                                        try {
                                            db.collection("bookings").document(booking.id)
                                                .update("status", nextStatus)
                                                .await()
                                            message = "Job status updated to $nextStatus."
                                        } catch (e: Exception) {
                                            message = e.localizedMessage ?: "Could not update job status."
                                        } finally {
                                            workingId = ""
                                        }
                                    }
                                },
                                enabled = workingId.isBlank()
                            ) {
                                Text(if (status == "Accepted") "START JOB" else "MARK COMPLETED")
                            }
                        }
                    }
                }
            }
        }

        if (message.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(message, color = Color(0xFF167A35), fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(24.dp))
    }
}
