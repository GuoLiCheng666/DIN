package com.din.fitness.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.din.fitness.ui.theme.CoralPrimary
import com.din.fitness.ui.theme.InkPrimary
import com.din.fitness.ui.theme.InkSecondary
import com.din.fitness.ui.theme.WarmSurface

/**
 * 面向国内应用商店合规要求的首次启动隐私保护提示弹窗
 */
@Composable
fun PrivacyPolicyDialog(
    onAccept: () -> Unit,
    readOnly: Boolean = false
) {
    AlertDialog(
        onDismissRequest = { if (readOnly) onAccept() },
        containerColor = WarmSurface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "欢迎来到 DIN 动印",
                style = MaterialTheme.typography.headlineSmall,
                color = InkPrimary
            )
        },
        text = {
            Column {
                Text(
                    text = "我们非常重视你的个人隐私与数据自主权：",
                    style = MaterialTheme.typography.titleSmall,
                    color = InkPrimary
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "1. 本地优先存储：你的饮水、体重、腰围、睡眠、训练记录及打卡动态均保存在本机数据库中，不强制登录，不私自上传。\n\n" +
                        "2. 最小化权限原则：仅在你主动选择头像或社区配图时调用系统相册选择器（无需读取全部存储权限）。\n\n" +
                        "3. 随时导出与清理：你可以在「我的」页面随时导出 JSON 备份或重置本地数据。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onAccept,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CoralPrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (readOnly) "我知道了" else "同意并开启我的运动节奏")
            }
        }
    )
}
