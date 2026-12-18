package com.hezhi.assistant.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hezhi.assistant.MainViewModel
import com.hezhi.assistant.SampleData
import com.hezhi.assistant.diagnostics.DiagnosticReport
import com.hezhi.assistant.selftest.SelfTestReport
import com.hezhi.assistant.ui.theme.HezhiColors

@Composable
fun AboutSheet(
    viewModel: MainViewModel,
    onDismiss: () -> Unit,
) {
    val busy by viewModel.selfTestBusy.collectAsState()
    val report by viewModel.selfTestReport.collectAsState()
    val error by viewModel.selfTestError.collectAsState()
    val diagBusy by viewModel.diagBusy.collectAsState()
    val diagReport by viewModel.diagReport.collectAsState()
    val diagError by viewModel.diagError.collectAsState()
    val context = LocalContext.current
    var showRaw by remember { mutableStateOf(false) }

    RevealPageScaffold(title = "关于 / 说明", onClose = onDismiss) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(HezhiColors.Ink),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "合",
                        style = MaterialTheme.typography.titleLarge,
                        color = HezhiColors.Jade,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = SampleData.APP_NAME,
                        style = MaterialTheme.typography.titleLarge,
                        color = HezhiColors.Ink,
                    )
                    Text(
                        text = "v${SampleData.VERSION} · Kotlin + Jetpack Compose",
                        style = MaterialTheme.typography.bodySmall,
                        color = HezhiColors.Titanium,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            GlassCard(contentPadding = PaddingValues(16.dp)) {
                AboutLine(
                    icon = Icons.Rounded.School,
                    text = "学校标识：${SampleData.SCHOOL}",
                )
                Spacer(Modifier.height(8.dp))
                AboutLine(
                    icon = Icons.Rounded.Info,
                    text = "教务同步+图片导入课程表、教务中心（成绩/考试/调课/空闲教室）、学习通待办、取件码、平台身份码（淘宝 / 拼多多）。快递平台中心接入五平台包裹/取件码；生活页接入胖乖生活（余额/账单/远程结束/小票充值/原生洗衣机）、云运动只读（目标/次数/成绩）和银通物联二维码支付。",
                )
                Spacer(Modifier.height(8.dp))
                AboutLine(
                    icon = Icons.Rounded.CheckCircle,
                    text = "数据只保存在本机；没有自建后端，不上传课表、取件码或身份码。学习通只保存会话 Cookie，不保存密码。",
                )
                Spacer(Modifier.height(8.dp))
                AboutLine(
                    icon = Icons.Rounded.CheckCircle,
                    text = "学习通只做只读待办同步；作业、签到、考试请在你本人的学习通官方页面完成。",
                )
                Spacer(Modifier.height(8.dp))
                AboutLine(
                    icon = Icons.Rounded.CheckCircle,
                    text = "云运动只做只读查询（目标、记录、成绩），不会开始、上传或结束跑步；胖乖生活启动设备需要二次确认，可能产生后付或小票扣减。两个模块的会话 token 同样加密保存在本机，不保存密码或短信验证码。",
                )
                Spacer(Modifier.height(8.dp))
                AboutLine(
                    icon = Icons.Rounded.CheckCircle,
                    text = "快递平台登录后的 Cookie / 会话用 Android Keystore 加密保存在本机。扫描短信与读取通知均需你主动授权，可拒绝；拒绝后仍可用运单号查询与平台账号登录。",
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = "主界面 UI 设计参考 komako-workshop/stringers 的 Apple Liquid Glass 规范（MIT）；悬浮底栏的弹簧、时序与缓动参考 Stringers Motion 的 Liquid Glass Floating Tab Bar 样例；快递平台中心与五平台数据层移植自 zzhouse666/nigong-HAUTers（MIT），界面照其开源实现并适配本应用；学习通协议参考 xuexitong-cli（MIT）；校园助手功能布局参考 SchedR（MIT）。本应用为非官方工具。",
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium2,
            )

            Spacer(Modifier.height(16.dp))
            Text(
                text = "自检和诊断已移到右下角圆钮 → 设置。",
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium2,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "自检说明：真实学习通账号登录与官方提交需要用户本人凭据，因此自检中的完成状态使用本地演示任务验证；真实待办拉取可在「学习」页登录后刷新。",
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium2,
            )
        }
}


