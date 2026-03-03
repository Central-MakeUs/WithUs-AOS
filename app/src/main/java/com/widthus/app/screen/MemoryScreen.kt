package com.widthus.app.screen

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.widthus.app.model.LocalPartnerInfo
import com.widthus.app.model.LocalUserInfo
import com.widthus.app.viewmodel.MainViewModel
import com.widthus.app.viewmodel.MemoryViewModel
import com.withus.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.withus.app.debug
import org.withus.app.model.MemoryStatus
import org.withus.app.model.WeekMemorySummary
import org.withus.app.repository.TestTest
import saveBitmapToGallery
import java.time.LocalDate


@Composable
fun MemoryArchiveScreen(
    viewModel: MemoryViewModel = hiltViewModel(),
    mainViewModel: MainViewModel,
    mediaManager: ImageMediaManager
) {
    // 1. 플로우 진입 여부를 관리하는 상태

    val isCreatingManual = mainViewModel.isCreatingManual

    if (isCreatingManual) {
        // 2. 플로우 진입 시 보여줄 화면
        ManualCreateScreen(
            memoryViewModel = viewModel,
            onClose = { mainViewModel.isCreatingManual = false }, // 닫기 버튼 시 다시 배너 화면으로
            onSaveComplete = { uri ->
                // 저장 완료 후 로직 (예: 서버 전송 또는 상태 해제)
                mainViewModel.isCreatingManual = false
            })
    } else {
        MemoryScreen(
            viewModel = viewModel,
            onCreateClick = { mainViewModel.isCreatingManual = true })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun MemoryScreen(
    viewModel: MemoryViewModel,
    onCreateClick: () -> Unit
) {

    val context = LocalContext.current

    var showSummaryDialog by remember { mutableStateOf(false) }
    var selectedImageUrl by remember { mutableStateOf("") }

    val writePermission = Manifest.permission.WRITE_EXTERNAL_STORAGE

    // 1. 필요한 권한 설정
    val targetPermission = when {
        // Android 13(T) 이상: 사진 읽기 권한
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
            Manifest.permission.READ_MEDIA_IMAGES
        }
        // Android 10 ~ 12: MediaStore 사용 시 권한 없이 저장 가능하지만,
        // 하위 호환성을 위해 READ_EXTERNAL_STORAGE 체크
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        // Android 9(P) 이하: 반드시 쓰기 권한(WRITE)이 있어야 저장 가능
        else -> {
            Manifest.permission.WRITE_EXTERNAL_STORAGE
        }
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            onCreateClick()
        } else {
            Toast.makeText(context, "저장을 위해 권한이 필요합니다.", Toast.LENGTH_LONG).show()
        }
    }


    val handleButtonClick = {
        val isGranted = ContextCompat.checkSelfPermission(context, targetPermission) == PackageManager.PERMISSION_GRANTED

        if (isGranted) {
            // 이미 권한이 있으면 실행
            onCreateClick()
        } else {
            // 권한 요청 (런처 실행)
            launcher.launch(targetPermission)
        }
    }

    var showSheet by remember { mutableStateOf(false) }
    val memoryData = viewModel.memoryData

    val scope = rememberCoroutineScope()
    val graphicsLayer = rememberGraphicsLayer()
    var captureTargetSummary by remember { mutableStateOf<WeekMemorySummary?>(null) }
    var loadedCount by remember { mutableIntStateOf(0) }
    val targetCount = 14

    LaunchedEffect(loadedCount) {
        if (captureTargetSummary != null && loadedCount >= targetCount) {
            delay(800) // 모든 요소가 그려질 최종 여유 시간
            val bitmap = graphicsLayer.toImageBitmap().asAndroidBitmap()

            // 서버 업로드
            viewModel.uploadCustomMemory(bitmap, captureTargetSummary?.weekEndDate ?: "")

            // 상태 초기화
            captureTargetSummary = null
            loadedCount = 0
        }
    }

    // 진입 시 데이터 로드
    LaunchedEffect(Unit) {
        viewModel.fetchMemories()
    }

    Scaffold(
        containerColor = Color.White
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {

            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
            ) {
                // 4. [캡처 전용 오버레이]
                if (captureTargetSummary != null) {
                    Box(
                        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).clickable { },
                        contentAlignment = Alignment.Center
                    ) {
                        // 사용자에게는 로딩 바만 보여줌
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = Color.White)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("추억을 생성하고 있어요...", color = Color.White)
                        }

                        // [핵심] 로딩 바 아래에 숨겨서 실제로 렌더링 (캡처 대상)
                        Box(
                            modifier = Modifier
                                .size(360.dp, 600.dp) // 표준화된 캡처 사이즈 고정
                                .alpha(0.01f) // 아주 미세하게 남겨 렌더링 강제
                                .drawWithContent {
                                    graphicsLayer.record { this@drawWithContent.drawContent() }
                                    // drawLayer(graphicsLayer) // 화면에 실제로 그릴 필요는 없음
                                }
                        ) {
                            TwelveCutFrame(
                                images = captureTargetSummary!!.needCreateImageUrls.map { Uri.parse(it) },
                                backgroundColor = Color.White,
                                contentColor = Color.Black,
                                title = captureTargetSummary!!.title.split(" (").first(),
                                myProfileUrl = TestTest.testImageUrl, // 실제 프로필 데이터
                                partnerProfileUrl = TestTest.testImageUrl,
                                onSlotClick = {},
                                currentStep = ManualCreateStep.RESULT,
                                onImageLoaded = { loadedCount++ }
                            )
                        }
                    }
                }

                // 상단 영역
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("추억", fontSize = 24.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 5.dp)
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    ManualCreateBanner(
                        onClick = handleButtonClick, nickName = LocalUserInfo.current.nickname.text, LocalPartnerInfo.current.nickname.text
                    )
                    Spacer(modifier = Modifier.height(30.dp))
                    MonthSelector(viewModel.currentMonth) { showSheet = true }
                }

                // 주차별 리스트 (가로 스크롤)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    memoryData?.weekMemorySummaries?.let { items ->
                        items(items) { summary ->
                            MemoryWeekCard(
                                summary, onAutoCreateClick = { captureTargetSummary = it },
                                onCardClick = {
                                    showSummaryDialog = true
                                    selectedImageUrl = it.createdImageUrl!!
                                }
                            )
                        }
                    }
                }
            }
            if (showSummaryDialog) {
                Dialog(
                    onDismissRequest = { showSummaryDialog = false },
                    properties = DialogProperties(
                        usePlatformDefaultWidth = false, // 너비 제한 해제
                        decorFitsSystemWindows = false  // 시스템 윈도우 여백 무시 (전체 화면 핵심)
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black)
                    ) {
                        MonthlySummaryScreen(
                            imageUrl = selectedImageUrl,
                            onClose = { showSummaryDialog = false }
                        )
                    }
                }
            }
        }
    }

    // 월 선택 바텀시트 (image_f1cc7e 구현)
    if (showSheet) {
        MonthSelectionBottomSheet(
            currentDate = viewModel.currentMonth,
            onDismiss = { showSheet = false },
            onMonthSelected = { selectedDate ->
                viewModel.fetchMemories(selectedDate)
                showSheet = false
            })
    }
}

