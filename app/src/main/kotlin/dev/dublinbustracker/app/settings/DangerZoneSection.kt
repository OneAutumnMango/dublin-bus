package dev.dublinbustracker.app.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.dublinbustracker.app.ui.SettingsSection
import dev.dublinbustracker.app.ui.TestTags

/** Actions that load the server or are hard to undo, kept apart (and behind a confirmation) at the bottom of Settings. */
@Composable
fun DangerZoneSection(refresh: ServerRefresh, onRefresh: () -> Unit) {
    var confirming by remember { mutableStateOf(false) }
    val danger = MaterialTheme.colorScheme.error

    SettingsSection(title = "Danger zone") {
        Surface(
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, danger),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Refresh server timetable data", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Your server rebuilds its stops, routes and scheduled times by itself. Use this if scheduled " +
                        "times look wrong or stops are missing. It downloads about 120 MB and keeps the server busy " +
                        "for a minute or two (longer on a Raspberry Pi); live arrivals carry on with the old data " +
                        "until it finishes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = { confirming = true },
                    enabled = refresh != ServerRefresh.Requesting,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = danger),
                    border = BorderStroke(1.dp, danger),
                    modifier = Modifier.fillMaxWidth().testTag(TestTags.SETTINGS_REFRESH_SERVER),
                ) { Text("Refresh server data") }

                when (refresh) {
                    is ServerRefresh.Idle -> Unit
                    is ServerRefresh.Requesting -> CircularProgressIndicator()
                    is ServerRefresh.Started -> Text(
                        "Refresh started. The server is rebuilding in the background.",
                        color = MaterialTheme.colorScheme.primary,
                    )
                    is ServerRefresh.Failed -> Text(refresh.message, color = danger, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text("Refresh the server's data?") },
            text = {
                Text(
                    "This makes your server download and rebuild its timetable data now. It uses a lot of " +
                        "CPU, memory and bandwidth on the server for a minute or two.",
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirming = false
                        onRefresh()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = danger, contentColor = MaterialTheme.colorScheme.onError),
                    modifier = Modifier.testTag(TestTags.SETTINGS_REFRESH_CONFIRM),
                ) { Text("Refresh") }
            },
            dismissButton = { TextButton(onClick = { confirming = false }) { Text("Cancel") } },
        )
    }
}
