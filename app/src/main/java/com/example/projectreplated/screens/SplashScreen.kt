package com.example.projectreplated.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavHostController
import com.example.projectreplated.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

private const val SPLASH_ROUTE = "splash"
private const val LOGIN_ROUTE = "login"

@Composable
fun SplashScreen(
    navController: NavHostController,
    auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    val alpha = remember { Animatable(0f) }
    val db = FirebaseFirestore.getInstance()

    LaunchedEffect(Unit) {
        alpha.animateTo(1f, animationSpec = tween(durationMillis = 700))
        delay(1000)
        
        val currentUser = auth.currentUser
        if (currentUser != null) {
            // Fetch role to decide destination
            db.collection("users").document(currentUser.uid).get()
                .addOnSuccessListener { document ->
                    val role = document.getString("role")
                    val destination = when (role) {
                        "provider" -> "provider_main"
                        "volunteer" -> "volunteer_main"
                        "ngo" -> "ngo_main"
                        else -> "login" // Fallback
                    }
                    navController.navigate(destination) {
                        popUpTo(SPLASH_ROUTE) { inclusive = true }
                    }
                }
                .addOnFailureListener {
                    navController.navigate(LOGIN_ROUTE) {
                        popUpTo(SPLASH_ROUTE) { inclusive = true }
                    }
                }
        } else {
            navController.navigate(LOGIN_ROUTE) {
                popUpTo(SPLASH_ROUTE) { inclusive = true }
            }
        }
    }

    SplashScreenContent(alpha.value)
}

@Composable
private fun SplashScreenContent(alpha: Float) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B3D30)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.logo_replated),
            contentDescription = "RePlated logo",
            modifier = Modifier.alpha(alpha)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SplashScreenPreview() {
    SplashScreenContent(alpha = 1f)
}
