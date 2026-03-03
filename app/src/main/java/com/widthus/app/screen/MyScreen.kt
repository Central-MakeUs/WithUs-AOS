package com.widthus.app.screen

import OnboardingConnectScreen
import ImageBottomSheet
import ProfileImagePicker
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.widthus.app.viewmodel.AuthViewModel
import com.widthus.app.viewmodel.MainViewModel
import androidx.core.net.toUri
import coil.compose.AsyncImage
import com.widthus.app.model.LocalPartnerInfo
import com.widthus.app.model.LocalUserInfo
import com.widthus.app.viewmodel.UiState
import org.withus.app.debug

// --- 라우트 정의 ---
sealed class MyRoute(val route: String) {
    object Main : MyRoute("my_main")
    object Account : MyRoute("account")
    object DeleteWarning : MyRoute("delete_warning")
    object DeleteReason : MyRoute("delete_reason")
    object Disconnect : MyRoute("disconnect")
    object ProfileEdit : MyRoute("profile_edit")
    object PartnerInfo : MyRoute("partner_info")
    object ChildSafety : MyRoute("child_safety")
}

enum class EditMode { ME, PARTNER }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyScreenEntry(
    viewModel: MainViewModel,
    authViewModel: AuthViewModel,
    onNavigateToEditKeyword: () -> Unit,
    onLogoutSuccess: () -> Unit,
    onWithdraw: () -> Unit,
    mediaManager: ImageMediaManager,
    isConnect: Boolean,
) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = MyRoute.Main.route) {
        // 1. 마이 메인 화면
        composable(MyRoute.Main.route) {
            MyMainScreen(
                nickName = authViewModel.currentUserInfo.nickname.text,
                onNavigateToAccount = {
                    debug("onNavigateToAccount !")
                    navController.navigate(MyRoute.Account.route)
                                      },
                onNavigateToConnectInfo = { navController.navigate(MyRoute.PartnerInfo.route) },
                mediaManager = mediaManager,
                onEditProfile = {
                    navController.navigate(MyRoute.ProfileEdit.route)
                },
                onNavigateToEditKeyword = onNavigateToEditKeyword,
                onNavigateToChildSafety = {
                    navController.navigate(MyRoute.ChildSafety.route)
                },
                joinDate = authViewModel.joinDate
            )
        }
        // 2. 계정 관리 화면
        composable(MyRoute.Account.route) {
            AccountManagementScreen(
                viewModel = authViewModel,
                onBack = { navController.popBackStack() },
                onNavigateToDelete = { navController.navigate(MyRoute.DeleteWarning.route) },
                onLogoutSuccess = onLogoutSuccess
            )
        }
        // 3. 회원 탈퇴 (경고)
        composable(MyRoute.DeleteWarning.route) {
            if (viewModel.deleteStep == 1) {
                DeleteAccountWarningScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onNext = { viewModel.updateDeleteStep(2) },
                    onMoveDisconnect = {
                        navController.navigate(MyRoute.Disconnect.route)
                    },
                    isConnect = isConnect
                )
            } else {
                DeleteAccountReasonScreen(
                    viewModel = viewModel, onBack = { viewModel.updateDeleteStep(1) }, // 이전 단계로
                    onNavigateToLogin = onWithdraw
                )
            }
        }
        // 5. 연결 해제
        composable(MyRoute.Disconnect.route) {
            LaunchedEffect(authViewModel.isDisconnectSuccess) {
                if (authViewModel.isDisconnectSuccess) {
                    navController.navigate(Screen.OnboardingConnect.route) {
                        popUpTo(0) { inclusive = true }
                    }
                    authViewModel.resetDisconnectStatus()
                }
            }

            DisconnectScreen(onBack = { navController.popBackStack() }, onConfirmDisconnect = {
                authViewModel.terminateCouple()
            })
        }

        composable(MyRoute.ChildSafety.route) {
            ChildSafetyPolicyScreen(onBack = { navController.popBackStack() })
        }

