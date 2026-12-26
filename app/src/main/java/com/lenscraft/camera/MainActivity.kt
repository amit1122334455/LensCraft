package com.lenscraft.camera

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lenscraft.camera.ui.camera.CameraScreen
import com.lenscraft.camera.ui.camera.CameraViewModel
import com.lenscraft.camera.ui.gallery.GalleryScreen
import com.lenscraft.camera.ui.theme.LensAccent
import com.lenscraft.camera.ui.theme.LensBlack
import com.lenscraft.camera.ui.theme.LensCraftTheme
import com.lenscraft.camera.ui.theme.LensTextPrimary
import com.lenscraft.camera.ui.theme.LensTextSecondary

class MainActivity : ComponentActivity() {
    private val viewModel: CameraViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            LensCraftTheme {
                val context = LocalContext.current
                val state by viewModel.uiState.collectAsStateWithLifecycle()

                val requiredPermissions = remember {
                    buildList {
                        add(Manifest.permission.CAMERA)
                        add(Manifest.permission.RECORD_AUDIO)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            add(Manifest.permission.READ_MEDIA_IMAGES)
                            add(Manifest.permission.READ_MEDIA_VIDEO)
                        } else if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                            add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                        }
                    }.toTypedArray()
                }

                var hasCameraPermission by remember {
                    mutableStateOf(
                        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                            PackageManager.PERMISSION_GRANTED
                    )
                }

                val launcher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestMultiplePermissions()
                ) { results ->
                    hasCameraPermission = results[Manifest.permission.CAMERA] == true ||
                        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                        PackageManager.PERMISSION_GRANTED
                    if (hasCameraPermission) {
                        viewModel.refreshMedia()
                    }
                }

                LaunchedEffect(Unit) {
                    if (!hasCameraPermission) {
                        launcher.launch(requiredPermissions)
                    }
                }

                BackHandler(enabled = state.showGallery || state.isDrawerOpen) {
                    when {
                        state.showGallery -> viewModel.closeGallery()
                        state.isDrawerOpen -> viewModel.toggleDrawer(false)
                    }
                }

                if (!hasCameraPermission) {
                    PermissionPromptScreen(
                        onGrantClick = { launcher.launch(requiredPermissions) }
                    )
                } else if (state.showGallery) {
                    GalleryScreen(
                        items = state.mediaList,
                        isLoading = state.isLoadingMedia,
                        defaultExportConfig = state.exportConfig,
                        onBack = { viewModel.closeGallery() },
                        onDelete = { media, onDone ->
                            viewModel.deleteMediaItem(media.uri) { ok ->
                                if (ok) onDone()
                            }
                        },
                        onReExport = { media, cfg, scale, onDone ->
                            viewModel.reExportMedia(media.uri, cfg, scale) { result ->
                                onDone(result.isSuccess)
                            }
                        }
                    )
                } else {
                    CameraScreen(state = state, viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun PermissionPromptScreen(onGrantClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LensBlack)
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.CameraAlt,
                contentDescription = null,
                tint = LensAccent,
                modifier = Modifier.size(56.dp)
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = "Camera Access Needed",
                color = LensTextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "LensCraft needs camera and microphone access to capture customized photos and videos on your device.",
                color = LensTextSecondary,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onGrantClick,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LensAccent,
                    contentColor = Color(0xFF042F2E)
                )
            ) {
                Text("Allow Access", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
