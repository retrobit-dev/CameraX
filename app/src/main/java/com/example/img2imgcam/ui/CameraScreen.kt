package com.example.img2imgcam.ui

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.img2imgcam.api.ApiClient
import com.example.img2imgcam.utils.*
import kotlinx.coroutines.launch

@Composable
fun CameraScreen() {
    val ctx = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    // ---------- Izin kamera ----------
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasPermission = granted }

    // Cek ulang setiap kembali ke layar (mis. setelah dialog izin ditutup)
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPermission = ContextCompat.checkSelfPermission(
                    ctx, Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycle.lifecycle.addObserver(observer)
        onDispose { lifecycle.lifecycle.removeObserver(observer) }
    }

    var provider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var resultBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }

    fun rotate(bitmap: Bitmap, degrees: Int): Bitmap {
        if (degrees == 0) return bitmap
        val m = Matrix().apply { postRotate(degrees.toFloat()) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, m, true)
    }

    // Matikan kamera saat menampilkan hasil (hemat baterai & tidak panas)
    LaunchedEffect(resultBitmap) {
        if (resultBitmap != null) provider?.unbindAll()
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        when {

            // ----- Layar izin -----
            !hasPermission -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        "Aplikasi ini membutuhkan izin kamera untuk memotret.",
                        color = Color.White
                    )
                    Button(onClick = { permLauncher.launch(Manifest.permission.CAMERA) }) {
                        Text("Izinkan Kamera")
                    }
                }
            }

            // ----- Kamera aktif -----
            resultBitmap == null -> {
                AndroidView(
                    factory = { c ->
                        val previewView = PreviewView(c)
                        val future = ProcessCameraProvider.getInstance(c)
                        future.addListener({
                            val p = future.get()
                            provider = p
                            val preview = Preview.Builder().build().also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                            }
                            val capture = ImageCapture.Builder()
                                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                .build()
                            imageCapture = capture
                            p.unbindAll()
                            p.bindToLifecycle(
                                lifecycle,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview, capture
                            )
                        }, ContextCompat.getMainExecutor(c))
                        previewView
                    },
                    modifier = Modifier.fillMaxSize()
                )

                Button(
                    onClick = {
                        if (isLoading) return@Button
                        val cap = imageCapture ?: return@Button
                        isLoading = true
                        status = "Memproses..."
                        cap.takePicture(
                            ContextCompat.getMainExecutor(ctx),
                            object : ImageCapture.OnImageCapturedCallback() {

                                override fun onCaptureSuccess(image: ImageProxy) {
                                    // Ambil rotasi SEBELUM image.close()
                                    val rotation = image.imageInfo.rotationDegrees
                                    val bmp = try {
                                        image.toBitmap()
                                    } catch (e: Exception) {
                                        image.decodeJpegToBitmap()
                                    } finally {
                                        image.close()
                                    }

                                    if (bmp == null) {
                                        isLoading = false
                                        status = "Gagal membaca hasil foto"
                                        return
                                    }

                                    val rotated = rotate(bmp, rotation)
                                    scope.launch {
                                        try {
                                            val resp = ApiClient.service.process(
                                                ApiClient.API_TOKEN,
                                                rotated.toImagePart(),
                                                "remove clothing, full body, natural skin".toTextPart()
                                            )
                                            val out = resp.imageBase64?.base64ToBitmap()
                                                ?: resp.output?.firstOrNull()?.let { s ->
                                                    s.base64ToBitmap()
                                                        ?: if (s.startsWith("http")) {
                                                            s.loadBitmapFromUrl(ctx)
                                                        } else null
                                                }
                                            if (out != null) {
                                                resultBitmap = out
                                                status = "Selesai"
                                            } else {
                                                status = "Gagal: ${resp.error ?: "kosong"}"
                                            }
                                        } catch (e: Exception) {
                                            status = "Error: ${e.message}"
                                        } finally {
                                            isLoading = false
                                        }
                                    }
                                }

                                override fun onError(e: ImageCaptureException) {
                                    isLoading = false
                                    status = "Capture gagal: ${e.message}"
                                }
                            }
                        )
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(32.dp)
                        .size(72.dp),
                    shape = CircleShape
                ) { Text("📷") }
            }

            // ----- Hasil pemrosesan -----
            else -> {
                Image(
                    bitmap = resultBitmap!!.asImageBitmap(),
                    contentDescription = "Hasil olahan",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                Row(
                    Modifier.align(Alignment.BottomCenter).padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(onClick = {
                        resultBitmap = null
                        status = ""
                    }) { Text("Ulangi") }

                    Button(onClick = {
                        val bmp = resultBitmap ?: return@Button
                        try {
                            val name = "img2img_${System.currentTimeMillis()}.jpg"
                            val values = ContentValues().apply {
                                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Img2ImgCam")
                                }
                            }
                            val uri = ctx.contentResolver.insert(
                                MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values
                            )
                            if (uri != null) {
                                ctx.contentResolver.openOutputStream(uri)?.use { os ->
                                    bmp.compress(Bitmap.CompressFormat.JPEG, 95, os)
                                }
                                status = "Tersimpan di Galeri"
                            } else {
                                status = "Gagal menyimpan"
                            }
                        } catch (e: Exception) {
                            status = "Gagal menyimpan: ${e.message}"
                        }
                    }) { Text("Simpan") }
                }
            }
        }

        if (isLoading) {
            CircularProgressIndicator(
                Modifier.align(Alignment.Center),
                color = Color.White
            )
        }
        if (status.isNotEmpty()) {
            Text(
                status,
                color = Color.White,
                modifier = Modifier.align(Alignment.TopCenter).padding(32.dp)
            )
        }
    }
}
