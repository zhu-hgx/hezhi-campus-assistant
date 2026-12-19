package com.hezhi.assistant.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hezhi.assistant.ui.theme.HezhiColors
import com.hezhi.assistant.ui.theme.HezhiPageTokens
import kotlinx.coroutines.flow.distinctUntilChanged

private val HOURS = (0..23).map { "%02d".format(it) }
private val MINUTES = (0..59).map { "%02d".format(it) }

@Composable
fun WheelTimePicker(
    hour: Int,
    minute: Int,
    onHourChange: (Int) -> Unit,
    onMinuteChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WheelNumberPicker(
            values = HOURS,
            selectedIndex = hour.coerceIn(0, 23),
            onSelected = onHourChange,
            modifier = Modifier.width(78.dp),
        )
        Box(modifier = Modifier.width(18.dp), contentAlignment = Alignment.Center) {
            Text(
                text = ":",
                style = MaterialTheme.typography.headlineSmall,
                color = HezhiColors.Titanium,
            )
        }
        WheelNumberPicker(
            values = MINUTES,
            selectedIndex = minute.coerceIn(0, 59),
            onSelected = onMinuteChange,
            modifier = Modifier.width(78.dp),
        )
    }
}

@Composable
private fun WheelNumberPicker(
    values: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val itemHeight = 40.dp
    val safeSelected = selectedIndex.coerceIn(0, values.lastIndex)
    val state = rememberLazyListState(initialFirstVisibleItemIndex = safeSelected)
    val flingBehavior = rememberSnapFlingBehavior(
        lazyListState = state,
        snapPosition = SnapPosition.Start,
    )

    LaunchedEffect(safeSelected) {
        if (state.firstVisibleItemIndex != safeSelected) {
            state.animateScrollToItem(safeSelected)
        }
    }
    LaunchedEffect(state) {
        snapshotFlow { state.isScrollInProgress }
            .distinctUntilChanged()
            .collect { scrolling ->
                if (!scrolling) {
                    val index = state.firstVisibleItemIndex.coerceIn(0, values.lastIndex)
                    if (index != safeSelected) onSelected(index)
                }
            }
    }

    Box(
        modifier = modifier
            .height(itemHeight * 3)
            .clip(RoundedCornerShape(14.dp))
            .background(HezhiPageTokens.CardBackground)
            .border(1.dp, HezhiPageTokens.Border, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(itemHeight)
                .background(HezhiPageTokens.PrimaryButton.copy(alpha = 0.08f)),
        )
        LazyColumn(
            state = state,
            flingBehavior = flingBehavior,
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item { Spacer(Modifier.height(itemHeight).fillMaxWidth()) }
            items(values.size) { index ->
                Box(
                    modifier = Modifier.fillMaxWidth().height(itemHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = values[index],
                        style = MaterialTheme.typography.titleMedium,
                        color = if (index == safeSelected) HezhiColors.Ink else HezhiColors.Titanium2,
                        fontWeight = if (index == safeSelected) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
            item { Spacer(Modifier.height(itemHeight).fillMaxWidth()) }
        }
    }
}
