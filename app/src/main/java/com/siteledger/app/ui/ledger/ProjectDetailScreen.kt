package com.siteledger.app.ui.ledger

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.siteledger.app.data.model.Project
import com.siteledger.app.data.model.ProjectFinancialSummary
import com.siteledger.app.data.model.ProjectStatus
import com.siteledger.app.data.model.Transaction
import com.siteledger.app.data.model.TransactionType
import com.siteledger.app.ui.projects.AddEditProjectSheet
import com.siteledger.app.ui.projects.ProjectsViewModel
import com.siteledger.app.ui.theme.SiteLedgerColors
import com.siteledger.app.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectDetailScreen(
    detailViewModel: ProjectDetailViewModel,
    projectsViewModel: ProjectsViewModel,
    onBack: () -> Unit
) {
    val uiState by detailViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showAddEditTxnSheet by remember { mutableStateOf(false) }
    var txnToEdit by remember { mutableStateOf<Transaction?>(null) }
    var txnToDelete by remember { mutableStateOf<Transaction?>(null) }
    var showEditProjectSheet by remember { mutableStateOf(false) }

    val displayMessage = uiState.statusMessage ?: uiState.errorMessage
    LaunchedEffect(displayMessage) {
        if (displayMessage != null) {
            snackbarHostState.showSnackbar(displayMessage)
            detailViewModel.clearMessages()
        }
    }

    val project = uiState.project

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = project?.name ?: "Project Ledger",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge
                        )
                        if (project != null) {
                            Text(
                                text = "Status: ${project.status.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (project != null) {
                        IconButton(onClick = { showEditProjectSheet = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Site Details")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    txnToEdit = null
                    showAddEditTxnSheet = true
                },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Log Transaction")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Pinned Financial Insights Card
            FinancialInsightsCard(
                summary = uiState.summary,
                modifier = Modifier.padding(16.dp)
            )

            // Search Bar
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = { detailViewModel.setSearchQuery(it) },
                placeholder = { Text("Search transactions by party, category, note...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { detailViewModel.setSearchQuery("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )

            // Transaction Type Filter Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                item {
                    FilterChip(
                        selected = uiState.selectedTypeFilter == null,
                        onClick = { detailViewModel.setTypeFilter(null) },
                        label = { Text("All Transactions") }
                    )
                }
                item {
                    FilterChip(
                        selected = uiState.selectedTypeFilter == TransactionType.OUTGOING,
                        onClick = { detailViewModel.setTypeFilter(TransactionType.OUTGOING) },
                        label = { Text("Outgoing (Expense)") }
                    )
                }
                item {
                    FilterChip(
                        selected = uiState.selectedTypeFilter == TransactionType.INCOME,
                        onClick = { detailViewModel.setTypeFilter(TransactionType.INCOME) },
                        label = { Text("Income (Receipt)") }
                    )
                }
            }

            // Transaction List
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (uiState.filteredTransactions.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (uiState.searchQuery.isNotBlank() || uiState.selectedTypeFilter != null) {
                            "No transactions match your search filter."
                        } else {
                            "No transactions recorded yet. Tap + to log an expense or payment."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    items(uiState.filteredTransactions, key = { it.id }) { txn ->
                        TransactionRow(
                            transaction = txn,
                            onClick = {
                                txnToEdit = txn
                                showAddEditTxnSheet = true
                            },
                            onDelete = {
                                txnToDelete = txn
                            }
                        )
                    }
                }
            }
        }
    }

    // Add / Edit Transaction Sheet
    if (showAddEditTxnSheet) {
        AddEditTransactionSheet(
            projectId = detailViewModel.projectId,
            transactionToEdit = txnToEdit,
            onDismiss = { showAddEditTxnSheet = false },
            onSave = { updatedTxn ->
                detailViewModel.saveTransaction(updatedTxn)
                showAddEditTxnSheet = false
            }
        )
    }

    // Edit Project Sheet
    if (showEditProjectSheet && project != null) {
        AddEditProjectSheet(
            projectToEdit = project,
            onDismiss = { showEditProjectSheet = false },
            onSave = { updatedProject ->
                projectsViewModel.saveProject(updatedProject)
                showEditProjectSheet = false
            }
        )
    }

    // Delete Transaction Confirmation Dialog
    if (txnToDelete != null) {
        AlertDialog(
            onDismissRequest = { txnToDelete = null },
            title = { Text("Delete Transaction?") },
            text = { Text("Are you sure you want to delete this transaction record of ${Formatters.formatCurrency(txnToDelete!!.amount)}?") },
            confirmButton = {
                Button(
                    onClick = {
                        txnToDelete?.id?.let { detailViewModel.deleteTransaction(it) }
                        txnToDelete = null
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { txnToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun FinancialInsightsCard(
    summary: ProjectFinancialSummary,
    modifier: Modifier = Modifier
) {
    val isNetProfit = summary.netProfitLoss >= 0
    val pnlColor = if (isNetProfit) SiteLedgerColors.income else SiteLedgerColors.outgoing
    val pnlContainer = if (isNetProfit) SiteLedgerColors.incomeContainer else SiteLedgerColors.outgoingContainer

    val spendRatio = if (summary.totalIncome > 0) {
        (summary.totalOutgoing / summary.totalIncome).toFloat().coerceIn(0f, 1f)
    } else if (summary.totalOutgoing > 0) {
        1f
    } else {
        0f
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = if (isNetProfit) "Net Profit" else "Net Loss",
                        style = MaterialTheme.typography.labelMedium,
                        color = pnlColor
                    )
                    Text(
                        text = Formatters.formatCurrency(summary.netProfitLoss, showSign = true),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = pnlColor
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = pnlContainer,
                    modifier = Modifier.padding(4.dp)
                ) {
                    Text(
                        text = if (isNetProfit) "PROFIT" else "LOSS",
                        color = pnlColor,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = "Total Income (In)",
                        style = MaterialTheme.typography.labelSmall,
                        color = SiteLedgerColors.income
                    )
                    Text(
                        text = Formatters.formatCurrency(summary.totalIncome),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SiteLedgerColors.income
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Total Outgoing (Out)",
                        style = MaterialTheme.typography.labelSmall,
                        color = SiteLedgerColors.outgoing
                    )
                    Text(
                        text = Formatters.formatCurrency(summary.totalOutgoing),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SiteLedgerColors.outgoing
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Visual Spend Bar (Outgoing vs Income Ratio)
            Text(
                text = "Spend vs Income Ratio (${(spendRatio * 100).toInt()}%)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(4.dp))

            LinearProgressIndicator(
                progress = { spendRatio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = SiteLedgerColors.outgoing,
                trackColor = SiteLedgerColors.income
            )
        }
    }
}

@Composable
fun TransactionRow(
    transaction: Transaction,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val isIncome = transaction.type == TransactionType.INCOME
    val amountColor = if (isIncome) SiteLedgerColors.income else SiteLedgerColors.outgoing
    val amountSign = if (isIncome) "+" else "-"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp)
        ) {
            // Icon
            Surface(
                shape = CircleShape,
                color = amountColor.copy(alpha = 0.15f),
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = if (isIncome) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                    contentDescription = null,
                    tint = amountColor,
                    modifier = Modifier.padding(10.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Main details
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = transaction.partyName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = " • ${transaction.paymentMode.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = transaction.category,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = Formatters.formatDateOrRelative(transaction.txnDate),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (transaction.note.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = transaction.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Amount & Actions
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$amountSign${Formatters.formatCurrency(transaction.amount)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = amountColor
                )

                Row {
                    IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete Transaction",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
