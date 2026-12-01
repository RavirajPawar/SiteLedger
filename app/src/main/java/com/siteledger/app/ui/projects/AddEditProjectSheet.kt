package com.siteledger.app.ui.projects

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.siteledger.app.data.model.Project
import com.siteledger.app.data.model.ProjectStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditProjectSheet(
    projectToEdit: Project?,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    onDismiss: () -> Unit,
    onSave: (Project) -> Unit
) {
    var name by remember { mutableStateOf(projectToEdit?.name ?: "") }
    var location by remember { mutableStateOf(projectToEdit?.location ?: "") }
    var ownerName by remember { mutableStateOf(projectToEdit?.ownerName ?: "") }

    val initialPhones = projectToEdit?.ownerPhones?.ifEmpty { listOf("") } ?: listOf("")
    val ownerPhones = remember { mutableStateListOf<String>().apply { addAll(initialPhones) } }

    var status by remember { mutableStateOf(projectToEdit?.status ?: ProjectStatus.IN_PROGRESS) }
    var validationError by remember { mutableStateOf<String?>(null) }

    fun validateAndSave() {
        validationError = null
        if (name.isBlank()) {
            validationError = "Project name is required."
            return
        }

        val cleanedPhones = ownerPhones.map { it.trim() }.filter { it.isNotEmpty() }

        val updatedProject = (projectToEdit ?: Project()).copy(
            name = name.trim(),
            location = location.trim(),
            ownerName = ownerName.trim(),
            ownerPhones = cleanedPhones,
            status = status,
            updatedAt = System.currentTimeMillis()
        )
        onSave(updatedProject)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = if (projectToEdit == null) "Add New Site" else "Edit Site Details",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    validationError = null
                },
                label = { Text("Project Name *") },
                placeholder = { Text("e.g. Project A - Wakad Villa") },
                leadingIcon = { Icon(Icons.Default.Work, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("Location / Maps Link") },
                placeholder = { Text("e.g. Wakad, Pune or https://maps.app.goo.gl/...") },
                leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = ownerName,
                onValueChange = { ownerName = it },
                label = { Text("Owner Name") },
                placeholder = { Text("e.g. Mr. Patil") },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Owner Phone Number(s)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            ownerPhones.forEachIndexed { index, phone ->
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { ownerPhones[index] = it },
                        label = { Text("Phone ${index + 1}") },
                        placeholder = { Text("e.g. 9822000000") },
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    if (ownerPhones.size > 1) {
                        IconButton(onClick = { ownerPhones.removeAt(index) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove Phone")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            TextButton(
                onClick = { ownerPhones.add("") },
                modifier = Modifier.align(Alignment.Start)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Another Phone Number")
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Project Status",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ProjectStatus.entries.forEach { statusOption ->
                    FilterChip(
                        selected = status == statusOption,
                        onClick = { status = statusOption },
                        label = { Text(statusOption.label) }
                    )
                }
            }

            if (validationError != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = validationError!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(onClick = onDismiss) {
                    Text("Cancel")
                }
                Spacer(modifier = Modifier.width(12.dp))
                Button(onClick = { validateAndSave() }) {
                    Text(if (projectToEdit == null) "Create Site" else "Save Changes")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
