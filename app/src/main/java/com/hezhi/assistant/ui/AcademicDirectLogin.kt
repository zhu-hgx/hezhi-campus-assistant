package com.hezhi.assistant.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.hezhi.assistant.ui.theme.HezhiColors

/**
 * 学号/密码直连登录表单，首次引导与课程表「学号密码获取课表」共用。
 * 登录成功后学号、密码与会话 Cookie 均由 ViewModel 加密保存。
 */
@Composable
fun AcademicDirectLoginCard(
    account: String,
    onAccountChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    busy: Boolean,
    success: Boolean?,
    message: String,
    onSubmit: () -> Unit,
    buttonText: String,
    busyText: String,
    modifier: Modifier = Modifier,
    helperText: String = "学号、密码和会话 Cookie 使用 Android Keystore 加密保存在本机，仅用于直连学校官方系统。",
) {
    GlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
    ) {
        HezhiTextField(
            value = account,
            onValueChange = { text ->
                if (!busy) onAccountChange(text.take(40))
            },
            label = "学号",
            placeholder = "请输入学号或统一身份认证账号",
            enabled = !busy,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        HezhiTextField(
            value = password,
            onValueChange = { text ->
                if (!busy) onPasswordChange(text)
            },
            label = "统一身份认证密码",
            placeholder = "请输入学校统一身份认证密码",
            enabled = !busy,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(7.dp))
        Text(
            text = "提示：学校统一身份认证密码需同时包含特殊符号、大写字母、小写字母和数字。",
            style = MaterialTheme.typography.bodySmall,
            color = HezhiColors.Titanium,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = helperText,
            style = MaterialTheme.typography.bodySmall,
            color = HezhiColors.Titanium2,
        )
        if (message.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = when (success) {
                    true -> HezhiColors.Jade
                    false -> HezhiColors.Ember
                    null -> HezhiColors.Titanium
                },
            )
        }
        Spacer(Modifier.height(14.dp))
        HezhiPrimaryButton(
            text = if (busy) busyText else buttonText,
            onClick = onSubmit,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
