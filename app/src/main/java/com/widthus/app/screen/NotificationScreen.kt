package com.widthus.app.screen

import AppBottomNavigation
import BasicContentScreen
import ProfileCircleItem
import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.widthus.app.viewmodel.MainViewModel
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.launch
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.widthus.app.local.NotificationEntity
import com.widthus.app.viewmodel.NotificationViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationScreen(
    viewModel: NotificationViewModel = hiltViewModel(),
    onBack: () -> Unit,
) {

    BackHandler {
        onBack()
    }

    val context = LocalContext.current
    val notifications by viewModel.notifications.collectAsState()

    // 1. 알림 권한 상태 체크
    var isNotificationGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    // 2. 권한 요청 런처
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        isNotificationGranted = granted
    }

    // [B] 권한이 있는 경우: 원래 보려던 알림 리스트 화면
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("알림", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color.White
    ) { padding ->
        if (!isNotificationGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            BasicContentScreen(
                title = "알림을 허용해주세요.",
                body = "알림을 허용하고\n상대방의 소식을 실시간으로 받아보세요.",
                buttonText = "알림 설정하기",
                onConnectClick = {
                    // 이전에 거절한 적이 있는지 확인
                    val shouldShowRationale =
                        (context as? Activity)?.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
                            ?: false

                    if (shouldShowRationale) {
                        // 시스템 팝업 다시 띄우기
                        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
//                    // 영구 거절 상태일 수 있으므로 설정창으로 이동
//                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
//                        data = Uri.fromParts("package", context.packageName, null)
//                    }
//                    context.startActivity(intent)
                    }
                },
                bottomBar = {
                    // (선택) 하단바에 뒤로가기 버튼 등을 배치할 수 있습니다.
                }
            )
        } else {
            Column(modifier = Modifier.padding(padding)) {
                if (notifications.isEmpty()) {
                    NotificationEmptyScreen(onBackClick = onBack)
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(notifications) { notification ->
                            NotificationRow(notification)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationPermissionBanner(onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        color = Color(0xFFFFEBEE) // 연한 빨간색 배경
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.NotificationsOff,
                contentDescription = null,
                tint = Color.Red
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "알림 권한이 꺼져 있습니다",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                Text(
                    text = "중요한 알림을 놓치지 않으려면 설정에서 켜주세요.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.DarkGray
                )
            }
        }
    }
}

@Composable
fun NotificationRow(item: NotificationEntity) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 아이콘 영역 (스크린샷의 하늘색 사각형 또는 편지 봉투)
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(
                    color = if (item.type == "PHOTO") Color(0xFFADCEFF) else Color(0xFFF5F5F5),
                    shape = RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (item.type == "PHOTO") {
                // 사진 아이콘 및 빨간 점(1) 표현
                Icon(Icons.Default.Image, contentDescription = null, tint = Color.White)
            } else {
                // 편지 아이콘
                Icon(Icons.Default.Email, contentDescription = null, tint = Color.Red)
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        // 텍스트 영역
        Column(modifier = Modifier.weight(1f)) {
            Text(text = item.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(text = item.body, color = Color.Gray, fontSize = 14.sp)
        }

        // 시간 정보
        Text(
            text = "30초 전", // 실제로는 timestamp 변환 로직 필요
            color = Color.LightGray,
            fontSize = 12.sp
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationEmptyScreen(
    onBackClick: () -> Unit
) {
    Scaffold(
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // 알림 아이콘 (회색조로 처리해서 비어있음을 강조)
            Icon(
                imageVector = Icons.Default.NotificationsNone,
                contentDescription = null,
                modifier = Modifier.size(80.dp),
                tint = Color.LightGray
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 요청하신 텍스트 적용
            Text(
                text = "아직 도착한 알림이 없어요.",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "새로운 소식이 오면 바로 알려드릴게요.",
                fontSize = 14.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center
            )
        }
    }
}
