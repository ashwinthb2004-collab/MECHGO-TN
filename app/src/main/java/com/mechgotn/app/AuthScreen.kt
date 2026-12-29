package com.mechgotn.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun AuthScreen(onAuthenticated: () -> Unit) {
    val auth = remember { FirebaseAuth.getInstance() }
    val db = remember { FirebaseFirestore.getInstance() }
    var isRegister by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var accountType by remember { mutableStateOf("customer") }
    var workshopName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("MECHGO TN", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color(0xFF123B70))
        Text(if (isRegister) "Create your account" else "Login to your account", color = Color.Gray)
        Spacer(Modifier.height(24.dp))

        if (isRegister) {
            OutlinedTextField(
                value = name, onValueChange = { name = it },
                label = { Text("Full name") }, modifier = Modifier.fillMaxWidth(), singleLine = true
            )
            Spacer(Modifier.height(10.dp))
            Text("Choose account type", fontWeight = FontWeight.SemiBold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = accountType == "customer", onClick = { accountType = "customer" })
                Text("Customer")
                Spacer(Modifier.width(20.dp))
                RadioButton(selected = accountType == "mechanic", onClick = { accountType = "mechanic" })
                Text("Mechanic / Workshop")
            }
            if (accountType == "mechanic") {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = workshopName, onValueChange = { workshopName = it },
                    label = { Text("Workshop name") }, modifier = Modifier.fillMaxWidth(), singleLine = true
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = phone, onValueChange = { phone = it.filter(Char::isDigit).take(10) },
                    label = { Text("Mobile number") }, modifier = Modifier.fillMaxWidth(), singleLine = true
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = address, onValueChange = { address = it },
                    label = { Text("Workshop address") }, modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(10.dp))
        }

        OutlinedTextField(
            value = email, onValueChange = { email = it.trim() },
            label = { Text("Email") }, modifier = Modifier.fillMaxWidth(), singleLine = true
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = password, onValueChange = { password = it },
            label = { Text("Password (minimum 6 characters)") },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
        )
        Spacer(Modifier.height(18.dp))

        Button(
            onClick = {
                error = ""
                val invalidMechanic = isRegister && accountType == "mechanic" &&
                    (workshopName.isBlank() || phone.length != 10 || address.isBlank())
                if (email.isBlank() || password.length < 6 ||
                    (isRegister && name.isBlank()) || invalidMechanic
                ) {
                    error = if (invalidMechanic) {
                        "Enter workshop name, valid 10-digit mobile number and address."
                    } else {
                        "Please enter valid details. Password must have at least 6 characters."
                    }
                } else {
                    busy = true
                    val task = if (isRegister) {
                        auth.createUserWithEmailAndPassword(email, password)
                    } else {
                        auth.signInWithEmailAndPassword(email, password)
                    }
                    task.addOnCompleteListener { result ->
                        if (result.isSuccessful) {
                            val user = auth.currentUser
                            if (isRegister && user != null) {
                                val profile = mutableMapOf<String, Any>(
                                    "name" to name.trim(),
                                    "email" to email,
                                    "role" to accountType,
                                    "createdAt" to System.currentTimeMillis()
                                )
                                if (accountType == "mechanic") {
                                    profile["workshopName"] = workshopName.trim()
                                    profile["phone"] = phone
                                    profile["address"] = address.trim()
                                    profile["verified"] = false
                                }
                                db.collection("users").document(user.uid)
                                    .set(profile)
                                    .addOnCompleteListener { saved ->
                                        busy = false
                                        if (saved.isSuccessful) onAuthenticated()
                                        else {
                                            auth.signOut()
                                            error = saved.exception?.localizedMessage ?: "Could not save profile."
                                        }
                                    }
                            } else {
                                busy = false
                                onAuthenticated()
                            }
                        } else {
                            busy = false
                            error = result.exception?.localizedMessage ?: "Authentication failed."
                        }
                    }
                }
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (busy) "PLEASE WAIT..." else if (isRegister) "CREATE ACCOUNT" else "LOGIN")
        }

        TextButton(
            onClick = {
                isRegister = !isRegister
                error = ""
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isRegister) "Already have an account? Login" else "New user? Create account")
        }
        if (error.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(error, color = MaterialTheme.colorScheme.error)
        }
    }
}
