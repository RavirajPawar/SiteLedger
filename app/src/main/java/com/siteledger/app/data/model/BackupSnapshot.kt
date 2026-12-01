package com.siteledger.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class BackupProjectEntry(
    val id: String = "",
    val name: String = "",
    val location: String = "",
    val ownerName: String = "",
    val ownerPhones: List<String> = emptyList(),
    val status: ProjectStatus = ProjectStatus.IN_PROGRESS,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val summary: ProjectFinancialSummary = ProjectFinancialSummary(),
    val transactions: List<Transaction> = emptyList()
) {
    companion object {
        fun fromProjectAndTransactions(
            project: Project,
            transactions: List<Transaction>
        ): BackupProjectEntry {
            return BackupProjectEntry(
                id = project.id,
                name = project.name,
                location = project.location,
                ownerName = project.ownerName,
                ownerPhones = project.ownerPhones,
                status = project.status,
                createdAt = project.createdAt,
                updatedAt = project.updatedAt,
                summary = ProjectFinancialSummary.fromTransactions(transactions),
                transactions = transactions
            )
        }
    }
}

@Serializable
data class BackupSnapshot(
    val schemaVersion: Int = 1,
    val lastBackedUpAt: String = "",
    val projects: List<BackupProjectEntry> = emptyList()
)
