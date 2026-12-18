package com.hezhi.assistant.ui

import android.graphics.Color as AndroidColor
import android.view.ViewGroup
import android.widget.NumberPicker
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.hezhi.assistant.ui.theme.HezhiColors
import java.time.LocalDate
import java.time.YearMonth

private val CN_WEEKDAYS = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

@Composable
fun DateJumpSheet(
    initial: LocalDate,
    showLunar: Boolean,
    onShowLunarChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit,
) {
    val startYear = 1900
    val endYear = 2100
    var year by remember(initial) { mutableIntStateOf(initial.year.coerceIn(startYear, endYear)) }
    var month by remember(initial) { mutableIntStateOf(initial.monthValue) }
    var day by remember(initial) { mutableIntStateOf(initial.dayOfMonth) }
    val maxDay = YearMonth.of(year, month).lengthOfMonth()
    LaunchedEffect(year, month, maxDay) {
        if (day > maxDay) day = maxDay
    }
    val weekLabel = CN_WEEKDAYS[LocalDate.of(year, month, day.coerceAtMost(maxDay)).dayOfWeek.value - 1]

    RevealPageScaffold(
        title = "跳转指定日期",
        onClose = onDismiss,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
            Text(
                "${year}年${month}月${day.coerceAtMost(maxDay)}日 $weekLabel",
                style = MaterialTheme.typography.bodyMedium,
                color = HezhiColors.Titanium,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "农历",
                    style = MaterialTheme.typography.titleMedium,
                    color = HezhiColors.Ink,
                    modifier = Modifier.weight(1f),
                )
                Switch(checked = showLunar, onCheckedChange = onShowLunarChange)
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().height(180.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WheelColumn(
                    values = (startYear..endYear).map { "${it}年" },
                    selectedIndex = year - startYear,
                    onSelected = { year = startYear + it },
                    modifier = Modifier.weight(1f),
                )
                WheelColumn(
                    values = (1..12).map { "${it}月" },
                    selectedIndex = month - 1,
                    onSelected = { month = it + 1 },
                    modifier = Modifier.weight(1f),
                )
                WheelColumn(
                    values = (1..maxDay).map { "${it}日" },
                    selectedIndex = (day - 1).coerceIn(0, maxDay - 1),
                    onSelected = { day = it + 1 },
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HezhiSecondaryButton(
                    text = "取消",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                HezhiPrimaryButton(
                    text = "确定",
                    onClick = { onConfirm(LocalDate.of(year, month, day.coerceAtMost(maxDay))) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
}

@Composable
private fun WheelColumn(
    values: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        modifier = modifier.height(180.dp),
        factory = { context ->
            NumberPicker(context).apply {
                descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                setBackgroundColor(AndroidColor.TRANSPARENT)
                minValue = 0
                maxValue = (values.size - 1).coerceAtLeast(0)
                displayedValues = values.toTypedArray()
                wrapSelectorWheel = false
                value = selectedIndex.coerceIn(0, (values.size - 1).coerceAtLeast(0))
                setOnValueChangedListener { _, _, newValue -> onSelected(newValue) }
            }
        },
        update = { picker ->
            if (picker.maxValue != values.lastIndex) {
                picker.displayedValues = null
                picker.maxValue = values.lastIndex
                picker.displayedValues = values.toTypedArray()
            }
            val array = values.toTypedArray()
            if (picker.displayedValues?.contentEquals(array) != true) picker.displayedValues = array
            val target = selectedIndex.coerceIn(0, values.lastIndex.coerceAtLeast(0))
            if (picker.value != target) picker.value = target
            picker.setOnValueChangedListener { _, _, newValue -> onSelected(newValue) }
        },
    )
}
