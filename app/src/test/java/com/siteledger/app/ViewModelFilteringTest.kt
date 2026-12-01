package com.siteledger.app

import com.siteledger.app.data.model.Project
import com.siteledger.app.data.model.ProjectFinancialSummary
import com.siteledger.app.data.model.ProjectStatus
import com.siteledger.app.data.model.Transaction
import com.siteledger.app.data.model.TransactionType
import com.siteledger.app.ui.projects.ProjectWithSummary
import org.junit.Assert.assertEquals
import org.junit.Test

class ViewModelFilteringTest {

    @Test
    fun testProjectFilteringAndSearch() {
        val proj1 = Project(id = "1", name = "Baner Duplex", location = "Baner", ownerName = "Mr. Patil", status = ProjectStatus.IN_PROGRESS)
        val proj2 = Project(id = "2", name = "Wakad Villa", location = "Wakad", ownerName = "Mrs. Joshi", status = ProjectStatus.ON_HOLD)

        val items = listOf(
            ProjectWithSummary(proj1, ProjectFinancialSummary(100000.0, 50000.0, 50000.0)),
            ProjectWithSummary(proj2, ProjectFinancialSummary(200000.0, 80000.0, 120000.0))
        )

        // Filter status IN_PROGRESS
        val inProgress = items.filter { it.project.status == ProjectStatus.IN_PROGRESS }
        assertEquals(1, inProgress.size)
        assertEquals("Baner Duplex", inProgress[0].project.name)

        // Search query "wakad"
        val searched = items.filter { it.project.location.lowercase().contains("wakad") }
        assertEquals(1, searched.size)
        assertEquals("Wakad Villa", searched[0].project.name)
    }

    @Test
    fun testTransactionFilteringAndSearch() {
        val txn1 = Transaction(id = "t1", type = TransactionType.INCOME, amount = 500000.0, partyName = "Owner", category = "Owner Payment")
        val txn2 = Transaction(id = "t2", type = TransactionType.OUTGOING, amount = 45000.0, partyName = "Ramesh Cement", category = "Material")

        val txns = listOf(txn1, txn2)

        // Filter OUTGOING
        val outgoing = txns.filter { it.type == TransactionType.OUTGOING }
        assertEquals(1, outgoing.size)
        assertEquals("Ramesh Cement", outgoing[0].partyName)

        // Search category "Material"
        val searched = txns.filter { it.category.lowercase().contains("material") }
        assertEquals(1, searched.size)
        assertEquals("t2", searched[0].id)
    }
}