@Composable
fun DiagnosticsGroup(viewModel: MainViewModel) {
    val busy by viewModel.selfTestBusy.collectAsState()
    val report by viewModel.selfTestReport.collectAsState()
    val error by viewModel.selfTestError.collectAsState()
    val diagBusy by viewModel.diagBusy.collectAsState()
    val diagReport by viewModel.diagReport.collectAsState()
    val diagError by viewModel.diagError.collectAsState()
    val context = LocalContext.current
    var showRaw by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth()) {
            GlassCard(contentPadding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "三项功能自检",
                            style = MaterialTheme.typography.titleMedium,
                            color = HezhiColors.Ink,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "在隔离目录中从干净状态验证课表、学习通与本地持久化；不会改动你的真实数据。快递平台、胖乖生活和云运动依赖真实账号，需手动验证。",
                            style = MaterialTheme.typography.bodySmall,
                            color = HezhiColors.Titanium,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HezhiPrimaryButton(
                        text = if (busy) "正在自检…" else "运行自检",
                        onClick = viewModel::runSelfTest,
                        enabled = !busy,
                        icon = Icons.Rounded.FactCheck,
                    )
                    if (busy) {
                        Spacer(Modifier.width(12.dp))
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = HezhiColors.Jade,
                        )
                    }
                }
                if (!error.isNullOrBlank()) {
                    Spacer(Modifier.height(12.dp))
                    CalloutBox(error!!, tone = CalloutTone.Error)
                }
                if (report != null) {
                    Spacer(Modifier.height(14.dp))
                    SelfTestSummary(
                        report = report!!,
                        showRaw = showRaw,
                        onToggleRaw = { showRaw = !showRaw },
                        onCopy = {
                            copyReport(context, report!!)
                        },
                        onExport = {
                            exportReport(context, report!!)
                        },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            GlassCard(contentPadding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "一键诊断",
                            style = MaterialTheme.typography.titleMedium,
                            color = HezhiColors.Ink,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "收集应用/设备/WebView 版本、各模块登录态、网络可达性和最近错误，方便把问题发出来排查。不会上传，不改登录态；不含 token、密码、验证码。",
                            style = MaterialTheme.typography.bodySmall,
                            color = HezhiColors.Titanium,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HezhiPrimaryButton(
                        text = if (diagBusy) "正在诊断…" else "一键诊断",
                        onClick = viewModel::runDiagnostics,
                        enabled = !diagBusy,
                    )
                    if (diagBusy) {
                        Spacer(Modifier.width(12.dp))
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = HezhiColors.Jade,
                        )
                    }
                }
                if (!diagError.isNullOrBlank()) {
                    Spacer(Modifier.height(12.dp))
                    CalloutBox(diagError!!, tone = CalloutTone.Error)
                }
                diagReport?.let { diagnostic ->
                    Spacer(Modifier.height(12.dp))
                    CalloutBox("诊断完成。可复制或导出完整报告；报告仅保存在本机。", tone = CalloutTone.Success)
                    Spacer(Modifier.height(8.dp))
                    GlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(12.dp),
                    ) {
                        Text(
                            text = diagnostic.text,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = HezhiColors.Titanium,
                            maxLines = 30,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { copyDiagnosticReport(context, diagnostic) }) {
                            Text(
                                "复制诊断报告",
                                style = MaterialTheme.typography.labelMedium,
                                color = HezhiColors.Ink,
                            )
                        }
                        TextButton(onClick = { exportDiagnosticReport(context, diagnostic) }) {
                            Text(
                                "导出到下载/DSH-Go",
                                style = MaterialTheme.typography.labelMedium,
                                color = HezhiColors.Ink,
                            )
                        }
                    }
                }
            }
    }
}

private fun copyDiagnosticReport(context: Context, report: DiagnosticReport) {
    val cm = context.getSystemService(ClipboardManager::class.java)
    cm?.setPrimaryClip(ClipData.newPlainText("合职助手一键诊断", report.text))
    Toast.makeText(context, "诊断报告已复制到剪贴板", Toast.LENGTH_SHORT).show()
}

