package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.remote.CalisthenicsLevel
import com.example.data.remote.UserProfileDoc
import com.example.ui.theme.CoralAlert

@Composable
fun SwitchNameDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    onReturnToLogin: () -> Unit
) {
    var nameInput by remember { mutableStateOf(currentName) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Switch Name / Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Enter a name to switch to (or resume) that local profile on this device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = {
                        nameInput = it.take(40)
                        errorText = null
                    },
                    label = { Text("Athlete Name") },
                    singleLine = true,
                    isError = errorText != null,
                    supportingText = errorText?.let { e -> { Text(e, color = CoralAlert) } },
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(onClick = onReturnToLogin) {
                    Text("Back to Login Screen")
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val clean = nameInput.trim()
                if (clean.length < 2) {
                    errorText = "Enter at least 2 characters."
                } else {
                    onConfirm(clean)
                }
            }) {
                Text("Switch")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MissedWorkoutTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = false
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Missed Workout Check Time") },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Choose the daily time to check if you haven't worked out yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TimePicker(state = state)
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(state.hour, state.minute) }) {
                Text("Save Time")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun EditAbilitiesDialog(
    profile: UserProfileDoc?,
    onDismiss: () -> Unit,
    onSave: (String, CalisthenicsLevel, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit
) {
    var nick by remember { mutableStateOf(profile?.nickname ?: "Athlete") }
    var level by remember { mutableStateOf(CalisthenicsLevel.fromId(profile?.level)) }
    var push by remember { mutableStateOf(profile?.canPushUp ?: false) }
    var sq by remember { mutableStateOf(profile?.canSquat ?: true) }
    var pull by remember { mutableStateOf(profile?.canPullUp ?: false) }
    var plk by remember { mutableStateOf(profile?.canPlank ?: true) }
    var hs by remember { mutableStateOf(profile?.practicedHandstand ?: false) }
    var prior by remember { mutableStateOf(profile?.priorTraining ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Level & Abilities") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = nick, onValueChange = { nick = it }, label = { Text("Nickname") }, singleLine = true)
                CalisthenicsLevel.entries.forEach { lvl ->
                    FilterChip(
                        selected = level == lvl,
                        onClick = { level = lvl },
                        label = { Text(lvl.title) }
                    )
                }
                AbilityRowSwitch("Push-up capable", push) { push = it }
                AbilityRowSwitch("Squat capable", sq) { sq = it }
                AbilityRowSwitch("Pull-up capable", pull) { pull = it }
                AbilityRowSwitch("30s Plank capable", plk) { plk = it }
                AbilityRowSwitch("Handstand practice", hs) { hs = it }
                AbilityRowSwitch("Prior training", prior) { prior = it }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(nick, level, push, sq, pull, plk, hs, prior) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AbilityRowSwitch(
    question: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = question,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f).padding(end = 12.dp)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
