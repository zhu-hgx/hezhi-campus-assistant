package com.hezhi.assistant.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.hezhi.assistant.SampleData
import com.hezhi.assistant.ui.theme.HezhiColors
import com.hezhi.assistant.update.AppUpdateInfo
import java.util.Locale

@Composable
fun UpdateAvailableDialog(
    update: AppUpdateInfo,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sizeText = update.sizeBytes?.let {
        String.format(Locale.US, "%.1f MB", it / 1024.0 / 1024.0)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "发现新版本 v${update.versionName}",
                color = HezhiColors.Ink,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = "当前版本 v${SampleData.VERSION}" + if (sizeText != null) " · 安装包约 $sizeText" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium,
                )
                if (update.notes.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "更新内容",
                        style = MaterialTheme.typography.labelLarge,
                        color = HezhiColors.Ink,
                    )
                    Spacer(Modifier.height(4.dp))
                    update.notes.forEach { note ->
                        Text(
                            text = "· $note",
                            style = MaterialTheme.typography.bodySmall,
                            color = HezhiColors.Titanium,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "将打开官网下载页，你可选择线路下载 APK；安装仍需系统确认。",
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium2,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (openUpdatePage(context, update.downloadPageUrl)) onDismiss()
                },
            ) {
                Text("去下载", color = HezhiColors.Jade)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("稍后", color = HezhiColors.Titanium)
            }
        },
        containerColor = androidx.compose.ui.graphics.Color.White,
    )
}

private fun openUpdatePage(context: Context, url: String): Boolean {
    return runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
        true
    }.getOrElse {
        Toast.makeText(context, "没有可用的浏览器，请手动打开项目主页", Toast.LENGTH_SHORT).show()
        false
    }
}