// 1. 내 프로필 편집
        composable(MyRoute.ProfileEdit.route) {
            ProfileEditScreen(
                viewModel = authViewModel,
                mode = EditMode.ME,
                onBack = { navController.popBackStack() },
                mediaManager = mediaManager,
                onNavigateToDisconnect = {
                    navController.navigate(MyRoute.Disconnect.route)
                })
        }

// 2. 커플 연결 정보 (파트너 정보)
        composable(MyRoute.PartnerInfo.route) {
            if (isConnect) {
                ProfileEditScreen(
                    viewModel = authViewModel,
                    mode = EditMode.PARTNER,
                    onBack = { navController.popBackStack() },
                    mediaManager = mediaManager,
                    onNavigateToDisconnect = {
                        navController.navigate(MyRoute.Disconnect.route)
                    })
            } else {
                OnboardingConnectScreen(
                    nickname = authViewModel.currentUserInfo.nickname.text,
                    onInviteClick = { navController.navigate(Screen.Invite.route) },
                    onEnterCodeClick = { navController.navigate(Screen.EnterCode.route) },
                    onCloseClick = { navController.navigate(Screen.Home.route) },
                    topBar = {
                        CenterAlignedTopAppBar(
                            title = { Text("커플 연결 정보", fontWeight = FontWeight.SemiBold) },
                            navigationIcon = {
                                BackButton({
                                    navController.popBackStack()
                                })
                            },
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.White),
                            actions = {

                            })
                    },
                    title = "아직 연결된 상대방이 없어요!"
                )
            }
        }
    }
}

// =================================================================
// 1. 마이 메인 화면 (MyMainScreen)
// =================================================================
@Composable
fun MyMainScreen(
    nickName: String,
    onNavigateToAccount: () -> Unit,
    onNavigateToConnectInfo: () -> Unit,
    onEditProfile: () -> Unit,
    onNavigateToEditKeyword: () -> Unit,
    onNavigateToChildSafety: () -> Unit,
    mediaManager: ImageMediaManager,
    joinDate: String,
    ) {

    val context = LocalContext.current

    val openUrl = { url: String ->
        val intent =
            android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
        context.startActivity(intent)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
        contentPadding = PaddingValues(bottom = 20.dp)
    ) {
        item {
            // 헤더
            Text(
                text = "마이",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(16.dp)
            )

            // 프로필 섹션
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProfileImagePicker(
                    uri = LocalUserInfo.current.serverProfileUrl?.toUri(),
                    size = 60,
                    onImageClick = {

                    })

                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(nickName, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("$joinDate 가입", fontSize = 14.sp, color = Color.Gray)
                }
                OutlinedButton(
                    onClick = {
                        onEditProfile()
                    }, shape = RoundedCornerShape(20.dp)
                ) {
                    Text("프로필 편집", color = Color.Gray)
                }
            }

            Divider(thickness = 8.dp, color = Color(0xFFF9F9F9))
        }

        // 설정 섹션
        item {
            SectionHeader("설정")
            MyListItem("알림")
            MyListItem("일상 키워드 관리", onClick = onNavigateToEditKeyword)
            MyListItem("계정 관리", onClick = onNavigateToAccount)
            Divider(thickness = 8.dp, color = Color(0xFFF9F9F9))
        }

        // 정보 섹션
        item {
            SectionHeader("정보")
            MyListItem("커플 연결 정보", onClick = onNavigateToConnectInfo)
            MyListItem("카카오 채널 문의하기", onClick = {
                openUrl("https://open.kakao.com/o/svs9Bjfi")
            })

            MyListItem("아동 보호 정책", onClick = onNavigateToChildSafety)

            MyListItem("앱 리뷰 남기기", onClick = {
                // 구글 플레이스토어 링크 (패키지명 기준)
                openUrl("market://details?id=${context.packageName}")
            })
            MyListItem("이용 약관", onClick = {
                openUrl("https://mesquite-castanet-719.notion.site/WITHUS-2e44b0073081804bb7b8dbc7e4899bc4?source=copy_link")
            })

            MyListItem("개인정보 처리방침", onClick = {
                openUrl("https://mesquite-castanet-719.notion.site/WITHUS-2e44b00730818039a6d0cf0adf89168c?source=copy_link")
            })
        }
    }
}

