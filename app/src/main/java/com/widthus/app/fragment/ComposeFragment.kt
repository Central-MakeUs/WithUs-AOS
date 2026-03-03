package com.widthus.app.fragment

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView // ComposeView 임포트
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.widthus.app.permission.PermissionScreen
import com.widthus.app.screen.AppNavigation
import dagger.hilt.android.AndroidEntryPoint
import org.withus.app.remote.NetworkLoadingManager
import javax.inject.Inject


@AndroidEntryPoint
class ComposeFragment : Fragment() {

    @Inject
    lateinit var networkLoadingManager: NetworkLoadingManager

    @OptIn(ExperimentalGetImage::class)
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {

            setContent {
                val myColorScheme = lightColorScheme(
                    surface = Color(0xFFF8F8F8),
                    background = Color(0xFFF8F8F8),
                    surfaceVariant = Color(0xFFF8F8F8)
                )

                MaterialTheme(colorScheme = myColorScheme) {
                    val context = LocalContext.current

                    var permissionGranted by remember {
                        mutableStateOf(hasAllPermissions(context))
                    }

                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background // 정의한 background 색상 적용
                    ) {
                        val context = LocalContext.current
                        AppNavigation()
                    }

//                    if (!permissionGranted) {
//                        PermissionScreen {
//                            permissionGranted = true
//                        }
//                    } else {
//                    }
                }
            }
        }
    }

    companion object {
        fun newInstance() = ComposeFragment()
    }
}

fun hasAllPermissions(context: Context): Boolean {

    val requiredPermissions = mutableListOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.CAMERA
    )

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        requiredPermissions.add(Manifest.permission.POST_NOTIFICATIONS)
        requiredPermissions.add(Manifest.permission.READ_MEDIA_IMAGES)
    } else {
        requiredPermissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    return requiredPermissions.all {
        ContextCompat.checkSelfPermission(
            context,
            it
        ) == PackageManager.PERMISSION_GRANTED
    }
}
