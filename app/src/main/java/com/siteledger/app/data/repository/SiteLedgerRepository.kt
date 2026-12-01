package com.siteledger.app.data.repository

import android.net.Uri
import com.siteledger.app.data.backup.LocalJsonBackupManager
import com.siteledger.app.data.model.BackupProjectEntry
import com.siteledger.app.data.model.BackupSnapshot
import com.siteledger.app.data.model.Project
import com.siteledger.app.data.model.ProjectFinancialSummary
import com.siteledger.app.data.model.Transaction
import com.siteledger.app.data.remote.FirestoreDataSource
import com.siteledger.app.util.Formatters
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import java.io.File

class SiteLedgerRepository(
    private val firestoreDataSource: FirestoreDataSource,
    private val localJsonBackupManager: LocalJsonBackupManager
) {
    val lastBackupTimestamp: StateFlow<Long?> = localJsonBackupManager.lastBackupTimestamp

    fun observeProjects(): Flow<List<Project>> {
        return firestoreDataSource.observeProjects()
    }

    fun observeTransactions(projectId: String): Flow<List<Transaction>> {
        return firestoreDataSource.observeTransactions(projectId)
    }

    fun observeProjectSummary(projectId: String): Flow<ProjectFinancialSummary> {
        return observeTransactions(projectId).map { txns ->
            ProjectFinancialSummary.fromTransactions(txns)
        }
    }

    fun getBackupFileSizeBytes(): Long {
        return localJsonBackupManager.getBackupFileSizeBytes()
    }

    fun getShareableUri(): Uri? {
        return localJsonBackupManager.getShareableUri()
    }

    private suspend fun refreshLocalBackup(): Result<File> {
        return try {
            val snapshotData = firestoreDataSource.fetchFullSnapshotData()
            val entries = snapshotData.map { (project, txns) ->
                BackupProjectEntry.fromProjectAndTransactions(project, txns)
            }
            val snapshot = BackupSnapshot(
                schemaVersion = 1,
                lastBackedUpAt = Formatters.formatIso8601Ist(),
                projects = entries
            )
            localJsonBackupManager.writeBackup(snapshot)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveProject(project: Project): Result<Unit> {
        return try {
            firestoreDataSource.upsertProject(project)
            refreshLocalBackup()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteProject(projectId: String): Result<Unit> {
        return try {
            firestoreDataSource.deleteProject(projectId)
            refreshLocalBackup()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveTransaction(transaction: Transaction): Result<Unit> {
        return try {
            firestoreDataSource.upsertTransaction(transaction)
            refreshLocalBackup()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(projectId: String, transactionId: String): Result<Unit> {
        return try {
            firestoreDataSource.deleteTransaction(projectId, transactionId)
            refreshLocalBackup()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun triggerManualBackup(): Result<File> {
        return refreshLocalBackup()
    }
}
