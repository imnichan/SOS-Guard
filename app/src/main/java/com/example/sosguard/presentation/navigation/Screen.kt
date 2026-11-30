package com.example.sosguard.presentation.navigation

sealed class Screen(val route: String) {
    object Login : Screen("login")
    object Register : Screen("register")
    object Home : Screen("home")
    object History : Screen("history")
    object Contact : Screen("contact")
    object EmergencyContacts : Screen("emergency_contacts")
}