// =================================================================
// 2. 계정 관리 화면 (AccountManagementScreen)
// =================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountManagementScreen(
    viewModel: AuthViewModel,
    onBack: () -> Unit,
    onNavigateToDelete: () -> Unit,
    onLogoutSuccess: () -> Unit
) {
    var showLogoutDialog by remember { mutableStateOf(false) }

    val logoutState by viewModel.logoutState // ComposeState이므로 직접 읽기 가능

    LaunchedEffect(logoutState) {
        when (logoutState) {
            is UiState.Success -> {
                viewModel.resetLogoutState()
                onLogoutSuccess() // 콜백 실행 (예: 로그인 화면으로 이동)
            }

            is UiState.Error -> {
                // Toast.makeText(context, (logoutState as UiState.Error).message, ...).show()
            }

            else -> {}
        }
    }

    if (showLogoutDialog) {
        LogoutConfirmDialog(onDismiss = { showLogoutDialog = false }, onLogout = {
            viewModel.logout()
            showLogoutDialog = false
        })
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("계정 관리", fontWeight = FontWeight.SemiBold) },
                navigationIcon = { BackButton(onBack) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.White)
            )
        }, containerColor = Color.White
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            MyListItem("로그아웃", onClick = {
                showLogoutDialog = true
            })
            MyListItem("회원탈퇴", onClick = onNavigateToDelete)
        }
    }
}

// =================================================================
// 3. 회원 탈퇴 - 경고 (DeleteAccountWarningScreen)
// =================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeleteAccountWarningScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onMoveDisconnect: () -> Unit,
    isConnect: Boolean
) {
    var isChecked by remember { mutableStateOf(false) }
    var showConfirmDialog by remember { mutableStateOf(false) }

    if (showConfirmDialog) {
        CommonConfirmDialog(
            title = "아직 연결 해제가 안되었어요!",
            content = "현재 상대방과 연결된 상태에요.\n회원 탈퇴를 위해 연결을 해제하시겠어요?",
            confirmText = "해제하러 가기",
            onDismiss = {
                showConfirmDialog = false
            }) {
            onMoveDisconnect()
        }
    }
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("회원 탈퇴", fontWeight = FontWeight.SemiBold) },
                navigationIcon = { BackButton(onBack) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.White)
            )
        }, containerColor = Color.White
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Text("정말 WITHUS를 떠나시나요?", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(24.dp))

            // 이미지 플레이스홀더
            Box(
                modifier = Modifier
                    .size(200.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFEEEEEE))
                    .align(Alignment.CenterHorizontally)
            )
            Spacer(modifier = Modifier.height(32.dp))

            // 경고 문구
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Info, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("회원 탈퇴 전 꼭 확인해 주세요!", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Spacer(modifier = Modifier.height(16.dp))

            BulletText("연결된 상대가 있는 경우,\n마이>연결 정보>연결 해제하기를 해야 탈퇴가 가능해요.")
            BulletText("탈퇴한 뒤 재가입하는 경우,\n이전 계정 데이터는 복원되지 않아요.")
            BulletText("탈퇴는 즉시 처리되며 철회할 수 없어요.")

            Spacer(modifier = Modifier.weight(1f))

            // 체크박스 영역
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF5F5F5), RoundedCornerShape(8.dp))
                    .clickable { isChecked = !isChecked }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = isChecked,
                    onCheckedChange = { isChecked = it },
                    colors = CheckboxDefaults.colors(checkedColor = Color.Black)
                )
                Text(
                    "유의사항을 모두 확인하였으며, 회원탈퇴 시 활동 내역의 소멸 및 데이터 복원 불가에 동의합니다.",
                    fontSize = 13.sp,
                    color = Color.DarkGray
                )
            }
            if (!isChecked) {
                Text(
                    "유의사항에 동의하셔야 합니다.",
                    color = Color.Red,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(start = 12.dp, top = 4.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))

            // 버튼
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Black)
                ) {
                    Text("유지하기")
                }
                Button(
                    onClick = {
                        if (isConnect) {
                            showConfirmDialog = true
                        } else {
                            onNext()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isChecked) Color.Black else Color.LightGray
                    ),
                    enabled = isChecked
                ) {
                    Text("다음")
                }
            }
        }
    }
}

