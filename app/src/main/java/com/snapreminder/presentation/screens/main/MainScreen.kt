package com.snapreminder.presentation.screens.main

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.snapreminder.R
import com.snapreminder.presentation.components.CustomRepeatDialog
import com.snapreminder.presentation.components.EditReminderDialog
import com.snapreminder.presentation.components.HorizontalDatePicker
import com.snapreminder.presentation.components.MemoInput
import com.snapreminder.presentation.components.ReminderItem
import com.snapreminder.presentation.components.ScheduleSummary
import com.snapreminder.presentation.components.SettingsSection
import com.snapreminder.presentation.components.WheelTimePicker
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    onNavigateToSettings: () -> Unit = {},
    viewModel: MainViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    // Notification permission for Android 13+
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permission = Manifest.permission.POST_NOTIFICATIONS
            if (ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED) {
                permissionLauncher.launch(permission)
            }
        }
    }

    LaunchedEffect(uiState.error) {
        uiState.error?.let { error ->
            snackbarHostState.showSnackbar(error)
            viewModel.onAction(MainAction.DismissError)
        }
    }

    // Edit reminder dialog
    uiState.editingReminder?.let { reminder ->
        EditReminderDialog(
            reminder = reminder,
            onSave = { title, scheduledAt, repeatType, customRepeatConfig, snoozeDuration ->
                viewModel.onAction(MainAction.SaveEditReminder(title, scheduledAt, repeatType, customRepeatConfig, snoozeDuration))
            },
            onDismiss = { viewModel.onAction(MainAction.CloseEditDialog) }
        )
    }

    // Custom repeat dialog
    if (uiState.showCustomRepeatDialog) {
        CustomRepeatDialog(
            initialConfig = uiState.customRepeatConfig,
            onConfirm = { config ->
                viewModel.onAction(MainAction.SetCustomRepeatConfig(config))
            },
            onDismiss = { viewModel.onAction(MainAction.HideCustomRepeatDialog) }
        )
    }

    // Date picker dialog
    if (uiState.showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = uiState.selectedDate
                .atStartOfDay(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        )

        DatePickerDialog(
            onDismissRequest = { viewModel.onAction(MainAction.HideDatePicker) },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val date = Instant.ofEpochMilli(millis)
                                .atZone(ZoneId.systemDefault())
                                .toLocalDate()
                            viewModel.onAction(MainAction.SelectDate(date))
                        }
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.onAction(MainAction.HideDatePicker) }) {
                    Text("キャンセル")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(top = 16.dp, bottom = 4.dp, start = 20.dp, end = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    IconButton(
                        onClick = onNavigateToSettings,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "設定",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }

            // Horizontal date picker
            item {
                HorizontalDatePicker(
                    selectedDate = uiState.selectedDate,
                    onDateSelected = { viewModel.onAction(MainAction.SelectDate(it)) },
                    onCalendarClick = { viewModel.onAction(MainAction.ShowDatePicker) }
                )
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }

            // Wheel time picker
            item {
                WheelTimePicker(
                    selectedTime = uiState.selectedTime,
                    onTimeChange = { viewModel.onAction(MainAction.SelectTime(it)) }
                )
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }

            // Settings section (snooze + repeat) - compact chips
            item {
                SettingsSection(
                    selectedSnoozeDuration = uiState.snoozeDuration,
                    onSnoozeDurationSelected = { viewModel.onAction(MainAction.SelectSnoozeDuration(it)) },
                    selectedRepeatType = uiState.repeatType,
                    customRepeatConfig = uiState.customRepeatConfig,
                    onRepeatTypeSelected = { viewModel.onAction(MainAction.SelectRepeatType(it)) }
                )
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }

            // Memo input (optional)
            item {
                MemoInput(
                    value = uiState.reminderText,
                    onValueChange = { viewModel.onAction(MainAction.UpdateText(it)) }
                )
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }

            // Schedule summary
            item {
                ScheduleSummary(
                    selectedDate = uiState.selectedDate,
                    selectedTime = uiState.selectedTime
                )
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }

            // Create button
            item {
                Button(
                    onClick = { viewModel.onAction(MainAction.CreateReminder) },
                    enabled = !uiState.isLoading,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = "セットする",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }

            // Reminder list header
            if (uiState.reminders.isNotEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.upcoming_reminders),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                }

                items(
                    items = uiState.reminders,
                    key = { it.id }
                ) { reminder ->
                    ReminderItem(
                        reminder = reminder,
                        onDelete = { viewModel.onAction(MainAction.DeleteReminder(reminder.id)) },
                        onClick = { viewModel.onAction(MainAction.OpenEditDialog(reminder)) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
