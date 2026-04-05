package com.example.projectreplated.screens

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.projectreplated.model.FoodPost
import com.example.projectreplated.model.NgoRequest
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun VolunteerMainScreen(rootNavController: NavHostController) {
    val navController = rememberNavController()
    val items = listOf(
        AppNavigationItem("Home", "volunteer_home", Icons.Default.Home),
        AppNavigationItem("Requests", "ngo_requests", Icons.Default.List),
        AppNavigationItem("Deliveries", "my_deliveries", Icons.Default.ShoppingCart),
        AppNavigationItem("Profile", "volunteer_profile", Icons.Default.Person)
    )

    Scaffold(
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route
                items.forEach { item ->
                    NavigationBarItem(
                        icon = { Icon(item.icon, contentDescription = item.title) },
                        label = { Text(item.title) },
                        selected = currentRoute == item.route,
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = "volunteer_home",
            modifier = Modifier.padding(paddingValues)
        ) {
            composable("volunteer_home") { VolunteerHomeScreen() }
            composable("ngo_requests") { VolunteerNgoRequestsScreen() }
            composable("my_deliveries") { MyDeliveriesScreen() }
            composable("volunteer_profile") { ProfileScreen(rootNavController) }
        }
    }
}

@Composable
fun VolunteerHomeScreen() {
    val db = FirebaseFirestore.getInstance()
    val auth = FirebaseAuth.getInstance()
    val context = LocalContext.current
    val availablePosts = remember { mutableStateListOf<FoodPost>() }
    var isLoading by remember { mutableStateOf(true) }
    val currentTime = System.currentTimeMillis()

    var showRequestDialog by remember { mutableStateOf(false) }
    var selectedPostForClaim by remember { mutableStateOf<FoodPost?>(null) }
    var ngoRequests = remember { mutableStateListOf<NgoRequest>() }
    var isLoadingRequests by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        db.collection("food_posts")
            .whereEqualTo("status", "available")
            .whereGreaterThan("expiryTime", currentTime)
            .addSnapshotListener { snapshot, error ->
                isLoading = false
                if (error != null) return@addSnapshotListener
                if (snapshot != null) {
                    val posts = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(FoodPost::class.java)?.copy(id = doc.id)
                    }.sortedBy { it.expiryTime }
                    availablePosts.clear()
                    availablePosts.addAll(posts)
                }
            }
    }

    if (showRequestDialog && selectedPostForClaim != null) {
        AlertDialog(
            onDismissRequest = { showRequestDialog = false },
            title = { Text("Select NGO Request") },
            text = {
                if (isLoadingRequests) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (ngoRequests.isEmpty()) {
                    Text("No open NGO requests available")
                } else {
                    LazyColumn(Modifier.heightIn(max = 400.dp)) {
                        items(ngoRequests) { request ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable {
                                        val volunteerUid = auth.currentUser?.uid ?: return@clickable
                                        showRequestDialog = false
                                        db.runTransaction { transaction ->
                                            val postRef = db.collection("food_posts").document(selectedPostForClaim!!.id)
                                            val reqRef = db.collection("ngo_requests").document(request.id)
                                            
                                            val postSnap = transaction.get(postRef)
                                            if (postSnap.getString("status") != "available") {
                                                throw Exception("Already claimed")
                                            }
                                            
                                            transaction.update(postRef, mapOf(
                                                "status" to "claimed",
                                                "claimedBy" to volunteerUid,
                                                "linkedRequestId" to request.id
                                            ))
                                            
                                            transaction.update(reqRef, mapOf(
                                                "status" to "in_progress",
                                                "assignedDonationId" to selectedPostForClaim!!.id
                                            ))
                                        }.addOnSuccessListener {
                                            Toast.makeText(context, "Claimed successfully!", Toast.LENGTH_SHORT).show()
                                        }.addOnFailureListener { e ->
                                            Toast.makeText(context, e.message ?: "Claim failed", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                            ) {
                                Column(Modifier.padding(8.dp)) {
                                    Text(request.description, fontWeight = FontWeight.Bold)
                                    Text("Location: ${request.location}", style = MaterialTheme.typography.bodySmall)
                                    Text("Quantity: ${request.quantityNeeded}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRequestDialog = false }) { Text("Cancel") }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Available Food Donations", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (availablePosts.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No available donations nearby")
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(availablePosts, key = { it.id }) { post ->
                    VolunteerPostCard(post, onClaim = {
                        isLoadingRequests = true
                        showRequestDialog = true
                        selectedPostForClaim = post
                        db.collection("ngo_requests")
                            .whereEqualTo("status", "open")
                            .get()
                            .addOnSuccessListener { snapshot ->
                                isLoadingRequests = false
                                if (snapshot.isEmpty) {
                                    Toast.makeText(context, "No open NGO requests available", Toast.LENGTH_SHORT).show()
                                    showRequestDialog = false
                                } else {
                                    val list = snapshot.documents.mapNotNull { it.toObject(NgoRequest::class.java)?.copy(id = it.id) }
                                    ngoRequests.clear()
                                    ngoRequests.addAll(list)
                                }
                            }
                            .addOnFailureListener {
                                isLoadingRequests = false
                                showRequestDialog = false
                                Toast.makeText(context, "Failed to load requests", Toast.LENGTH_SHORT).show()
                            }
                    })
                }
            }
        }
    }
}

@Composable
fun VolunteerPostCard(post: FoodPost, onClaim: () -> Unit) {
    val dateFormatter = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }

    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(post.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                StatusBadge(post.status)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text("Quantity: ${post.quantity}", style = MaterialTheme.typography.bodyMedium)
            Text("Location: ${post.location}", style = MaterialTheme.typography.bodyMedium)
            Text("Expires: ${dateFormatter.format(Date(post.expiryTime))}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Button(
                onClick = onClaim,
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("Accept / Claim")
            }
        }
    }
}

@Composable
fun MyDeliveriesScreen() {
    val db = FirebaseFirestore.getInstance()
    val auth = FirebaseAuth.getInstance()
    val activeDeliveries = remember { mutableStateListOf<FoodPost>() }
    val historyPosts = remember { mutableStateListOf<FoodPost>() }
    var isLoading by remember { mutableStateOf(true) }
    val volunteerUid = auth.currentUser?.uid

    LaunchedEffect(volunteerUid) {
        if (volunteerUid != null) {
            db.collection("food_posts")
                .whereEqualTo("claimedBy", volunteerUid)
                .addSnapshotListener { snapshot, error ->
                    isLoading = false
                    if (error != null || snapshot == null) return@addSnapshotListener
                    
                    val allPosts = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(FoodPost::class.java)?.copy(id = doc.id)
                    }
                    
                    activeDeliveries.clear()
                    activeDeliveries.addAll(allPosts.filter { it.status in listOf("claimed", "in_transit", "delivered") })
                    
                    historyPosts.clear()
                    historyPosts.addAll(allPosts.filter { it.status == "completed" }.sortedByDescending { it.completedAt })
                }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                item { Text("Active Deliveries", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
                if (activeDeliveries.isEmpty()) {
                    item { Text("No active deliveries", modifier = Modifier.padding(vertical = 16.dp)) }
                } else {
                    items(activeDeliveries, key = { it.id }) { post ->
                        DeliveryCard(post, isHistory = false)
                    }
                }
                
                item { Spacer(modifier = Modifier.height(24.dp)) }
                item { Text("History", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
                if (historyPosts.isEmpty()) {
                    item { Text("No completed deliveries", modifier = Modifier.padding(vertical = 16.dp)) }
                } else {
                    items(historyPosts, key = { it.id }) { post ->
                        DeliveryCard(post, isHistory = true)
                    }
                }
            }
        }
    }
}

@Composable
fun DeliveryCard(post: FoodPost, isHistory: Boolean) {
    val db = FirebaseFirestore.getInstance()
    var isUpdating by remember { mutableStateOf(false) }
    var linkedNgoRequest by remember { mutableStateOf<NgoRequest?>(null) }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    LaunchedEffect(post.linkedRequestId) {
        if (post.linkedRequestId.isNotEmpty()) {
            db.collection("ngo_requests").document(post.linkedRequestId)
                .addSnapshotListener { snapshot, _ ->
                    if (snapshot != null) {
                        linkedNgoRequest = snapshot.toObject(NgoRequest::class.java)
                    }
                }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = if (isHistory) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(post.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                StatusBadge(post.status)
            }
            Text("Pickup: ${post.location}", style = MaterialTheme.typography.bodySmall)
            Text("Quantity: ${post.quantity}")
            
            linkedNgoRequest?.let { req ->
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(8.dp)) {
                        Text("Delivered To:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text(req.location, style = MaterialTheme.typography.bodySmall)
                        Text(req.description, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                    }
                }
            }

            if (isHistory && post.completedAt > 0L) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Completed On: ${dateFormat.format(Date(post.completedAt))}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray
                )
            }
            
            if (!isHistory) {
                Spacer(modifier = Modifier.height(12.dp))
                if (post.status == "claimed") {
                    Button(onClick = { 
                        isUpdating = true
                        db.collection("food_posts").document(post.id).update("status", "in_transit")
                    }, enabled = !isUpdating, modifier = Modifier.fillMaxWidth()) {
                        Text("Start Delivery")
                    }
                } else if (post.status == "in_transit") {
                    Button(onClick = {
                        isUpdating = true
                        db.collection("food_posts").document(post.id).update(mapOf(
                            "status" to "delivered",
                            "deliveredAt" to System.currentTimeMillis()
                        ))
                    }, enabled = !isUpdating, modifier = Modifier.fillMaxWidth()) {
                        Text("Mark Delivered")
                    }
                }
            }
        }
    }
}

@Composable
fun VolunteerNgoRequestsScreen() {
    val db = FirebaseFirestore.getInstance()
    val requests = remember { mutableStateListOf<NgoRequest>() }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        db.collection("ngo_requests")
            .whereEqualTo("status", "open")
            .addSnapshotListener { snapshot, _ ->
                isLoading = false
                if (snapshot != null) {
                    requests.clear()
                    requests.addAll(snapshot.toObjects(NgoRequest::class.java))
                }
            }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("NGO Urgent Requests", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        if (isLoading) CircularProgressIndicator()
        else {
            LazyColumn {
                items(requests) { req ->
                    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(req.description, fontWeight = FontWeight.Bold)
                            Text("Location: ${req.location}")
                            Text("Needed: ${req.quantityNeeded}")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatusBadge(status: String) {
    val color = when (status) {
        "available" -> Color(0xFF4CAF50)
        "claimed" -> Color(0xFFFF9800)
        "in_transit" -> Color(0xFF2196F3)
        "delivered" -> Color(0xFF9C27B0)
        "completed" -> Color.Gray
        else -> Color.Black
    }
    Surface(color = color.copy(alpha = 0.1f), shape = MaterialTheme.shapes.small) {
        Text(
            text = status.replace("_", " ").uppercase(),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
    }
}