// =================================================================
// 4. 회원 탈퇴 - 사유 (DeleteAccountReasonScreen)
// =================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeleteAccountReasonScreen(
    viewModel: MainViewModel, onBack: () -> Unit, onNavigateToLogin: () -> Unit
) {
    val reasons = listOf(
        "앱을 자주 사용하지 않아요", "사용 방법이 복잡하거나 불편했어요", "연인과 헤어졌어요", "제가 필요로 하는 기능이 부족했어요", "기타"
    )
    var selectedReason by remember { mutableStateOf("") }

    LaunchedEffect(viewModel.isDeleteAccountSuccess) {
        if (viewModel.isDeleteAccountSuccess) {
            onNavigateToLogin()
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("회원 탈퇴", fontWeight = FontWeight.SemiBold) },
                navigationIcon = { BackButton(onBack) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.White)
            )
        }, containerColor = Color.White
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Text("떠나는 이유를 선택해 주세요", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(
                "서비스를 이용하면서 느낀 점을 공유해 주시면\n더 나은 서비스를 제공할 수 있도록 노력할게요",
                color = Color.Gray,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
            )

            reasons.forEach { reason ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .border(1.dp, Color(0xFFEEEEEE), RoundedCornerShape(8.dp))
                        .selectable(
                            selected = (selectedReason == reason),
                            onClick = { selectedReason = reason },
                            role = Role.RadioButton
                        )
                        .padding(16.dp), verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = (selectedReason == reason),
                        onClick = null,
                        colors = RadioButtonDefaults.colors(selectedColor = Color.Black)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(reason, fontSize = 15.sp, color = Color.Gray)
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Black)
                ) {
                    Text("유지하기")
                }
                Button(
                    onClick = {
                        viewModel.deleteAccount()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF222222))
                ) {
                    Text("탈퇴하기")
                }
            }
        }
    }
}

// =================================================================
// 5. 연결 해제 (DisconnectScreen)
// =================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DisconnectScreen(onBack: () -> Unit, onConfirmDisconnect: () -> Unit) {

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("연결 해제", fontWeight = FontWeight.SemiBold) },
                navigationIcon = { BackButton(onBack) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.White)
            )
        }, containerColor = Color.White
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Text(
                "${LocalPartnerInfo.current.nickname.text}님과 연결을 해제할까요?",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(modifier = Modifier.height(24.dp))

            AsyncImage(
                model = LocalPartnerInfo.current.serverProfileUrl,
                contentDescription = "Profile Image",
                modifier = Modifier
                    .size(200.dp) // 크기 설정
                    .clip(CircleShape) // 원형으로 자르기
                    .background(Color(0xFFF9F9F9)) // 로딩 전이나 이미지 없을 때 배경색
                    .align(Alignment.CenterHorizontally),
                contentScale = ContentScale.Crop // 원형에 꽉 차게 맞춤
            )

            Spacer(modifier = Modifier.height(32.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Info, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("연결 해제 전 꼭 확인해 주세요", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Spacer(modifier = Modifier.height(16.dp))

            BulletText("한 사람만 연결을 해제한 후 동일한 상대방과 다시 연결하는 경우, 데이터를 복구할 수 있어요.")
            BulletText("상대방도 연결을 해제하는 경우 데이터 복구가 불가능해요.")
            BulletText("연결을 해제한 후 새로운 사용자와 연결하는 경우, 데이터 복구가 불가능해요")

            Spacer(modifier = Modifier.weight(1f))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Black)
                ) {
                    Text("유지하기")
                }
                Button(
                    onClick = onConfirmDisconnect,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF222222))
                ) {
                    Text("연결 해제하기")
                }
            }
        }
    }
}

// =================================================================
// 🧩 공통 컴포넌트
// =================================================================

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp)
    )
}

@Composable
fun MyListItem(title: String, onClick: () -> Unit = {}) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontSize = 16.sp)
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = Color.Gray
        )
    }
}

