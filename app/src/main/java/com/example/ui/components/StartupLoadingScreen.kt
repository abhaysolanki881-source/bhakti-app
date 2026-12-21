package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.strings.AppStrings

@Composable
fun StartupLoadingScreen(language: String) {
    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
            .testTag("startup_loading"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        DiyaIcon(Modifier.size(72.dp))
        Spacer(Modifier.height(20.dp))
        Text(AppStrings.appTitle(language), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(24.dp))
        CircularProgressIndicator()
        Spacer(Modifier.height(16.dp))
        Text(when (language) {
            "en" -> "Getting ready…"
            "hi" -> "तैयार हो रहा है…"
            else -> "તૈયાર થઈ રહ્યું છે…"
        }, style = MaterialTheme.typography.bodyMedium)
    }
}
