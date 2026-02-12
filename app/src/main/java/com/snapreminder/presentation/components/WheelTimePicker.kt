package com.snapreminder.presentation.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import java.time.LocalTime
import kotlin.math.abs

private const val VISIBLE_ITEMS = 5
private const val ITEM_HEIGHT_DP = 48

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WheelTimePicker(
    selectedTime: LocalTime,
    onTimeChange: (LocalTime) -> Unit,
    modifier: Modifier = Modifier
) {
    val hours = remember { (0..23).toList() }
    val minutes = remember { (0..59 step 5).toList() }

    // Store hour and minute separately to avoid cross-interference
    var currentHour by remember { mutableIntStateOf(selectedTime.hour) }
    var currentMinute by remember { mutableIntStateOf((selectedTime.minute / 5) * 5) }

    // Update parent only when internal state changes
    val latestOnTimeChange by rememberUpdatedState(onTimeChange)

    LaunchedEffect(currentHour, currentMinute) {
        val newTime = LocalTime.of(currentHour, currentMinute)
        if (newTime != selectedTime) {
            latestOnTimeChange(newTime)
        }
    }

    // Sync from parent when selectedTime changes externally
    LaunchedEffect(selectedTime) {
        val roundedMinute = (selectedTime.minute / 5) * 5
        if (selectedTime.hour != currentHour) {
            currentHour = selectedTime.hour
        }
        if (roundedMinute != currentMinute) {
            currentMinute = roundedMinute
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Hour wheel
            WheelPicker(
                items = hours,
                selectedItem = currentHour,
                onItemSelected = { hour ->
                    currentHour = hour
                },
                formatItem = { String.format("%02d", it) }
            )

            Text(
                text = ":",
                fontSize = 32.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            // Minute wheel
            WheelPicker(
                items = minutes,
                selectedItem = currentMinute,
                onItemSelected = { minute ->
                    currentMinute = minute
                },
                formatItem = { String.format("%02d", it) }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WheelPicker(
    items: List<Int>,
    selectedItem: Int,
    onItemSelected: (Int) -> Unit,
    formatItem: (Int) -> String
) {
    val itemCount = items.size
    val repeatCount = 1000
    val totalItems = itemCount * repeatCount
    val middleIndex = (repeatCount / 2) * itemCount

    val selectedIndex = items.indexOf(selectedItem).coerceAtLeast(0)
    val initialIndex = middleIndex + selectedIndex - VISIBLE_ITEMS / 2

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    // Track if we're programmatically scrolling
    var isProgrammaticScroll by remember { mutableIntStateOf(0) }

    // Calculate center index from scroll position
    fun calculateCenterIndex(): Int {
        val layoutInfo = listState.layoutInfo
        val viewportCenter = layoutInfo.viewportStartOffset +
                (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset) / 2

        return layoutInfo.visibleItemsInfo.minByOrNull { item ->
            abs((item.offset + item.size / 2) - viewportCenter)
        }?.index ?: (listState.firstVisibleItemIndex + VISIBLE_ITEMS / 2)
    }

    // Handle user scrolling - only update when scroll settles
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .filter { !it } // Only when scrolling stops
            .collect {
                if (isProgrammaticScroll > 0) {
                    isProgrammaticScroll--
                    return@collect
                }

                val centerIndex = calculateCenterIndex()
                val actualIndex = centerIndex % itemCount
                val item = items.getOrNull(actualIndex) ?: return@collect

                if (item != selectedItem) {
                    onItemSelected(item)
                }
            }
    }

    // Sync to external selectedItem changes
    LaunchedEffect(selectedItem) {
        val centerIndex = calculateCenterIndex()
        val currentActualIndex = centerIndex % itemCount
        val currentItem = items.getOrNull(currentActualIndex)

        if (currentItem != selectedItem) {
            val newIndex = items.indexOf(selectedItem)
            if (newIndex >= 0) {
                val baseIndex = (centerIndex / itemCount) * itemCount
                val targetIndex = baseIndex + newIndex - VISIBLE_ITEMS / 2
                isProgrammaticScroll++
                listState.animateScrollToItem(targetIndex)
            }
        }
    }

    Box(
        modifier = Modifier
            .width(80.dp)
            .height((ITEM_HEIGHT_DP * VISIBLE_ITEMS).dp),
        contentAlignment = Alignment.Center
    ) {
        // Selection indicator
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(ITEM_HEIGHT_DP.dp)
                .background(
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                    RoundedCornerShape(8.dp)
                )
        )

        LazyColumn(
            state = listState,
            flingBehavior = flingBehavior,
            modifier = Modifier.height((ITEM_HEIGHT_DP * VISIBLE_ITEMS).dp)
        ) {
            items(totalItems) { index ->
                val actualIndex = index % itemCount
                val item = items[actualIndex]

                val centerIndex = calculateCenterIndex()
                val isSelected = index == centerIndex
                val distanceFromCenter = abs(index - centerIndex)

                val alpha = when {
                    distanceFromCenter == 0 -> 1f
                    distanceFromCenter == 1 -> 0.5f
                    distanceFromCenter == 2 -> 0.3f
                    else -> 0.1f
                }

                Box(
                    modifier = Modifier
                        .height(ITEM_HEIGHT_DP.dp)
                        .fillMaxWidth()
                        .alpha(alpha),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = formatItem(item),
                        fontSize = if (isSelected) 28.sp else 20.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected)
                            MaterialTheme.colorScheme.primary
                        else
                            MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