@Composable
fun BackButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack, // 또는 ArrowBackIosNew
            contentDescription = "뒤로가기", tint = Color.Black
        )
    }
}

@Composable
fun BulletText(text: String) {
    Row(modifier = Modifier.padding(vertical = 4.dp)) {
        Text("•", modifier = Modifier.padding(end = 8.dp), fontWeight = FontWeight.Bold)
        Text(text, fontSize = 14.sp, color = Color.DarkGray, lineHeight = 20.sp)
    }
}

@Composable
fun CommonConfirmDialog(
    title: String,
    content: String,
    confirmText: String,
    dismissText: String = "취소",
    confirmTextColor: Color = Color.Red, // 기본값은 강조색(빨간색)
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth(0.9f)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // 1. 텍스트 영역 (상단 패딩 및 중앙 정렬)
                Column(
                    modifier = Modifier.padding(
                        top = 32.dp, bottom = 24.dp, start = 20.dp, end = 20.dp
                    ), horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        textAlign = TextAlign.Center,
                        color = Color.Black
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = content,
                        textAlign = TextAlign.Center,
                        fontSize = 14.sp,
                        color = Color(0xFF888888), // 이미지와 유사한 회색조
                        lineHeight = 20.sp
                    )
                }

                Divider(color = Color(0xFFEEEEEE), thickness = 1.dp)

                // 2. 확인 버튼 (전달받은 텍스트 및 색상 적용)
                TextButton(
                    onClick = {
                        onConfirm()
                    }, modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp), shape = RectangleShape
                ) {
                    Text(
                        text = confirmText,
                        color = confirmTextColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }

                Divider(color = Color(0xFFEEEEEE), thickness = 1.dp)

                // 3. 취소 버튼
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RectangleShape
                ) {
                    Text(
                        text = dismissText, color = Color.Black, fontSize = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
fun LogoutConfirmDialog(onDismiss: () -> Unit, onLogout: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Column(
                    modifier = Modifier.padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("로그아웃 하시겠어요?", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "언제든 다시 로그인해서\n이어서 사용할 수 있어요.",
                        textAlign = TextAlign.Center,
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                }
                Divider(color = Color(0xFFEEEEEE))
                TextButton(
                    onClick = onLogout, modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Text("로그아웃", color = Color.Red, fontWeight = FontWeight.Bold)
                }
                Divider(color = Color(0xFFEEEEEE))
                TextButton(
                    onClick = onDismiss, modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Text("취소", color = Color.Black)
                }
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileEditScreen(
    viewModel: AuthViewModel,
    mode: EditMode,
    onBack: () -> Unit,
    onNavigateToDisconnect: () -> Unit,
    mediaManager: ImageMediaManager,
) {
    var showSheet by remember { mutableStateOf(false) }

    val context = LocalContext.current
    // 에러 토스트
    LaunchedEffect(Unit) {
        viewModel.error.collect { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
    }

    // 업데이트 성공 시 처리 (예: 뒤로가기)
    LaunchedEffect(Unit) {
        viewModel.profileUpdated.collect {
            Toast.makeText(context, "프로필이 저장되었습니다.", Toast.LENGTH_SHORT).show()
            onBack()
        }
    }

    val title = if (mode == EditMode.ME) "프로필 편집" else "커플 연결 정보"

    val selectedUserInfo =
        if (mode == EditMode.ME) viewModel.currentUserInfo else viewModel.partnerUserInfo

    debug("selectedUserInfo : $selectedUserInfo")
    val profileUri = selectedUserInfo.selectedLocalUri ?: selectedUserInfo.serverProfileUrl?.toUri()

    debug("profileUri: $profileUri, serverProfileUrl: ${selectedUserInfo.serverProfileUrl}, selectedLocalUri: ${selectedUserInfo.selectedLocalUri}")
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold) },
                navigationIcon = { BackButton(onBack) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.White),
                actions = {
                    // 파트너 모드일 때는 저장 버튼을 숨기거나 읽기 전용으로 처리 가능
                    if (mode == EditMode.ME) {
                        TextButton(onClick = {
                            viewModel.changeProfile()
                        }) {
                            Text("저장", color = Color.Red, fontWeight = FontWeight.Bold)
                        }
                    }
                })
        }, containerColor = Color.White
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(30.dp))

            ProfileImagePicker(
                uri = profileUri,
                onImageClick = { if (mode == EditMode.ME) showSheet = true })

            Spacer(modifier = Modifier.height(40.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Text("닉네임", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = selectedUserInfo.nickname,
                    onValueChange = {
                        if (mode == EditMode.ME) viewModel.updateNickname(it)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = mode == EditMode.PARTNER, // 파트너 정보는 읽기 전용
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = Color(0xFFF9F9F9),
                        focusedContainerColor = Color(0xFFF9F9F9),
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderColor = Color.Transparent
                    )
                )

                Spacer(modifier = Modifier.height(24.dp))

                Text("생년월일", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = selectedUserInfo.birthday,
                    onValueChange = {newValue ->
                        if (mode == EditMode.ME) {
                            viewModel.updateBirthday(newValue)
                        }
                    },
                    placeholder = { Text("생년월일을 입력해 주세요", color = Color.LightGray) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    readOnly = mode == EditMode.PARTNER, // ✅ 파트너 정보는 읽기 전용
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = Color(0xFFF9F9F9),
                        focusedContainerColor = Color(0xFFF9F9F9),
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderColor = Color.Transparent,
                        cursorColor = Color.Black
                    ),
                    shape = RoundedCornerShape(8.dp)
                )
            }

            // ✅ 파트너 모드일 때만 하단에 '연결 해제하기' 버튼 추가 (image_967b20 참고)
            if (mode == EditMode.PARTNER) {
                Spacer(modifier = Modifier.weight(1f))

                Button(
                    onClick = onNavigateToDisconnect,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Black),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("연결 해제하기", color = Color.White)
                }
            }
        }

        // 바텀시트도 내 프로필일 때만 작동하도록 함
        if (mode == EditMode.ME) {
            ImageBottomSheet(
                showSheet = showSheet,
                onDismiss = { showSheet = false },
                onCameraClick = {
                    mediaManager.launchCamera {
                        showSheet = false
                        viewModel.updateProfileUrl(it)
                    }
                },
                onGalleryClick = {
                    mediaManager.launchGallery {
                        showSheet = false
                        viewModel.updateProfileUrl(it)
                    }
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChildSafetyPolicyScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("아동 보호 정책", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                navigationIcon = { BackButton(onBack) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.White)
            )
        }, containerColor = Color.White
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = """
                    MAKEUS TEAM은 WITHUS(위더스) 서비스 내에서 아동의 안전을 최우선으로 하며, 아동 및 청소년을 대상으로 한 모든 형태의 성적 학대 및 착취(CSAE: Child Sexual Abuse and Exploitation) 행위를 엄격히 금지합니다.
                    
                    본 서비스 내에서 아동 성 착취물(CSAM)을 게시, 공유, 조장하거나 이와 관련된 활동을 하는 경우, 해당 콘텐츠는 즉시 삭제되며 계정은 영구 정지됩니다. 또한 관련 법률에 따라 수사 기관에 즉시 보고됩니다.
                    
                    WITHUS는 사용자 신고 기능을 통해 부적절한 콘텐츠를 실시간으로 모니터링하고 있으며, 아동 안전 관련 문제 발생 시 아래 연락처를 통해 전담 담당자에게 문의하실 수 있습니다.
                    
                    ◦ 아동 안전 전담 연락처: seoungbin0125@gmail.com
                """.trimIndent(),
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = Color(0xFF333333)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 이메일 바로 문의하기 버튼 (선택 사항이지만 권장)
            val context = LocalContext.current
            Button(
                onClick = {
                    val intent = Intent(Intent.ACTION_SENDTO).apply {
                        data = Uri.parse("mailto:seoungbin0125@gmail.com")
                    }
                    context.startActivity(intent)
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF222222)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("아동 안전 전담팀에 문의하기", color = Color.White)
            }
        }
    }
}