private fun exportDiagnosticReport(context: Context, report: DiagnosticReport) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
        Toast.makeText(context, "当前系统版本不支持直接导出到下载目录", Toast.LENGTH_SHORT).show()
        return
    }
    runCatching {
        val name = "hezhi-diagnostics-${report.generatedAt}.txt"
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/DSH-Go")
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: error("无法创建下载文件")
        resolver.openOutputStream(uri)?.use { out ->
            out.write(report.text.toByteArray(Charsets.UTF_8))
        } ?: error("无法打开下载文件")
        Toast.makeText(context, "已导出：Download/DSH-Go/$name", Toast.LENGTH_LONG).show()
    }.onFailure {
        Toast.makeText(context, "导出失败：${it.message ?: "未知错误"}", Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun AboutLine(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = HezhiColors.Titanium,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = HezhiColors.Titanium,
        )
    }
}

@Composable
private fun SelfTestSummary(
    report: SelfTestReport,
    showRaw: Boolean,
    onToggleRaw: () -> Unit,
    onCopy: () -> Unit,
    onExport: () -> Unit,
) {
    CalloutBox(
        text = if (report.passed) "自检通过：${report.checks.count { it.passed }}/${report.checks.size} 项通过（${report.elapsedMs} ms）"
        else "自检存在失败项：${report.checks.count { !it.passed }} 项未通过",
        tone = if (report.passed) CalloutTone.Success else CalloutTone.Error,
    )
    Spacer(Modifier.height(10.dp))
    report.checks.forEach { check ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 5.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = if (check.passed) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = if (check.passed) HezhiColors.Jade else HezhiColors.Ember,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(16.dp),
            )
            Spacer(Modifier.width(7.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = check.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = HezhiColors.Ink,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = check.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = HezhiColors.Titanium,
                )
            }
        }
    }
    if (report.notes.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        report.notes.forEach { note ->
            Text(
                text = "· $note",
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium2,
                modifier = Modifier.padding(bottom = 2.dp),
            )
        }
    }
    TextButton(onClick = onToggleRaw) {
        Text(
            text = if (showRaw) "收起 OCR 原文" else "查看 OCR 原文",
            style = MaterialTheme.typography.labelLarge,
            color = HezhiColors.Ink,
        )
    }
    if (showRaw) {
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(12.dp),
        ) {
            Text(
                text = report.rawOcrText.ifBlank { "（没有 OCR 原文）" },
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium,
            )
        }
        Spacer(Modifier.height(8.dp))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = onCopy) {
            Text("复制报告 JSON", style = MaterialTheme.typography.labelMedium, color = HezhiColors.Ink)
        }
        TextButton(onClick = onExport) {
            Text("导出到下载/DSH-Go", style = MaterialTheme.typography.labelMedium, color = HezhiColors.Ink)
        }
    }
    Text(
        text = "报告路径：${report.reportPath}",
        style = MaterialTheme.typography.bodySmall,
        color = HezhiColors.Titanium2,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

private fun copyReport(context: Context, report: SelfTestReport) {
    val cm = context.getSystemService(ClipboardManager::class.java)
    val json = report.toJson().toString(2)
    cm?.setPrimaryClip(ClipData.newPlainText("合职助手自检报告", json))
    Toast.makeText(context, "自检报告 JSON 已复制到剪贴板", Toast.LENGTH_SHORT).show()
}

private fun exportReport(context: Context, report: SelfTestReport) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
        Toast.makeText(context, "当前系统版本不支持直接导出到下载目录", Toast.LENGTH_SHORT).show()
        return
    }
    runCatching {
        val name = "hezhi-selftest-${report.finishedAt}.json"
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/DSH-Go")
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: error("无法创建下载文件")
        resolver.openOutputStream(uri)?.use { out ->
            out.write(report.toJson().toString(2).toByteArray(Charsets.UTF_8))
        } ?: error("无法打开下载文件")
        Toast.makeText(context, "已导出：Download/DSH-Go/$name", Toast.LENGTH_LONG).show()
    }.onFailure {
        Toast.makeText(context, "导出失败：${it.message ?: "未知错误"}", Toast.LENGTH_SHORT).show()
    }
}
