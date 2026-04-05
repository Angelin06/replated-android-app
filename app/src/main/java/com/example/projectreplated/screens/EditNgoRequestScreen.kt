package com.example.projectreplated.screens

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.example.projectreplated.model.NgoRequest
import com.google.firebase.firestore.FirebaseFirestore

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditNgoRequestScreen(navController: NavHostController, requestId: String) {
    var location by remember { mutableStateOf("") }
    var quantityNeeded by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var isFetching by remember { mutableStateOf(true) }

    val context = LocalContext.current
    val db = FirebaseFirestore.getInstance()

    LaunchedEffect(requestId) {
        db.collection("ngo_requests").document(requestId).get()
            .addOnSuccessListener { doc ->
                val request = doc.toObject(NgoRequest::class.java)
                if (request != null) {
                    if (request.status != "open") {
                        Toast.makeText(context, "Only open requests can be edited", Toast.LENGTH_SHORT).show()
                        navController.navigateUp()
                    }
                    location = request.location
                    quantityNeeded = request.quantityNeeded
                    description = request.description
                }
                isFetching = false
            }
            .addOnFailureListener {
                isFetching = false
                Toast.makeText(context, "Error fetching request", Toast.LENGTH_SHORT).show()
                navController.navigateUp()
            }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit NGO Request") },
                navigationIcon = {
                    IconButton(onClick = { navController.navigateUp() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        if (isFetching) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Location") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isLoading
                )

                OutlinedTextField(
                    value = quantityNeeded,
                    onValueChange = { quantityNeeded = it },
                    label = { Text("Quantity Needed") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isLoading
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    enabled = !isLoading
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (isLoading) {
                    CircularProgressIndicator()
                } else {
                    Button(
                        onClick = {
                            if (location.isBlank() || quantityNeeded.isBlank() || description.isBlank()) {
                                Toast.makeText(context, "Please fill all fields", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            isLoading = true
                            
                            val updates = mapOf(
                                "location" to location,
                                "quantityNeeded" to quantityNeeded,
                                "description" to description
                            )

                            db.collection("ngo_requests").document(requestId)
                                .update(updates)
                                .addOnSuccessListener {
                                    isLoading = false
                                    Toast.makeText(context, "Request updated successfully", Toast.LENGTH_SHORT).show()
                                    navController.navigateUp()
                                }
                                .addOnFailureListener { e ->
                                    isLoading = false
                                    Toast.makeText(context, "Update failed: ${e.message}", Toast.LENGTH_SHORT).show()
                                }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Changes")
                    }
                }
            }
        }
    }
}
