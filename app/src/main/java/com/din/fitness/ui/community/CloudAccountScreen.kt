package com.din.fitness.ui.community

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.din.fitness.data.preferences.AppPreferences
import com.din.fitness.data.preferences.CloudSession
import com.din.fitness.data.remote.DinApiClient
import com.din.fitness.data.repository.ProfileRepository
import com.din.fitness.ui.components.PillBadge
import com.din.fitness.ui.components.WarmCard
import com.din.fitness.ui.theme.CoralPrimary
import com.din.fitness.ui.theme.CoralSoft
import com.din.fitness.ui.theme.DangerRed
import com.din.fitness.ui.theme.DangerSoft
import com.din.fitness.ui.theme.InkMuted
import com.din.fitness.ui.theme.InkPrimary
import com.din.fitness.ui.theme.InkSecondary
import com.din.fitness.ui.theme.SageGreen
import com.din.fitness.ui.theme.SageSoft
import com.din.fitness.ui.theme.WarmBackground
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloudAccountScreen(
    preferences: AppPreferences,
    apiClient: DinApiClient,
    profileRepository: ProfileRepository,
    onConnectedAndRefresh: () -> Unit,
    onBack: () -> Unit
) {
    val session by preferences.cloudSession.collectAsStateWithLifecycle(initialValue = CloudSession())
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var serverUrl by remember(session.serverUrl) { mutableStateOf(session.serverUrl) }
    var isRegisterMode by remember { mutableStateOf(false) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var nickname by remember { mutableStateOf("") }

    var isBusy by remember { mutableStateOf(false) }
    var healthMessage by remember { mutableStateOf<String?>(null) }
    var healthOk by remember { mutableStateOf<Boolean?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = WarmBackground,
        topBar = {
            TopAppBar(
                title = { Text("多人云端社区连接", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = WarmBackground)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 服务器地址配置卡
            WarmCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Dns, null, tint = CoralPrimary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("后端服务器地址", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "仓库 server/ 目录已自带开箱即用的 Node 22 + SQLite 后端。模拟器测试默认填 http://10.0.2.2:8080，真机请填你的局域网 IP 或国内云服务器域名。",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = serverUrl,
                    onValueChange = { serverUrl = it },
                    label = { Text("Server URL") },
                    placeholder = { Text("http://10.0.2.2:8080") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        isBusy = true
                        errorMessage = null
                        scope.launch {
                            preferences.updateServerUrl(serverUrl)
                            val res = apiClient.healthCheck(serverUrl)
                            isBusy = false
                            res.onSuccess { info ->
                                healthOk = true
                                healthMessage = "连接成功 · ${info.service} v${info.version}（${info.users} 位用户 / ${info.posts} 条动态）"
                            }.onFailure { err ->
                                healthOk = false
                                healthMessage = "暂未连上服务器：${err.message ?: "请检查后端是否已启动"}"
                            }
                        }
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("保存地址并测试连通性", color = CoralPrimary, fontWeight = FontWeight.SemiBold)
                }

                if (healthMessage != null) {
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (healthOk == true) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = if (healthOk == true) SageGreen else DangerRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = healthMessage!!,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (healthOk == true) SageGreen else DangerRed
                        )
                    }
                }
            }

            // 已登录状态 OR 登录/注册表单
            if (session.isLoggedIn) {
                WarmCard(
                    containerColor = SageSoft,
                    borderColor = SageGreen.copy(alpha = 0.3f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = SageGreen, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("已连接多人云端社区", style = MaterialTheme.typography.titleMedium, color = SageGreen)
                            Text(
                                text = "当前账号：${session.nickname ?: session.username} (@${session.username})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkPrimary
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "你现在的每日打卡会自动同步至云端排行榜，社区动态、配图、点赞、收藏与评论均与多人服务器实时同步。",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(14.dp))
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                preferences.clearCloudLogin()
                                onConnectedAndRefresh()
                                Toast.makeText(context, "已切回本地离线模式", Toast.LENGTH_SHORT).show()
                            }
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("退出云端登录（保留本地健康记录）", color = DangerRed)
                    }
                }
            } else {
                WarmCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !isRegisterMode,
                            onClick = { isRegisterMode = false; errorMessage = null },
                            label = { Text("登录已有账号") },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CoralSoft,
                                selectedLabelColor = CoralPrimary
                            )
                        )
                        FilterChip(
                            selected = isRegisterMode,
                            onClick = { isRegisterMode = true; errorMessage = null },
                            label = { Text("注册新账号") },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CoralSoft,
                                selectedLabelColor = CoralPrimary
                            )
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("账号（3~24位字母数字下划线）") },
                        placeholder = { Text("演示账号可试：ayou") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (isRegisterMode) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = nickname,
                            onValueChange = { if (it.length <= 16) nickname = it },
                            label = { Text("社区昵称") },
                            placeholder = { Text("例如：早起小跑的阿明") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("密码（至少 6 位）") },
                        placeholder = { Text("演示账号密码：din123456") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (errorMessage != null) {
                        Spacer(Modifier.height(10.dp))
                        PillBadge(errorMessage!!, DangerSoft, DangerRed)
                    }

                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            isBusy = true
                            errorMessage = null
                            scope.launch {
                                val res = if (isRegisterMode) {
                                    apiClient.register(serverUrl, username, password, nickname.ifBlank { username })
                                } else {
                                    apiClient.login(serverUrl, username, password)
                                }
                                isBusy = false
                                res.onSuccess { auth ->
                                    preferences.saveCloudLogin(
                                        serverUrl = serverUrl,
                                        token = auth.token,
                                        username = auth.user.username,
                                        nickname = auth.user.nickname
                                    )
                                    val localProfile = profileRepository.observeProfile().first()
                                    profileRepository.updateProfile(localProfile.copy(nickname = auth.user.nickname))
                                    onConnectedAndRefresh()
                                    Toast.makeText(context, "欢迎回来，${auth.user.nickname}！", Toast.LENGTH_SHORT).show()
                                    onBack()
                                }.onFailure { err ->
                                    errorMessage = err.message ?: "登录失败，请检查服务器地址与网络"
                                }
                            }
                        },
                        enabled = !isBusy && username.isNotBlank() && password.length >= 6,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = CoralPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Text(
                                text = if (isRegisterMode) "注册并加入多人社区" else "登录多人社区",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "提示：不登录云端也可完整使用本地离线打卡、课程跟练与数据趋势分析。",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkMuted
                    )
                }
            }
        }
    }
}