@Composable
fun MemoryWeekCard(
    summary: WeekMemorySummary,
    onAutoCreateClick: (WeekMemorySummary) -> Unit,
    onCardClick: (WeekMemorySummary) -> Unit
) {

    val weekTitle = summary.title.split(" (").firstOrNull() ?: summary.title

    Column(modifier = Modifier.width(280.dp)) {
        Text(text = summary.title, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.75f)
                .clip(RoundedCornerShape(12.dp))
        ) {
            debug("summary status : ${summary.status}")
            when (summary.status) {
                MemoryStatus.UNAVAILABLE.name -> {
                    // [UNAVAILABLE] 사진 부족 (이미지 f1c918 왼쪽)
                    Image(
                        painter = painterResource(id = R.drawable.img_background_blur), // 블러된 배경
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.FillBounds
                    )
//                    Box(
//                        modifier = Modifier
//                            .fillMaxSize()
//                            .background(Color.Black.copy(alpha = 0.4f))
//                    )
                    Text(
                        text = "두명 모두 6장 이상\n사진을 보내면\n추억이 자동 생성돼요.",
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.align(Alignment.Center),
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                }

                MemoryStatus.NEED_CREATE.name -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable {
                                onAutoCreateClick(summary)
                            }) {
                        // 1. 기존 배경 및 텍스트 UI
                        Image(
                            painter = painterResource(id = R.drawable.img_background_blur),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.FillBounds
                        )
                        Text(
                            text = "${weekTitle} 추억이 만들어졌어요.\n화면을 터치해 확인해 보세요!",
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.align(Alignment.Center),
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )
                    }
                }

                MemoryStatus.CREATED.name    -> {
                    // [CREATED] 생성 완료 (이미지 f1c9rb7)
                    AsyncImage(
                        model = summary.createdImageUrl,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize().clickable {
                            onCardClick(summary)
                        },
                        contentScale = ContentScale.FillBounds
                    )
                }
            }
        }
    }
}

