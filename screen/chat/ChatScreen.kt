package com.b2c.b2cmobilenew.screen.chat

import android.content.Context
import android.util.Log
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.TextUnit
import com.b2c.b2cmobilenew.model.ChatMessage
import com.b2c.b2cmobilenew.repository.CachedChatRepository
import com.b2c.b2cmobilenew.repository.ChatPreferences
import com.b2c.b2cmobilenew.screen.ScreenModule.ScreenSettingsManager
import com.b2c.b2cmobilenew.util.RemoteConfigManager
import com.b2c.b2cmobilenew.util.SecurePrefsUtil
import com.b2c.b2cmobilenew.worker.ChatCleanupScheduler
import com.b2c.b2cmobilenew.database.ChatDatabase
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ChatScreen() {
    val context = LocalContext.current

    // ✅ Remote Config로 채팅 기능 활성화 여부 확인
    // DEBUG 빌드: 항상 활성화
    // RELEASE 빌드: Firebase Remote Config 값에 따라 결정
    val isChatEnabled = remember {
        try {
            RemoteConfigManager.isChatEnabled()
        } catch (e: Exception) {
            // Firebase 초기화 안됐을 경우 기본값 true
            true
        }
    }

    if (!isChatEnabled) {
        // 준비중 화면 표시
        ChatPreparingScreen()
    } else {
        // 정상 채팅 화면 표시
        ChatMainFlow(context)
    }
}

/**
 * 준비중 화면
 */
@Composable
private fun ChatPreparingScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Text(
                text = "🚧",
                fontSize = 80.sp
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "준비중입니다",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = TelegramColors.TelegramBlue
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "팀 채팅 기능은 현재 준비중입니다.\n조금만 기다려주세요!",
                fontSize = 16.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * 채팅 메인 플로우 (권한 → 닉네임 → 채팅)
 */
@Composable
private fun ChatMainFlow(context: Context) {
    val chatPrefs = remember { ChatPreferences(context) }
    var hasPermission by remember { mutableStateOf(chatPrefs.hasPermission()) }
    var nickname by remember { mutableStateOf(chatPrefs.getNickname()) }
    val storeId = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        .getString("storeId", "") ?: ""

    when {
        !hasPermission -> {
            // 1단계: 권한 동의 화면
            ChatPermissionScreen(
                onGrantPermission = {
                    chatPrefs.setPermission(true)
                    hasPermission = true
                }
            )
        }
        nickname.isEmpty() -> {
            // 2단계: 닉네임 설정 화면
            NicknameSetupScreen(
                onNicknameSet = { inputNickname ->
                    chatPrefs.setNickname(inputNickname)
                    nickname = inputNickname
                }
            )
        }
        else -> {
            // 3단계: 메인 채팅 화면
            MainChatScreen(
                storeId = storeId,
                nickname = nickname,
                onResetPermission = {
                    chatPrefs.setPermission(false)
                    chatPrefs.setNickname("")
                    hasPermission = false
                    nickname = ""
                }
            )
        }
    }
}

/**
 * 채팅 권한 동의 화면
 */
@Composable
private fun ChatPermissionScreen(
    onGrantPermission: () -> Unit
) {
    val context = LocalContext.current
    val settings = remember { ScreenSettingsManager.getInstance(context) }
    val primaryColor = settings.getPrimaryColor()
    val surfaceColor = settings.getSurfaceColor()
    val bodyFontSize = settings.getBodyFontSize()

    var showDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(surfaceColor),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Text(
                text = "💬",
                fontSize = 64.sp
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "팀 채팅 사용 동의",
                fontSize = bodyFontSize * 1.5f,
                fontWeight = FontWeight.Bold,
                color = primaryColor
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "채팅 기능을 사용하려면\n아래 권한에 동의해주세요",
                fontSize = bodyFontSize,
                color = primaryColor.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = { showDialog = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryColor
                ),
                modifier = Modifier.fillMaxWidth(0.8f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("권한 확인 및 동의", fontSize = bodyFontSize)
            }
        }
    }

    // 권한 동의 다이얼로그
    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("채팅 권한 동의", color = primaryColor, fontSize = bodyFontSize * 1.2f) },
            text = {
                Column {
                    Text(
                        text = "채팅 기능 사용 시 다음 사항이 적용됩니다:",
                        fontWeight = FontWeight.Bold,
                        fontSize = bodyFontSize,
                        color = primaryColor,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    Text("✓ 닉네임이 같은 팀원에게 공개됩니다", fontSize = bodyFontSize * 0.9f)
                    Spacer(modifier = Modifier.height(8.dp))

                    Text("✓ 메시지는 Firebase + 로컬에 저장됩니다", fontSize = bodyFontSize * 0.9f)
                    Spacer(modifier = Modifier.height(8.dp))

                    Text("✓ 메시지는 30일 후 자동 삭제됩니다", fontSize = bodyFontSize * 0.9f)
                    Spacer(modifier = Modifier.height(8.dp))

                    Text("✓ 로그아웃 시 모든 채팅 데이터가 삭제됩니다", fontSize = bodyFontSize * 0.9f)
                    Spacer(modifier = Modifier.height(8.dp))

                    Text("✓ 바코드 스캔으로 상품 공유가 가능합니다", fontSize = bodyFontSize * 0.9f)
                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "위 내용에 동의하시겠습니까?",
                        fontWeight = FontWeight.Bold,
                        fontSize = bodyFontSize,
                        color = primaryColor
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDialog = false
                        onGrantPermission()
                    }
                ) {
                    Text("동의", color = primaryColor, fontSize = bodyFontSize)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("거절", fontSize = bodyFontSize)
                }
            }
        )
    }
}

