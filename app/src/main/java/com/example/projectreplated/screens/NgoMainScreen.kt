package com.example.projectreplated.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.projectreplated.components.StatusBadge
import com.example.projectreplated.model.FoodPost
import com.example.projectreplated.model.NgoRequest
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun NgoMainScreen(rootNavController: NavHostController) {
    val navController = rememberNavController()
    val items = listOf(
        AppNavigationItem("Dashboard", "ngo_dashboard", Icons.Default.DateRange),
        AppNavigationItem("Confirmations", "confirm_received", Icons.Default.CheckCircle),
        AppNavigationItem("Profile", "ngo_profile", Icons.Default.Person)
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
            startDestination = "ngo_dashboard",
            modifier = Modifier.padding(paddingValues)
        ) {
            composable("ngo_dashboard") { NgoDashboardScreen(navController) }
            composable("confirm_received") { NgoConfirmationsScreen() }
            composable("ngo_profile") { ProfileScreen(rootNavController) }
            composable("add_ngo_request") { AddNgoRequestScreen(navController) }
            composable("edit_ngo_request/{requestId}") { backStackEntry ->
                val requestId = backStackEntry.arguments?.getString("requestId") ?: ""
                EditNgoRequestScreen(navController, requestId)
            }
        }
    }
}

@Composable
fun NgoDashboardScreen(navController: NavHostController) {
    val db = FirebaseFirestore.getInstance()
    val auth = FirebaseAuth.getInstance()
    val pendingRequests = remember { mutableStateListOf<NgoRequest>() }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        val uid = auth.currentUser?.uid
        if (uid != null) {
            db.collection("ngo_requests")
                .whereEqualTo("ngoId", uid)
                .whereIn("status", listOf("open", "in_progress"))
                .addSnapshotListener { snapshot, _ ->
                    isLoading = false
                    if (snapshot != null) {
                        val list = snapshot.documents.mapNotNull { it.toObject(NgoRequest::class.java)?.copy(id = it.id) }
                        pendingRequests.clear()
                        pendingRequests.addAll(list.sortedByDescending { it.timestamp })
                    }
                }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("NGO Dashboard", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(24.dp))
        
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            StatCard("Total Posts", "24", Modifier.weight(1f))
            StatCard("Volunteers", "12", Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(16.dp))
        StatCard("Meals Saved", "150+", Modifier.fillMaxWidth())

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = { navController.navigate("add_ngo_request") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Create New Request")
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text("Pending Requests", style = MaterialTheme.typography.titleLarge, modifier = Modifier.align(Alignment.Start))
        
        if (isLoading) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (pendingRequests.isEmpty()) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text("No pending requests", color = Color.Gray)
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(pendingRequests, key = { it.id }) { req ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        elevation = CardDefaults.cardElevation(2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(req.description, fontWeight = FontWeight.Bold)
                                StatusBadge(req.status)
                            }
                            Text("Location: ${req.location}", style = MaterialTheme.typography.bodySmall)
                            Text("Quantity: ${req.quantityNeeded}", style = MaterialTheme.typography.bodySmall)
                            
                            if (req.status == "open") {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(onClick = { navController.navigate("edit_ngo_request/${req.id}") }) {
                                        Text("Edit")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NgoConfirmationsScreen() {
    val db = FirebaseFirestore.getInstance()
    val deliveredPosts = remember { mutableStateListOf<FoodPost>() }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        db.collection("food_posts")
            .whereEqualTo("status", "delivered")
            .addSnapshotListener { snapshot, _ ->
                isLoading = false
                if (snapshot != null) {
                    deliveredPosts.clear()
                    deliveredPosts.addAll(snapshot.documents.mapNotNull { it.toObject(FoodPost::class.java)?.copy(id = it.id) })
                }
            }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Pending Confirmations", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else if (deliveredPosts.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("No pending confirmations") }
        } else {
            LazyColumn {
                items(deliveredPosts, key = { it.id }) { post ->
                    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(post.title, fontWeight = FontWeight.Bold)
                            Text("Location: ${post.location}")
                            Text("Volunteer UID: ${post.claimedBy}", style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = {
                                val currentTime = System.currentTimeMillis()
                                db.runTransaction { transaction ->
                                    val postRef = db.collection("food_posts").document(post.id)
                                    val postSnap = transaction.get(postRef)
                                    val linkedRequestId = postSnap.getString("linkedRequestId") ?: ""

                                    transaction.update(postRef, mapOf(
                                        "status" to "completed",
                                        "completedAt" to currentTime
                                    ))

                                    if (linkedRequestId.isNotEmpty()) {
                                        val reqRef = db.collection("ngo_requests").document(linkedRequestId)
                                        transaction.update(reqRef, mapOf(
                                            "status" to "fulfilled",
                                            "fulfilledAt" to currentTime
                                        ))
                                    }
                                }
                            }, modifier = Modifier.fillMaxWidth()) {
                                Text("Confirm Received")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, elevation = CardDefaults.cardElevation(4.dp)) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
    }
}
