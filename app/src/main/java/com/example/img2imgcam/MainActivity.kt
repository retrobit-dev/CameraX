package com.example.img2imgcam

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import com.example.img2imgcam.ui.CameraScreen

class MainActivity : ComponentActivity() {

    private val permLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Minta izin kamera saat aplikasi dibuka.
        // Bila ditolak, layar kamera di CameraScreen menampilkan tombol "Izinkan Kamera".
        permLauncher.launch(Manifest.permission.CAMERA)

        setContent {
            MaterialTheme {
                CameraScreen()
            }
        }
    }
}
