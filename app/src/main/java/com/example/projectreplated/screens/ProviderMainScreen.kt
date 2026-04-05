package com.example.projectreplated.screens

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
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
import com.google.firebase.firestore.Query
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ProviderMainScreen(rootNavController: NavHostController) {
    val navController = rememberNavController()
    val items = listOf(
        AppNavigationItem("Home", "provider_home", Icons.Default.Home),
        AppNavigationItem("My Posts", "my_posts", Icons.Default.List),
        AppNavigationItem("Profile", "provider_profile", Icons.Default.Person)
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
            startDestination = "provider_home",
            modifier = Modifier.padding(paddingValues)
        ) {
            composable("provider_home") { ProviderHomeScreen(navController) }
            composable("my_posts") { MyPostsScreen(navController) }
            composable("provider_profile") { ProfileScreen(rootNavController) }
            composable("add_food") { AddFoodScreen(navController) }
            composable("edit_food/{postId}") { backStackEntry ->
                val postId = backStackEntry.arguments?.getString("postId") ?: ""
                EditFoodScreen(navController, postId)
            }
        }
    }
}

@Composable
fun ProviderHomeScreen(navController: NavHostController) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Button(
            onClick = { navController.navigate("add_food") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Add Food Post")
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text("Quick Actions", style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(8.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            onClick = { navController.navigate("my_posts") }
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("View All My Posts", style = MaterialTheme.typography.titleMedium)
                Text("Manage your active and expired food donations", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun MyPostsScreen(navController: NavHostController) {
    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()
    val currentUser = auth.currentUser
    val posts = remember { mutableStateListOf<FoodPost>() }
    var isLoading by remember { mutableStateOf(true) }

    val dateFormatter = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }

    LaunchedEffect(currentUser?.uid) {
        if (currentUser != null) {
            val listener = db.collection("food_posts")
                .whereEqualTo("providerId", currentUser.uid)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener { snapshot, error ->
                    isLoading = false
                    if (error != null) return@addSnapshotListener
                    
                    if (snapshot != null) {
                        val list = snapshot.documents.mapNotNull { doc ->
                            doc.toObject(FoodPost::class.java)?.copy(id = doc.id)
                        }
                        posts.clear()
                        posts.addAll(list)
                    }
                }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("My Posted Food", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (posts.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No posts found")
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(posts, key = { it.id }) { post ->
                    FoodPostCard(post, dateFormatter, navController)
                }
            }
        }
    }
}

@Composable
fun FoodPostCard(post: FoodPost, dateFormatter: SimpleDateFormat, navController: NavHostController) {
    val db = FirebaseFirestore.getInstance()
    val context = LocalContext.current
    val isExpired = post.expiryTime < System.currentTimeMillis()
    var linkedNgoRequest by remember { mutableStateOf<NgoRequest?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }

    LaunchedEffect(post.linkedRequestId) {
        if (post.linkedRequestId.isNotEmpty()) {
            db.collection("ngo_requests").document(post.linkedRequestId)
                .addSnapshotListener { snapshot, _ ->
                    if (snapshot != null) {
                        linkedNgoRequest = snapshot.toObject(NgoRequest::class.java)
                    }
                }
        } else {
            linkedNgoRequest = null
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Post?") },
            text = { Text("Are you sure you want to delete this donation? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        isDeleting = true
                        if (post.linkedRequestId.isEmpty()) {
                            db.collection("food_posts").document(post.id).delete()
                                .addOnSuccessListener {
                                    isDeleting = false
                                    Toast.makeText(context, "Post deleted", Toast.LENGTH_SHORT).show()
                                }
                                .addOnFailureListener {
                                    isDeleting = false
                                }
                        } else {
                            db.runTransaction { transaction ->
                                val postRef = db.collection("food_posts").document(post.id)
                                val reqRef = db.collection("ngo_requests").document(post.linkedRequestId)
                                transaction.update(reqRef, mapOf(
                                    "status" to "open",
                                    "assignedDonationId" to ""
                                ))
                                transaction.delete(postRef)
                            }.addOnSuccessListener {
                                isDeleting = false
                                Toast.makeText(context, "Post deleted and request reset", Toast.LENGTH_SHORT).show()
                            }.addOnFailureListener {
                                isDeleting = false
                            }
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
    
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(post.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (isExpired) {
                    Surface(color = Color.Red.copy(alpha = 0.1f), shape = MaterialTheme.shapes.small) {
                        Text("Expired", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), color = Color.Red, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
            
            Text("Quantity: ${post.quantity}", style = MaterialTheme.typography.bodyMedium)
            Text("Location: ${post.location}", style = MaterialTheme.typography.bodyMedium)
            Text("Status: ${post.status.replaceFirstChar { it.uppercase() }}", style = MaterialTheme.typography.bodyMedium)
            
            linkedNgoRequest?.let { req ->
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Delivery Information", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text("Going to: ${req.location}", style = MaterialTheme.typography.bodySmall)
                        Text("NGO Request: ${req.description}", style = MaterialTheme.typography.bodySmall)
                        
                        val deliveryStatus = when(post.status) {
                            "claimed" -> "Assigned"
                            "in_transit" -> "On the way"
                            "delivered" -> "Awaiting NGO confirmation"
                            "completed" -> "Completed"
                            else -> "In Progress"
                        }
                        
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = MaterialTheme.shapes.extraSmall
                        ) {
                            Text(
                                text = deliveryStatus,
                                color = MaterialTheme.colorScheme.onPrimary,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = "Expires: ${dateFormatter.format(Date(post.expiryTime))}",
                style = MaterialTheme.typography.bodySmall,
                color = if (isExpired) Color.Red else Color.Gray
            )
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (isDeleting) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                } else {
                    TextButton(onClick = { navController.navigate("edit_food/${post.id}") }) { Text("Edit") }
                    TextButton(onClick = { showDeleteConfirm = true }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }
}
