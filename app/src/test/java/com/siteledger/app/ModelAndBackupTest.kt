package com.siteledger.app

import com.siteledger.app.data.model.BackupProjectEntry
import com.siteledger.app.data.model.BackupSnapshot
import com.siteledger.app.data.model.PaymentMode
import com.siteledger.app.data.model.Project
import com.siteledger.app.data.model.ProjectFinancialSummary
import com.siteledger.app.data.model.ProjectStatus
import com.siteledger.app.data.model.Transaction
import com.siteledger.app.data.model.TransactionType
import com.siteledger.app.util.Formatters
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelAndBackupTest {

    @Test
    fun testFinancialSummaryCalculation() {
        val txns = listOf(
            Transaction(id = "1", type = TransactionType.INCOME, amount = 1500000.0),
            Transaction(id = "2", type = TransactionType.OUTGOING, amount = 45000.0),
            Transaction(id = "3", type = TransactionType.OUTGOING, amount = 12000.0)
        )
        val summary = ProjectFinancialSummary.fromTransactions(txns)
        assertEquals(1500000.0, summary.totalIncome, 0.001)
        assertEquals(57000.0, summary.totalOutgoing, 0.001)
        assertEquals(1443000.0, summary.netProfitLoss, 0.001)
    }

    @Test
    fun testCurrencyFormatters() {
        assertEquals("₹1,25,000", Formatters.formatCurrency(125000.0))
        assertEquals("-₹45,000", Formatters.formatCurrency(-45000.0))
        assertEquals("₹15L", Formatters.formatCompactCurrency(1500000.0))
        assertEquals("₹45,000", Formatters.formatCompactCurrency(45000.0))
        assertEquals("₹1.5Cr", Formatters.formatCompactCurrency(15000000.0))
    }

    @Test
    fun testIso8601IstFormatter() {
        val iso = Formatters.formatIso8601Ist()
        assertTrue(iso.contains("+05:30"))
    }

    @Test
    fun testBackupSnapshotSerialization() {
        val project = Project(
            id = "proj_01",
            name = "Project A - Wakad Villa",
            location = "Wakad",
            ownerName = "Mr. Patil",
            ownerPhones = listOf("9822000000"),
            status = ProjectStatus.IN_PROGRESS
        )
        val txns = listOf(
            Transaction(
                id = "txn_01",
                projectId = "proj_01",
                type = TransactionType.OUTGOING,
                amount = 45000.0,
                category = "Material",
                partyName = "Ramesh Cement",
                paymentMode = PaymentMode.UPI
            )
        )
        val entry = BackupProjectEntry.fromProjectAndTransactions(project, txns)
        val snapshot = BackupSnapshot(
            schemaVersion = 1,
            lastBackedUpAt = Formatters.formatIso8601Ist(),
            projects = listOf(entry)
        )

        val json = Json { prettyPrint = true; encodeDefaults = true }
        val jsonStr = json.encodeToString(snapshot)

        assertTrue(jsonStr.contains("schemaVersion"))
        assertTrue(jsonStr.contains("Project A - Wakad Villa"))

        val decoded = json.decodeFromString<BackupSnapshot>(jsonStr)
        assertEquals(1, decoded.schemaVersion)
        assertEquals(1, decoded.projects.size)
        assertEquals("proj_01", decoded.projects[0].id)
        assertEquals(45000.0, decoded.projects[0].summary.totalOutgoing, 0.001)
    }
}
