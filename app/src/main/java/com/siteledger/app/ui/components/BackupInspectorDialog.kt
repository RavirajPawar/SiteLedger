package com.siteledger.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.siteledger.app.util.Formatters

@Composable
fun BackupInspectorDialog(
    lastBackupTimestamp: Long?,
    fileSizeBytes: Long,
    onDismiss: () -> Unit,
    onTriggerBackup: () -> Unit,
    onShareBackup: () -> Unit
) {
    val backupTimeStr = if (lastBackupTimestamp != null) {
        Formatters.formatDateOrRelative(lastBackupTimestamp)
    } else {
        "No backup generated yet"
    }
    val kb = fileSizeBytes / 1024.0
    val sizeStr = if (fileSizeBytes > 0) String.format("%.1f KB", kb) else "0 KB"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Local JSON Backup Status") },
        text = {
            Column {
                Text(
                    text = "SiteLedger automatically overwrites 'siteledger_backup.json' on every site or transaction write operation.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Last Backed Up: $backupTimeStr",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "File Size: $sizeStr",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Storage: App External Documents Directory",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onShareBackup()
                onDismiss()
            }) {
                Text("Share / Export JSON")
            }
        },
        dismissButton = {
            Row {
                OutlinedButton(onClick = {
                    onTriggerBackup()
                }) {
                    Text("Backup Now")
                }
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(onClick = onDismiss) {
                    Text("Close")
                }
            }
        }
    )
}
