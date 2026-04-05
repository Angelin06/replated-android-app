package com.example.projectreplated.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.projectreplated.screens.LoginScreen
import com.example.projectreplated.screens.NgoMainScreen
import com.example.projectreplated.screens.ProviderMainScreen
import com.example.projectreplated.screens.RegisterScreen
import com.example.projectreplated.screens.SplashScreen
import com.example.projectreplated.screens.TabsScreen
import com.example.projectreplated.screens.VolunteerMainScreen

const val SPLASH_ROUTE = "splash"
const val LOGIN_ROUTE = "login"
const val REGISTER_ROUTE = "register_screen"
const val TABS_ROUTE = "tabs"
const val PROVIDER_MAIN = "provider_main"
const val VOLUNTEER_MAIN = "volunteer_main"
const val NGO_MAIN = "ngo_main"

@Composable
fun AppNavGraph(
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = SPLASH_ROUTE
    ) {
        addSplashDestination(navController)
        addLoginDestination(navController)
        addRegisterDestination(navController)
        addTabsDestination(navController)
        
        composable(PROVIDER_MAIN) { ProviderMainScreen(navController) }
        composable(VOLUNTEER_MAIN) { VolunteerMainScreen(navController) }
        composable(NGO_MAIN) { NgoMainScreen(navController) }
    }
}

private fun NavGraphBuilder.addSplashDestination(navController: NavHostController) {
    composable(SPLASH_ROUTE) {
        SplashScreen(navController)
    }
}

private fun NavGraphBuilder.addLoginDestination(navController: NavHostController) {
    composable(LOGIN_ROUTE) {
        LoginScreen(navController)
    }
}

private fun NavGraphBuilder.addRegisterDestination(navController: NavHostController) {
    composable(REGISTER_ROUTE) {
        RegisterScreen(navController)
    }
}

private fun NavGraphBuilder.addTabsDestination(navController: NavHostController) {
    composable(TABS_ROUTE) {
        TabsScreen(navController)
    }
}