@Composable
fun ManualCreateBanner(
    onClick: () -> Unit,
    nickName: String, partnerNickname: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .clickable { onClick() }, // 클릭 시 플로우 시작
        shape = RoundedCornerShape(16.dp), color = Color(0xFF222222)
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${nickName}님과 ${partnerNickname}님이 함께한\n추억을 직접 만들어 보세요!",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 22.sp
            )

            // 화살표 아이콘 영역
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Color.White.copy(alpha = 0.2f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowForward,
                    contentDescription = "시작하기",
                    tint = Color.White
                )
            }
        }
    }
}

@Composable
fun MonthSelector(
    currentDate: LocalDate, onClick: () -> Unit
) {
    Row(
        modifier = Modifier.clickable { onClick() }, verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "${currentDate.year}년 ${currentDate.monthValue}월",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthSelectionBottomSheet(
    currentDate: LocalDate,
    onDismiss: () -> Unit,
    onMonthSelected: (LocalDate) -> Unit
) {
    val today = LocalDate.now()
    val daysUntilSaturday = (6 - today.dayOfWeek.value).let { if (it < 0) 0 else it }
    val saturdayOfThisWeek = today.plusDays(daysUntilSaturday.toLong())

    // 규칙: 이번 주 토요일이 다음 달에 걸쳐있으면 다음 달까지 허용
    val maxDate = saturdayOfThisWeek.withDayOfMonth(1)

    var tempYear by remember { mutableIntStateOf(currentDate.year) }
    var tempMonth by remember { mutableIntStateOf(currentDate.monthValue) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        dragHandle = { BottomSheetDefaults.DragHandle(color = Color(0xFFDDDDDD)) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 연도 선택
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { tempYear-- }) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = null)
                }
                Text(text = "${tempYear}년", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                IconButton(
                    onClick = { if (tempYear < maxDate.year) tempYear++ },
                    enabled = tempYear < maxDate.year // 연도 증가 제한
                ) {
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = if (tempYear < maxDate.year) Color.Black else Color.LightGray
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 월 그리드
            val months = (1..12).toList()
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                months.chunked(3).forEach { rowMonths ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowMonths.forEach { month ->
                            // 선택 가능 여부 계산
                            val isEnabled = LocalDate.of(tempYear, month, 1) <= maxDate

                            MonthItem(
                                month = month,
                                isSelected = month == tempMonth,
                                isEnabled = isEnabled, // 추가된 파라미터
                                modifier = Modifier.weight(1f),
                                onClick = { if (isEnabled) tempMonth = month }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            Button(
                onClick = { onMonthSelected(LocalDate.of(tempYear, tempMonth, 1)) },
                enabled = LocalDate.of(tempYear, tempMonth, 1) <= maxDate,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF222222),
                    disabledContainerColor = Color(0xFFEEEEEE) // 비활성화 시 색상
                )
            ) {
                Text("날짜 선택", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun MonthItem(
    month: Int,
    isSelected: Boolean,
    isEnabled: Boolean, // 선택 가능 여부
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                when {
                    isSelected -> Color(0xFF222222)
                    else -> Color.Transparent
                }
            )
            .clickable(enabled = isEnabled) { onClick() }, // 클릭 비활성화
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "${month}월",
            color = when {
                isSelected -> Color.White
                !isEnabled -> Color(0xFFDDDDDD) // 비활성화된 월은 아주 흐릿하게
                else -> Color(0xFF666666)
            },
            fontSize = 16.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
fun MonthlySummaryScreen(
    imageUrl: String,
    onClose: () -> Unit // 닫기 콜백 추가
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var showSaveSuccessToast by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_detail_memory_background),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds
        )



        // 2. 화면 배치 (상단 닫기 버튼 + 중앙 이미지 + 하단 바)
        Column(modifier = Modifier.fillMaxSize()) {
            // 상단 이미지 영역
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {

                AsyncImage(
                    model = imageUrl,
                    contentDescription = "요약 이미지",
                    modifier = Modifier.fillMaxWidth(),
                    contentScale = ContentScale.FillWidth
                )

                Image(
                    painter = painterResource(id = R.drawable.img_close),
                    contentDescription = "닫기",
                    modifier = Modifier
                        .align(Alignment.TopEnd) // 우측 상단 고정
                        .padding(top = 50.dp, end = 16.dp)          // 이미지 끝에서의 여백
                        .size(36.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null // 클릭 시 물결 효과가 보기 싫다면 제거 가능
                        ) { onClose() }
                )
            }

            // 하단 공유 바
            QuestionDetailBottomBar(
                onShare = {
                    scope.launch {
                        getBitmapFromUrl(context, imageUrl)?.let {
                            shareBitmap(context, it)
                            showSaveSuccessToast = true
                            delay(2500L)
                            showSaveSuccessToast = false
                        }
                    }
                },
                onInstagram = {
                    scope.launch {
                        getBitmapFromUrl(context, imageUrl)?.let {
                            shareToInstagram(context, it)
                            showSaveSuccessToast = true
                            delay(2500L)
                            showSaveSuccessToast = false
                        }
                    }
                },
                onDownload = {
                    scope.launch {

                        getBitmapFromUrl(context, imageUrl)?.let {
                            val uri = saveBitmapToGallery(context, it)
                            debug("uri : $uri")
                            withContext(Dispatchers.Main) {
                                if (uri != null) {
                                    // 저장이 성공하면 토스트를 띄우고 2.5초 대기 후 닫음
                                    showSaveSuccessToast = true
                                    delay(2500L)
                                    showSaveSuccessToast = false
                                } else {
                                    Toast.makeText(context, "사진 저장에 실패했습니다.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }

                    }
                }
            )
        }


        AnimatedVisibility(
            visible = showSaveSuccessToast,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 }),
            modifier = Modifier
                .align(Alignment.TopCenter) // 상단에 띄우고 싶다면 TopCenter, 하단이라면 BottomCenter
                .padding(top = 80.dp)       // 위치에 맞게 여백 조절
        ) {
            SaveSuccessToast()
        }
    }
}


suspend fun getBitmapFromUrl(context: Context, imageUrl: String): Bitmap? {
    val loader = ImageLoader(context)
    val request = ImageRequest.Builder(context)
        .data(imageUrl)
        .allowHardware(false) // 중요: 비트맵 조작이나 저장을 위해 하드웨어 가속 비활성화
        .build()

    val result = loader.execute(request)
    return if (result is SuccessResult) {
        (result.drawable as? BitmapDrawable)?.bitmap
    } else {
        null
    }.also {
        debug("getBitmapFromUrl : $it")
    }
}
