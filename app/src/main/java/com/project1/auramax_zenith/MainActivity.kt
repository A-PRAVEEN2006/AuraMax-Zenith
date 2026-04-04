package com.project1.auramax_zenith

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.project1.auramax_zenith.ui.AuraMaxApp
import com.project1.auramax_zenith.ui.theme.AuraMaxZenithTheme
import com.project1.auramax_zenith.ui.theme.DeepBlack
import com.project1.auramax_zenith.ui.theme.ElectricCyan

class MainActivity : ComponentActivity() {

    private var hasCameraPermission by mutableStateOf(false)

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            hasCameraPermission = isGranted
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        hasCameraPermission = ContextCompat.checkSelfPermission(
            this, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasCameraPermission) {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }

        setContent {
            AuraMaxZenithTheme {
                if (hasCameraPermission) {
                    AuraMaxApp()
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize().background(DeepBlack),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Camera permission required to use this app.", color = ElectricCyan)
                    }
                }
            }
        }
    }
}