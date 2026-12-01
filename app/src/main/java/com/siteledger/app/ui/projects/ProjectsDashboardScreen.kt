package com.siteledger.app.ui.projects

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.siteledger.app.auth.AuthViewModel
import com.siteledger.app.data.model.Project
import com.siteledger.app.data.model.ProjectStatus
import com.siteledger.app.ui.auth.ChangePasswordDialog
import com.siteledger.app.ui.theme.SiteLedgerColors
import com.siteledger.app.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectsDashboardScreen(
    projectsViewModel: ProjectsViewModel,
    authViewModel: AuthViewModel,
    onProjectClick: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val uiState by projectsViewModel.uiState.collectAsStateWithLifecycle()
    val authState by authViewModel.uiState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    var showMenu by remember { mutableStateOf(false) }
    var showAddEditSheet by remember { mutableStateOf(false) }
    var projectToEdit by remember { mutableStateOf<Project?>(null) }
    var projectToDelete by remember { mutableStateOf<Project?>(null) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showSignOutConfirmDialog by remember { mutableStateOf(false) }

    val displayMessage = uiState.statusMessage ?: uiState.errorMessage ?: authState.statusMessage ?: authState.errorMessage
    LaunchedEffect(displayMessage) {
        if (displayMessage != null) {
            snackbarHostState.showSnackbar(displayMessage)
            projectsViewModel.clearMessages()
            authViewModel.clearMessages()
        }
    }

    fun shareBackupJson() {
        val uri = projectsViewModel.getBackupShareUri()
        if (uri != null) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share SiteLedger Backup JSON"))
        } else {
            projectsViewModel.triggerBackup()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("SiteLedger", fontWeight = FontWeight.Bold)
                        Text(
                            text = "Construction Cashbook",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                actions = {
                    IconButton(onClick = { shareBackupJson() }) {
                        Icon(Icons.Default.CloudDownload, contentDescription = "Backup JSON")
                    }
                    IconButton(onClick = { showMenu = !showMenu }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Menu")
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Change Password") },
                            onClick = {
                                showMenu = false
                                showChangePasswordDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Backup Status & Share") },
                            onClick = {
                                showMenu = false
                                showBackupDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Sign Out") },
                            onClick = {
                                showMenu = false
                                showSignOutConfirmDialog = true
                            }
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    projectToEdit = null
                    showAddEditSheet = true
                },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Construction Site")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Search Bar
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = { projectsViewModel.setSearchQuery(it) },
                placeholder = { Text("Search sites by name, location, owner...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { projectsViewModel.setSearchQuery("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            // Status Filter Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                item {
                    FilterChip(
                        selected = uiState.selectedStatusFilter == null,
                        onClick = { projectsViewModel.setStatusFilter(null) },
                        label = { Text("All") }
                    )
                }
                items(ProjectStatus.entries) { statusOption ->
                    FilterChip(
                        selected = uiState.selectedStatusFilter == statusOption,
                        onClick = { projectsViewModel.setStatusFilter(statusOption) },
                        label = { Text(statusOption.label) }
                    )
                }
            }

            // Project List or Loading / Empty States
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (uiState.filteredProjects.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (uiState.searchQuery.isNotBlank() || uiState.selectedStatusFilter != null) {
                            "No construction sites match your filter."
                        } else {
                            "No sites yet. Tap + to add your first construction site."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    items(uiState.filteredProjects, key = { it.project.id }) { item ->
                        ProjectCard(
                            item = item,
                            onClick = { onProjectClick(item.project.id) },
                            onEdit = {
                                projectToEdit = item.project
                                showAddEditSheet = true
                            },
                            onDelete = {
                                projectToDelete = item.project
                            }
                        )
                    }
                }
            }
        }
    }

    // Add/Edit Bottom Sheet
    if (showAddEditSheet) {
        AddEditProjectSheet(
            projectToEdit = projectToEdit,
            onDismiss = { showAddEditSheet = false },
            onSave = { updatedProject ->
                projectsViewModel.saveProject(updatedProject)
                showAddEditSheet = false
            }
        )
    }

    // Delete Confirmation Dialog
    if (projectToDelete != null) {
        AlertDialog(
            onDismissRequest = { projectToDelete = null },
            title = { Text("Delete Site?") },
            text = { Text("Are you sure you want to delete '${projectToDelete?.name}'? All transactions recorded under this site will also be permanently removed.") },
            confirmButton = {
                Button(
                    onClick = {
                        projectToDelete?.id?.let { projectsViewModel.deleteProject(it) }
                        projectToDelete = null
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { projectToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Backup Inspector Dialog
    if (showBackupDialog) {
        BackupInspectorDialog(
            lastBackupTimestamp = uiState.lastBackupTimestamp,
            fileSizeBytes = uiState.backupFileSizeBytes,
            onDismiss = { showBackupDialog = false },
            onTriggerBackup = { projectsViewModel.triggerBackup() },
            onShareBackup = { shareBackupJson() }
        )
    }

    // Change Password Dialog
    if (showChangePasswordDialog) {
        ChangePasswordDialog(
            isLoading = authState.isLoading,
            errorMessage = authState.errorMessage,
            statusMessage = authState.statusMessage,
            onDismiss = { showChangePasswordDialog = false },
            onChangePassword = { currentPass, newPass ->
                authViewModel.changePassword(currentPass, newPass) {
                    showChangePasswordDialog = false
                }
            }
        )
    }

    // Sign Out Confirmation Dialog
    if (showSignOutConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirmDialog = false },
            title = { Text("Sign Out?") },
            text = { Text("Are you sure you want to sign out from SiteLedger?") },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutConfirmDialog = false
                        onSignOut()
                    }
                ) {
                    Text("Sign Out")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun ProjectCard(
    item: ProjectWithSummary,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val project = item.project
    val summary = item.summary

    val statusColor = when (project.status) {
        ProjectStatus.IN_PROGRESS -> SiteLedgerColors.statusInProgress
        ProjectStatus.ON_HOLD -> SiteLedgerColors.statusOnHold
        ProjectStatus.COMPLETED -> SiteLedgerColors.statusCompleted
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header: Name + Status Badge
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = project.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = statusColor.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = project.status.label.uppercase(),
                        color = statusColor,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Location
            if (project.location.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable {
                            val loc = project.location
                            val intent = if (loc.startsWith("http://") || loc.startsWith("https://")) {
                                Intent(Intent.ACTION_VIEW, Uri.parse(loc))
                            } else {
                                Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(loc)}"))
                            }
                            context.startActivity(intent)
                        }
                        .padding(vertical = 2.dp)
                ) {
                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = "Location",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = project.location,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Owner Name & Phone(s)
            if (project.ownerName.isNotBlank() || project.ownerPhones.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = "Owner",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = project.ownerName.ifBlank { "Owner" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    project.ownerPhones.forEach { phone ->
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable {
                                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                                context.startActivity(dialIntent)
                            }
                        ) {
                            Icon(
                                Icons.Default.Call,
                                contentDescription = "Call",
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = phone,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Financial Summary Card
            val isNetProfit = summary.netProfitLoss >= 0
            val pnlColor = if (isNetProfit) SiteLedgerColors.income else SiteLedgerColors.outgoing
            val pnlContainer = if (isNetProfit) SiteLedgerColors.incomeContainer else SiteLedgerColors.outgoingContainer

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = pnlContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Column {
                        Text(
                            text = if (isNetProfit) "Net Profit" else "Net Loss",
                            style = MaterialTheme.typography.labelSmall,
                            color = pnlColor
                        )
                        Text(
                            text = Formatters.formatCurrency(summary.netProfitLoss, showSign = true),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = pnlColor
                        )
                    }

                    Row {
                        Text(
                            text = "In: ${Formatters.formatCompactCurrency(summary.totalIncome)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SiteLedgerColors.income,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Out: ${Formatters.formatCompactCurrency(summary.totalOutgoing)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SiteLedgerColors.outgoing,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Footer: Timestamp + Edit & Delete Buttons
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Updated: ${Formatters.formatDateOrRelative(project.updatedAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Site", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Site", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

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
                    text = "SiteLedger automatically overwrites 'siteledger_backup.json' on every project or transaction write operation.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Last Backed Up: $backupTimeStr",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "File Size: $sizeStr",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onShareBackup()
                onDismiss()
            }) {
                Text("Share JSON")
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
