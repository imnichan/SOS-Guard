package com.example.sosguard.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.sosguard.presentation.screens.HomeScreen
import com.example.sosguard.presentation.viewmodel.HomeViewModel

@Composable
fun EmergencyScreen(
    viewModel: HomeViewModel,
    modifier: Modifier = Modifier
) {
    HomeScreen(
        homeViewModel = viewModel,
        onLogout = { }
    )
}
