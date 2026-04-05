package com.example.projectreplated.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun LoginScreen(navController: NavHostController, auth: FirebaseAuth = FirebaseAuth.getInstance()) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    val db = FirebaseFirestore.getInstance()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isLoading
        )
        Spacer(modifier = Modifier.height(8.dp))
        TextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            enabled = !isLoading
        )
        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
            CircularProgressIndicator()
        } else {
            Button(
                onClick = {
                    if (email.isBlank() || password.isBlank()) {
                        errorMessage = "Please fill all fields"
                        return@Button
                    }
                    
                    isLoading = true
                    errorMessage = ""
                    
                    auth.signInWithEmailAndPassword(email, password)
                        .addOnCompleteListener { task ->
                            if (task.isSuccessful) {
                                val uid = auth.currentUser?.uid
                                if (uid != null) {
                                    // Fetch role from Firestore
                                    db.collection("users").document(uid).get()
                                        .addOnSuccessListener { document ->
                                            val role = document.getString("role")
                                            isLoading = false
                                            
                                            when (role) {
                                                "provider" -> {
                                                    navController.navigate("provider_main") {
                                                        popUpTo("login") { inclusive = true }
                                                    }
                                                }
                                                "volunteer" -> {
                                                    navController.navigate("volunteer_main") {
                                                        popUpTo("login") { inclusive = true }
                                                    }
                                                }
                                                "ngo" -> {
                                                    navController.navigate("ngo_main") {
                                                        popUpTo("login") { inclusive = true }
                                                    }
                                                }
                                                else -> {
                                                    // Fallback to tabs or error if role is missing
                                                    navController.navigate("tabs") {
                                                        popUpTo("login") { inclusive = true }
                                                    }
                                                }
                                            }
                                        }
                                        .addOnFailureListener { e ->
                                            isLoading = false
                                            errorMessage = "Error fetching role: ${e.message}"
                                        }
                                } else {
                                    isLoading = false
                                }
                            } else {
                                isLoading = false
                                errorMessage = task.exception?.localizedMessage ?: "Login failed"
                            }
                        }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Login")
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = "Don't have an account? Register",
            modifier = Modifier.clickable(enabled = !isLoading) {
                navController.navigate("register_screen")
            },
            color = MaterialTheme.colorScheme.primary
        )

        if (errorMessage.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(errorMessage, color = MaterialTheme.colorScheme.error)
        }
    }
}
