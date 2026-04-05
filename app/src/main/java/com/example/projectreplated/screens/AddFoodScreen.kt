package com.example.projectreplated.screens

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavHostController
import com.example.projectreplated.model.FoodPost
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddFoodScreen(navController: NavHostController) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var latitude by remember { mutableDoubleStateOf(0.0) }
    var longitude by remember { mutableDoubleStateOf(0.0) }
    var isLocationDetected by remember { mutableStateOf(false) }
    var expiryTime by remember { mutableLongStateOf(0L) }
    var isLoading by remember { mutableStateOf(false) }
    var isLocating by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    
    val calendar = remember { Calendar.getInstance() }
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()) }

    val requestPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            isLocating = true
            getCurrentLocation(context, fusedLocationClient, onLocationFetched = { lat, lon, addr ->
                latitude = lat
                longitude = lon
                location = addr
                isLocationDetected = true
                isLocating = false
            }, onError = {
                isLocating = false
                Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            })
        } else {
            isLocating = false
            Toast.makeText(context, "Location permission required", Toast.LENGTH_SHORT).show()
        }
    }

    val datePickerDialog = DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            calendar.set(Calendar.YEAR, year)
            calendar.set(Calendar.MONTH, month)
            calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)
            
            TimePickerDialog(
                context,
                { _, hourOfDay, minute ->
                    calendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
                    calendar.set(Calendar.MINUTE, minute)
                    expiryTime = calendar.timeInMillis
                },
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                false
            ).show()
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Post New Food") },
                navigationIcon = {
                    IconButton(onClick = { navController.navigateUp() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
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
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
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

            OutlinedTextField(
                value = quantity,
                onValueChange = { quantity = it },
                label = { Text("Quantity (e.g., 5 meals, 2kg)") },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading
            )

            OutlinedTextField(
                value = location,
                onValueChange = { 
                    location = it
                    isLocationDetected = false 
                },
                label = { Text("Pickup Location") },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading
            )
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                            isLocating = true
                            getCurrentLocation(context, fusedLocationClient, onLocationFetched = { lat, lon, addr ->
                                latitude = lat
                                longitude = lon
                                location = addr
                                isLocationDetected = true
                                isLocating = false
                            }, onError = {
                                isLocating = false
                                Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
                            })
                        } else {
                            requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                        }
                    },
                    enabled = !isLoading && !isLocating,
                    modifier = Modifier.weight(1f)
                ) {
                    if (isLocating) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.LocationOn, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Use Current Location")
                    }
                }
                
                if (isLocationDetected) {
                    Text(
                        " Detected ✓",
                        color = Color(0xFF4CAF50),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
            
            OutlinedCard(
                onClick = { if (!isLoading) datePickerDialog.show() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (expiryTime == 0L) "Select Expiry Date & Time" 
                               else "Expires: ${dateFormatter.format(Date(expiryTime))}",
                        modifier = Modifier.weight(1f)
                    )
                    Text("Select", color = MaterialTheme.colorScheme.primary)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (isLoading) {
                CircularProgressIndicator()
            } else {
                Button(
                    onClick = {
                        if (title.isBlank() || description.isBlank() || quantity.isBlank() || location.isBlank() || expiryTime == 0L) {
                            Toast.makeText(context, "Please fill all fields and select expiry time", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        val currentUser = auth.currentUser
                        if (currentUser == null) {
                            Toast.makeText(context, "User not authenticated", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        isLoading = true
                        
                        val foodPost = FoodPost(
                            title = title,
                            description = description,
                            quantity = quantity,
                            location = location,
                            providerId = currentUser.uid,
                            providerEmail = currentUser.email ?: "",
                            status = "available",
                            claimedBy = "",
                            timestamp = System.currentTimeMillis(),
                            expiryTime = expiryTime,
                            latitude = latitude,
                            longitude = longitude
                        )

                        db.collection("food_posts")
                            .add(foodPost)
                            .addOnSuccessListener {
                                isLoading = false
                                Toast.makeText(context, "Food posted successfully", Toast.LENGTH_SHORT).show()
                                navController.navigateUp()
                            }
                            .addOnFailureListener { e ->
                                isLoading = false
                                Toast.makeText(context, "Failed to post: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Post Food")
                }
            }
        }
    }
}

private fun getCurrentLocation(
    context: Context,
    fusedLocationClient: FusedLocationProviderClient,
    onLocationFetched: (Double, Double, String) -> Unit,
    onError: (String) -> Unit
) {
    try {
        fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
            if (loc != null) {
                val geocoder = Geocoder(context, Locale.getDefault())
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocation(loc.latitude, loc.longitude, 1)
                val addressString = if (!addresses.isNullOrEmpty()) {
                    addresses[0].getAddressLine(0)
                } else {
                    "Lat: ${loc.latitude}, Lon: ${loc.longitude}"
                }
                onLocationFetched(loc.latitude, loc.longitude, addressString)
            } else {
                onError("Unable to get location. Make sure GPS is on.")
            }
        }.addOnFailureListener {
            onError("Location Error: ${it.message}")
        }
    } catch (e: SecurityException) {
        onError("Permission Denied")
    }
}
