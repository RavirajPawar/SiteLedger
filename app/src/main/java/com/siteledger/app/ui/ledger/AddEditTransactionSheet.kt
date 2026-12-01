package com.siteledger.app.ui.ledger

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Note
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.siteledger.app.data.model.PaymentMode
import com.siteledger.app.data.model.Transaction
import com.siteledger.app.data.model.TransactionType
import com.siteledger.app.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTransactionSheet(
    projectId: String,
    transactionToEdit: Transaction?,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    onDismiss: () -> Unit,
    onSave: (Transaction) -> Unit
) {
    var type by remember { mutableStateOf(transactionToEdit?.type ?: TransactionType.OUTGOING) }
    var amountText by remember { mutableStateOf(transactionToEdit?.amount?.let { if (it > 0) it.toString() else "" } ?: "") }
    var category by remember { mutableStateOf(transactionToEdit?.category ?: if (type == TransactionType.OUTGOING) "Material" else "Owner Payment") }
    var partyName by remember { mutableStateOf(transactionToEdit?.partyName ?: "") }
    var paymentMode by remember { mutableStateOf(transactionToEdit?.paymentMode ?: PaymentMode.CASH) }
    var note by remember { mutableStateOf(transactionToEdit?.note ?: "") }
    var txnDate by remember { mutableLongStateOf(transactionToEdit?.txnDate ?: System.currentTimeMillis()) }

    var showDatePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val outgoingCategories = listOf("Material", "Labour", "Equipment", "Transport", "Sub-Contractor", "Misc")
    val incomeCategories = listOf("Owner Payment", "Advance", "Milestone", "Other")

    val currentCategories = if (type == TransactionType.OUTGOING) outgoingCategories else incomeCategories

    fun validateAndSave() {
        validationError = null
        val amount = amountText.toDoubleOrNull()
        if (amount == null || amount <= 0) {
            validationError = "Please enter a valid amount greater than 0."
            return
        }

        val finalPartyName = partyName.trim().ifBlank { if (type == TransactionType.OUTGOING) "Expense" else "Owner" }
        val finalCategory = category.trim().ifBlank { if (type == TransactionType.OUTGOING) "Material" else "Owner Payment" }

        val updatedTxn = (transactionToEdit ?: Transaction()).copy(
            projectId = projectId,
            type = type,
            amount = amount,
            category = finalCategory,
            partyName = finalPartyName,
            paymentMode = paymentMode,
            note = note.trim(),
            txnDate = txnDate
        )
        onSave(updatedTxn)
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
                text = if (transactionToEdit == null) "Log Transaction" else "Edit Transaction",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Transaction Type Selector (OUTGOING vs INCOME)
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = type == TransactionType.OUTGOING,
                    onClick = {
                        type = TransactionType.OUTGOING
                        if (category in incomeCategories) category = "Material"
                    },
                    label = { Text("OUTGOING (Expense)") },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = type == TransactionType.INCOME,
                    onClick = {
                        type = TransactionType.INCOME
                        if (category in outgoingCategories) category = "Owner Payment"
                    },
                    label = { Text("INCOME (Receipt)") },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Amount Input
            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it
                    validationError = null
                },
                label = { Text("Amount (₹) *") },
                placeholder = { Text("e.g. 45000") },
                leadingIcon = { Text("₹", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 12.dp)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 1-Tap Category Chips
            Text(
                text = "Category",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(6.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(currentCategories) { catOption ->
                    FilterChip(
                        selected = category == catOption,
                        onClick = { category = catOption },
                        label = { Text(catOption) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            OutlinedTextField(
                value = category,
                onValueChange = { category = it },
                label = { Text("Custom Category / Description") },
                leadingIcon = { Icon(Icons.Default.Category, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Party Name
            OutlinedTextField(
                value = partyName,
                onValueChange = { partyName = it },
                label = { Text(if (type == TransactionType.OUTGOING) "Paid To (Party Name)" else "Received From (Owner/Party)") },
                placeholder = { Text(if (type == TransactionType.OUTGOING) "e.g. Ramesh Cement / Mason Team" else "e.g. Mr. Patil / Owner") },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Payment Mode Selector
            Text(
                text = "Payment Mode",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                PaymentMode.entries.forEach { mode ->
                    FilterChip(
                        selected = paymentMode == mode,
                        onClick = { paymentMode = mode },
                        label = { Text(mode.label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Date Picker Field
            OutlinedTextField(
                value = Formatters.formatDate(txnDate),
                onValueChange = {},
                readOnly = true,
                label = { Text("Transaction Date") },
                leadingIcon = { Icon(Icons.Default.CalendarToday, contentDescription = null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker = true },
                enabled = false,
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    disabledTextColor = MaterialTheme.colorScheme.onSurface,
                    disabledBorderColor = MaterialTheme.colorScheme.outline,
                    disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    disabledLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Note
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note / Short Description (Optional)") },
                placeholder = { Text("e.g. 50 bags OPC cement delivered") },
                leadingIcon = { Icon(Icons.Default.Note, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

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
                    Text(if (transactionToEdit == null) "Save Transaction" else "Update Transaction")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = txnDate)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let {
                            txnDate = it
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
