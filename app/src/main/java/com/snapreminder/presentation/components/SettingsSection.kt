package com.snapreminder.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snapreminder.domain.model.CustomRepeatConfig
import com.snapreminder.domain.model.RepeatType

data class SnoozeOption(val minutes: Int, val label: String)

val snoozeOptions = listOf(
    SnoozeOption(3, "3分"),
    SnoozeOption(5, "5分"),
    SnoozeOption(9, "9分"),
    SnoozeOption(10, "10分"),
    SnoozeOption(15, "15分"),
    SnoozeOption(30, "30分")
)

@Composable
fun SettingsSection(
    selectedSnoozeDuration: Int,
    onSnoozeDurationSelected: (Int) -> Unit,
    selectedRepeatType: RepeatType,
    customRepeatConfig: CustomRepeatConfig?,
    onRepeatTypeSelected: (RepeatType) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSnoozeDialog by remember { mutableStateOf(false) }
    var showRepeatDialog by remember { mutableStateOf(false) }

    // Snooze Dialog
    if (showSnoozeDialog) {
        SnoozePickerDialog(
            selectedDuration = selectedSnoozeDuration,
            onDurationSelected = {
                onSnoozeDurationSelected(it)
                showSnoozeDialog = false
            },
            onDismiss = { showSnoozeDialog = false }
        )
    }

    // Repeat Dialog
    if (showRepeatDialog) {
        RepeatPickerDialog(
            selectedType = selectedRepeatType,
            customRepeatConfig = customRepeatConfig,
            onTypeSelected = {
                onRepeatTypeSelected(it)
                showRepeatDialog = false
            },
            onDismiss = { showRepeatDialog = false }
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Snooze button
        SettingChip(
            icon = Icons.Default.Notifications,
            label = "スヌーズ",
            value = "${selectedSnoozeDuration}分",
            onClick = { showSnoozeDialog = true },
            modifier = Modifier.weight(1f)
        )

        // Repeat button
        SettingChip(
            icon = Icons.Default.Refresh,
            label = "繰り返し",
            value = if (selectedRepeatType == RepeatType.CUSTOM && customRepeatConfig != null) {
                "カスタム"
            } else {
                selectedRepeatType.getDisplayName()
            },
            onClick = { showRepeatDialog = true },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SettingChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(end = 8.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SnoozePickerDialog(
    selectedDuration: Int,
    onDurationSelected: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "スヌーズ時間",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                snoozeOptions.forEach { option ->
                    val isSelected = option.minutes == selectedDuration
                    FilterChip(
                        selected = isSelected,
                        onClick = { onDurationSelected(option.minutes) },
                        label = {
                            Text(
                                text = option.label,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        border = null
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("閉じる")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RepeatPickerDialog(
    selectedType: RepeatType,
    customRepeatConfig: CustomRepeatConfig?,
    onTypeSelected: (RepeatType) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "繰り返し",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RepeatType.entries.forEach { repeatType ->
                        val isSelected = repeatType == selectedType
                        FilterChip(
                            selected = isSelected,
                            onClick = { onTypeSelected(repeatType) },
                            label = {
                                Text(
                                    text = repeatType.getDisplayName(),
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            border = null
                        )
                    }
                }

                // Show custom repeat config if applicable
                if (selectedType == RepeatType.CUSTOM && customRepeatConfig != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = customRepeatConfig.toDisplayString(),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("閉じる")
            }
        }
    )
}