/**
 * 닉네임 설정 화면
 */
@Composable
private fun NicknameSetupScreen(
    onNicknameSet: (String) -> Unit
) {
    var inputNickname by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Text(
                text = "✏️",
                fontSize = 64.sp
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "닉네임 설정",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = TelegramColors.TelegramBlue
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "채팅에서 사용할 닉네임을 입력해주세요",
                fontSize = 14.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(32.dp))

            OutlinedTextField(
                value = inputNickname,
                onValueChange = {
                    if (it.length <= 10) {
                        inputNickname = it
                        errorMessage = null
                    }
                },
                label = { Text("닉네임 (최대 10자)") },
                singleLine = true,
                isError = errorMessage != null,
                supportingText = errorMessage?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                modifier = Modifier.fillMaxWidth(0.8f)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    when {
                        inputNickname.isBlank() -> errorMessage = "닉네임을 입력해주세요"
                        inputNickname.length < 2 -> errorMessage = "닉네임은 최소 2자 이상이어야 합니다"
                        else -> onNicknameSet(inputNickname.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = TelegramColors.TelegramBlue
                ),
                modifier = Modifier.fillMaxWidth(0.8f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("완료")
            }
        }
    }
}

/**
 * 메인 채팅 화면
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainChatScreen(
    storeId: String,
    nickname: String,
    onResetPermission: () -> Unit
) {
    val context = LocalContext.current
    val settings = remember { ScreenSettingsManager.getInstance(context) }
    val primaryColor = settings.getPrimaryColor()
    val surfaceColor = settings.getSurfaceColor()
    val bodyFontSize = settings.getBodyFontSize()

    val currentUser = try {
        FirebaseAuth.getInstance().currentUser
    } catch (e: Exception) {
        null
    }
    val currentUserId = currentUser?.uid ?: "anonymous"

    var messageText by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var showDeleteDialog by remember { mutableStateOf<ChatMessage?>(null) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showBarcodeScan by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var fabExpanded by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    // CachedChatRepository 인스턴스 생성
    val cachedRepository = remember { CachedChatRepository(context) }

    // 실시간 메시지 수신 (로컬 캐시 우선)
    LaunchedEffect(storeId) {
        if (storeId.isNotEmpty()) {
            try {
                cachedRepository.observeMessages(storeId).collect { newMessages ->
                    messages = newMessages
                    errorMessage = null
                    // 새 메시지가 오면 자동 스크롤
                    if (newMessages.isNotEmpty()) {
                        listState.animateScrollToItem(newMessages.size - 1)
                    }
                }
            } catch (e: Exception) {
                errorMessage = "메시지를 불러올 수 없습니다: ${e.message}"
            }
        }
    }

    // WorkManager 스케줄링 (앱 시작 시 1회)
    LaunchedEffect(storeId) {
        if (storeId.isNotEmpty()) {
            // 30일 자동 삭제 스케줄링
            ChatCleanupScheduler.scheduleCleanup(context, storeId)
        }
    }

    // storeId 확인
    if (storeId.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(surfaceColor),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(32.dp)
            ) {
                Text(text = "⚠️", fontSize = 64.sp)
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "가게 설정이 필요합니다",
                    fontSize = (bodyFontSize * 1.2f),
                    fontWeight = FontWeight.Bold,
                    color = primaryColor
                )
            }
        }
        return
    }

    Scaffold(
        containerColor = surfaceColor,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TelegramAvatar(name = nickname, size = 40)
                        Column {
                            Text(
                                text = "팀 채팅",
                                fontSize = (bodyFontSize * 1.2f),
                                fontWeight = FontWeight.Bold,
                                color = primaryColor
                            )
                            Text(
                                text = nickname,
                                fontSize = (bodyFontSize * 0.9f),
                                color = primaryColor.copy(alpha = 0.6f)
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showLogoutDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Logout,
                            contentDescription = "로그아웃",
                            tint = primaryColor
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = surfaceColor
                )
            )
        },
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 바코드 스캔 버튼 (확장 시)
                if (fabExpanded) {
                    SmallFloatingActionButton(
                        onClick = {
                            fabExpanded = false
                            showBarcodeScan = true
                        },
                        containerColor = surfaceColor,
                        contentColor = primaryColor
                    ) {
                        Icon(Icons.Default.QrCodeScanner, "바코드 스캔")
                    }
                }

                // 메인 FAB
                FloatingActionButton(
                    onClick = { fabExpanded = !fabExpanded },
                    containerColor = primaryColor
                ) {
                    Icon(
                        imageVector = if (fabExpanded) Icons.Default.Close else Icons.Default.Add,
                        contentDescription = if (fabExpanded) "닫기" else "열기",
                        tint = Color.White
                    )
                }
            }
        },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shadowElevation = 4.dp,
                color = surfaceColor
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = messageText,
                        onValueChange = { messageText = it },
                        modifier = Modifier.weight(1f),
                        placeholder = {
                            Text(
                                "메시지",
                                color = primaryColor.copy(alpha = 0.5f),
                                fontSize = bodyFontSize
                            )
                        },
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryColor,
                            unfocusedBorderColor = primaryColor.copy(alpha = 0.3f),
                            focusedContainerColor = surfaceColor,
                            unfocusedContainerColor = surfaceColor,
                            focusedTextColor = primaryColor,
                            unfocusedTextColor = primaryColor
                        ),
                        textStyle = LocalTextStyle.current.copy(fontSize = bodyFontSize),
                        maxLines = 5
                    )

                    IconButton(
                        onClick = {
                            if (messageText.isNotBlank()) {
                                scope.launch {
                                    val success = cachedRepository.sendMessage(
                                        message = messageText.trim(),
                                        senderId = currentUserId,
                                        senderName = nickname,
                                        storeId = storeId
                                    )
                                    if (success) {
                                        messageText = ""
                                    }
                                }
                            }
                        },
                        enabled = messageText.isNotBlank(),
                        modifier = Modifier
                            .size(48.dp)
                            .background(
                                color = if (messageText.isNotBlank()) primaryColor else primaryColor.copy(alpha = 0.3f),
                                shape = CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = "전송",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(surfaceColor)
                .padding(padding)
        ) {
            // 에러 메시지 표시
            errorMessage?.let { error ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(text = "❌", fontSize = 64.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "오류가 발생했습니다",
                        fontSize = (bodyFontSize * 1.2f),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = error,
                        fontSize = bodyFontSize,
                        color = primaryColor.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
                    )
                }
            } ?: if (messages.isEmpty()) {
                // 메시지가 없을 때
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(text = "💬", fontSize = 64.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "아직 메시지가 없습니다",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "팀원들과 첫 메시지를 나눠보세요!",
                        fontSize = 14.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                // 메시지 목록
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages, key = { it.id }) { message ->
                        ChatMessageItem(
                            message = message,
                            isMyMessage = message.senderId == currentUserId,
                            onLongPress = {
                                if (message.senderId == currentUserId) {
                                    showDeleteDialog = message
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    // 삭제 확인 다이얼로그
    showDeleteDialog?.let { message ->
        AlertDialog(
            onDismissRequest = { showDeleteDialog = null },
            title = { Text("메시지 삭제") },
            text = { Text("이 메시지를 즉시 삭제하시겠습니까?\n\n\"${message.message}\"") },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            cachedRepository.deleteMessage(message.id)
                            showDeleteDialog = null
                        }
                    }
                ) {
                    Text("삭제", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = null }) {
                    Text("취소")
                }
            }
        )
    }

    // 로그아웃 경고 다이얼로그
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = {
                Text(
                    "로그아웃 확인",
                    color = primaryColor,
                    fontSize = (bodyFontSize * 1.2f),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        "정말 로그아웃 하시겠습니까?",
                        fontSize = bodyFontSize,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "⚠️ 로그아웃 시 다음 데이터가 삭제됩니다:",
                        fontSize = bodyFontSize * 0.9f,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("• 모든 채팅 메시지 (로컬 캐시)", fontSize = bodyFontSize * 0.9f)
                    Text("• 닉네임 설정", fontSize = bodyFontSize * 0.9f)
                    Text("• 채팅 권한 설정", fontSize = bodyFontSize * 0.9f)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "* Firebase 메시지는 30일 후 자동 삭제됩니다",
                        fontSize = bodyFontSize * 0.8f,
                        color = primaryColor.copy(alpha = 0.6f)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            // 1. 로컬 캐시 삭제
                            try {
                                ChatDatabase.getInstance(context).chatMessageDao().deleteAllMessages(storeId)
                            } catch (e: Exception) {
                                Log.e("ChatScreen", "로컬 캐시 삭제 실패", e)
                            }

                            // 2. SharedPreferences 삭제
                            ChatPreferences(context).apply {
                                setPermission(false)
                                setNickname("")
                            }

                            // 3. WorkManager 정리 작업 취소
                            ChatCleanupScheduler.cancelCleanup(context)

                            showLogoutDialog = false
                            onResetPermission()
                        }
                    }
                ) {
                    Text(
                        "로그아웃",
                        color = MaterialTheme.colorScheme.error,
                        fontSize = bodyFontSize,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("취소", fontSize = bodyFontSize)
                }
            }
        )
    }

    // 바코드 스캔 다이얼로그
    if (showBarcodeScan) {
        BarcodeScanDialog(
            onDismiss = { showBarcodeScan = false },
            onBarcodeScanned = { barcodeNumber ->
                // 바코드 번호를 메시지로 전송
                scope.launch {
                    val barcodeMessage = "📦 바코드: $barcodeNumber"
                    cachedRepository.sendMessage(
                        message = barcodeMessage,
                        senderId = currentUserId,
                        senderName = nickname,
                        storeId = storeId
                    )
                }
                showBarcodeScan = false
            },
            primaryColor = primaryColor,
            surfaceColor = surfaceColor,
            bodyFontSize = bodyFontSize
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatMessageItem(
    message: ChatMessage,
    isMyMessage: Boolean,
    onLongPress: () -> Unit
) {
    val dateFormat = SimpleDateFormat("a h:mm", Locale.KOREAN)
    val timeString = dateFormat.format(message.timestamp.toDate())

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMyMessage) Arrangement.End else Arrangement.Start
    ) {
        if (!isMyMessage) {
            // 다른 사람 메시지 (왼쪽)
            Row(
                modifier = Modifier.fillMaxWidth(0.8f),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.Bottom
            ) {
                TelegramAvatar(name = message.senderName, size = 36)
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = message.senderName,
                        fontSize = 12.sp,
                        color = TelegramColors.NicknameColor,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                    )
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            modifier = Modifier.combinedClickable(
                                onClick = {},
                                onLongClick = onLongPress
                            ),
                            shape = RoundedCornerShape(
                                topStart = 4.dp,
                                topEnd = 12.dp,
                                bottomStart = 12.dp,
                                bottomEnd = 12.dp
                            ),
                            color = TelegramColors.OtherMessageBubble,
                            shadowElevation = 1.dp
                        ) {
                            Text(
                                text = message.message,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                fontSize = 15.sp,
                                color = TelegramColors.MessageTextColor
                            )
                        }
                        Text(
                            text = timeString,
                            fontSize = 11.sp,
                            color = TelegramColors.TimestampColor,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                }
            }
        } else {
            // 내 메시지 (오른쪽)
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(0.8f)
            ) {
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = timeString,
                    fontSize = 11.sp,
                    color = TelegramColors.TimestampColor,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
                Surface(
                    modifier = Modifier.combinedClickable(
                        onClick = {},
                        onLongClick = onLongPress
                    ),
                    shape = RoundedCornerShape(
                        topStart = 12.dp,
                        topEnd = 4.dp,
                        bottomStart = 12.dp,
                        bottomEnd = 12.dp
                    ),
                    color = TelegramColors.MyMessageBubble,
                    shadowElevation = 1.dp
                ) {
                    Text(
                        text = message.message,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        fontSize = 15.sp,
                        color = TelegramColors.MessageTextColor
                    )
                }
            }
        }
    }
}

/**
 * 바코드 스캔 다이얼로그
 * 카메라 프리뷰와 ZXing 스캐너 통합
 */
