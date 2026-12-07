package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

@androidx.annotation.OptIn(ExperimentalGetImage::class)
@Composable
fun BarcodeScannerDialog(
  onBarcodeScanned: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  var hasPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    )
  }
  var permissionDenied by remember { mutableStateOf(false) }

  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasPermission = granted
      permissionDenied = !granted
    }

  LaunchedEffect(Unit) {
    if (!hasPermission) {
      permissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier.fillMaxSize(),
      color = Color.Black,
    ) {
      Box(modifier = Modifier.fillMaxSize()) {
        if (hasPermission) {
          val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
          val scanner = remember { BarcodeScanning.getClient() }
          var detected by remember { mutableStateOf(false) }

          DisposableEffect(Unit) {
            onDispose {
              scanner.close()
              cameraExecutor.shutdown()
            }
          }

          AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
              val previewView =
                PreviewView(ctx).apply {
                  layoutParams =
                    ViewGroup.LayoutParams(
                      ViewGroup.LayoutParams.MATCH_PARENT,
                      ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                }
              val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
              cameraProviderFuture.addListener(
                {
                  try {
                    val cameraProvider = cameraProviderFuture.get()
                    val preview =
                      Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                      }
                    val analysis =
                      ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()

                    analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                      val mediaImage = imageProxy.image
                      if (mediaImage != null && !detected) {
                        val inputImage =
                          InputImage.fromMediaImage(
                            mediaImage,
                            imageProxy.imageInfo.rotationDegrees,
                          )
                        scanner
                          .process(inputImage)
                          .addOnSuccessListener { barcodes ->
                            val raw =
                              barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                            if (raw != null && !detected) {
                              detected = true
                              onBarcodeScanned(raw)
                            }
                          }
                          .addOnCompleteListener { imageProxy.close() }
                      } else {
                        imageProxy.close()
                      }
                    }

                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                      lifecycleOwner,
                      CameraSelector.DEFAULT_BACK_CAMERA,
                      preview,
                      analysis,
                    )
                  } catch (e: Exception) {
                    Log.e("BarcodeScanner", "Camera bind failed", e)
                  }
                },
                ContextCompat.getMainExecutor(ctx),
              )
              previewView
            },
          )

          // Viewfinder reticle
          Box(
            modifier =
              Modifier
                .align(Alignment.Center)
                .size(width = 260.dp, height = 160.dp)
                .border(2.5.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(18.dp))
          )
          Text(
            text = "বারকোডটি ফ্রেমের ভেতরে ধরুন",
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            modifier =
              Modifier
                .align(Alignment.TopCenter)
                .padding(top = 72.dp)
                .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                .padding(horizontal = 16.dp, vertical = 8.dp),
          )
        } else {
          Column(
            modifier = Modifier.fillMaxSize().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.CameraAlt,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(56.dp),
            )
            Spacer(Modifier.height(16.dp))
            Text(
              text =
                if (permissionDenied) {
                  "ক্যামেরার অনুমতি পাওয়া যায়নি। সেটিংস থেকে ক্যামেরা অনুমতি দিন অথবা হাতে বারকোড লিখুন।"
                } else {
                  "বারকোড স্ক্যান করতে ক্যামেরার অনুমতি প্রয়োজন"
                },
              color = Color.White,
              style = MaterialTheme.typography.bodyLarge,
              textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            if (!permissionDenied) {
              Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                Text("অনুমতি দিন")
              }
            }
          }
        }

        IconButton(
          onClick = onDismiss,
          modifier =
            Modifier
              .align(Alignment.TopEnd)
              .padding(top = 40.dp, end = 16.dp)
              .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "স্ক্যানার বন্ধ করুন",
            tint = Color.White,
          )
        }

        Button(
          onClick = onDismiss,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
          shape = RoundedCornerShape(16.dp),
          modifier =
            Modifier
              .align(Alignment.BottomCenter)
              .padding(bottom = 48.dp)
              .fillMaxWidth(0.55f)
              .height(50.dp),
        ) {
          Text("বন্ধ করুন", style = MaterialTheme.typography.labelLarge)
        }
      }
    }
  }
}