@Composable
fun BarcodeScanDialog(
    onDismiss: () -> Unit,
    onBarcodeScanned: (String) -> Unit,
    primaryColor: Color,
    surfaceColor: Color,
    bodyFontSize: TextUnit
) {
    var scannedBarcode by remember { mutableStateOf("") }
    var showManualInput by remember { mutableStateOf(false) }
    var manualBarcodeInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = surfaceColor,
        title = {
            Text(
                "바코드 스캔",
                color = primaryColor,
                fontSize = bodyFontSize * 1.3f,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (showManualInput) {
                    // 수동 입력 모드
                    OutlinedTextField(
                        value = manualBarcodeInput,
                        onValueChange = { manualBarcodeInput = it },
                        label = { Text("바코드 번호 입력", fontSize = bodyFontSize) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryColor,
                            unfocusedBorderColor = primaryColor.copy(alpha = 0.5f),
                            focusedLabelColor = primaryColor
                        ),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "바코드 번호를 직접 입력하세요",
                        fontSize = (bodyFontSize * 0.9f),
                        color = Color.Gray
                    )
                } else {
                    // 카메라 스캔 안내
                    Icon(
                        imageVector = Icons.Default.QrCodeScanner,
                        contentDescription = "바코드 스캔",
                        tint = primaryColor,
                        modifier = Modifier.size(80.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "카메라로 바코드를 스캔하거나\n수동으로 입력하세요",
                        fontSize = bodyFontSize,
                        textAlign = TextAlign.Center,
                        color = Color.Gray
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    if (scannedBarcode.isNotEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = primaryColor.copy(alpha = 0.1f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    "스캔된 바코드",
                                    fontSize = (bodyFontSize * 0.9f),
                                    color = primaryColor,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    scannedBarcode,
                                    fontSize = (bodyFontSize * 1.2f),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 수동 입력 전환 버튼
                TextButton(
                    onClick = {
                        showManualInput = !showManualInput
                        if (!showManualInput) {
                            manualBarcodeInput = ""
                        }
                    }
                ) {
                    Text(
                        if (showManualInput) "카메라 스캔으로 전환" else "수동 입력으로 전환",
                        color = primaryColor,
                        fontSize = bodyFontSize * 0.9f
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalBarcode = if (showManualInput) {
                        manualBarcodeInput.trim()
                    } else {
                        scannedBarcode
                    }

                    if (finalBarcode.isNotEmpty()) {
                        onBarcodeScanned(finalBarcode)
                        onDismiss()
                    }
                },
                enabled = if (showManualInput) {
                    manualBarcodeInput.isNotEmpty()
                } else {
                    scannedBarcode.isNotEmpty()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryColor
                )
            ) {
                Text(
                    "전송",
                    fontSize = bodyFontSize
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    "취소",
                    color = primaryColor,
                    fontSize = bodyFontSize
                )
            }
        }
    )
}
