package com.siteledger.app.data.backup

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.core.content.FileProvider
import com.siteledger.app.data.model.BackupSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

class LocalJsonBackupManager(private val context: Context) {

    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
    }

    private val backupDir: File
        get() {
            val externalDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
            val dir = if (externalDir != null) {
                File(externalDir, "SiteLedger")
            } else {
                File(context.filesDir, "SiteLedger")
            }
            if (!dir.exists()) {
                dir.mkdirs()
            }
            return dir
        }

    fun getBackupFile(): File {
        return File(backupDir, BACKUP_FILE_NAME)
    }

    private val _lastBackupTimestamp = MutableStateFlow<Long?>(
        if (getBackupFile().exists()) getBackupFile().lastModified() else null
    )
    val lastBackupTimestamp: StateFlow<Long?> = _lastBackupTimestamp.asStateFlow()

    suspend fun writeBackup(snapshot: BackupSnapshot): Result<File> = withContext(Dispatchers.IO) {
        try {
            val targetFile = getBackupFile()
            val tmpFile = File(backupDir, TMP_FILE_NAME)

            val jsonString = json.encodeToString(snapshot)

            FileOutputStream(tmpFile).use { fos ->
                fos.write(jsonString.toByteArray(Charsets.UTF_8))
                fos.flush()
                fos.fd.sync()
            }

            val movedSuccessfully = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                try {
                    Files.move(
                        tmpFile.toPath(),
                        targetFile.toPath(),
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE
                    )
                    true
                } catch (e: AtomicMoveNotSupportedException) {
                    Files.move(
                        tmpFile.toPath(),
                        targetFile.toPath(),
                        StandardCopyOption.REPLACE_EXISTING
                    )
                    true
                } catch (e: Exception) {
                    false
                }
            } else {
                tmpFile.renameTo(targetFile)
            }

            if (!movedSuccessfully) {
                tmpFile.copyTo(targetFile, overwrite = true)
                tmpFile.delete()
            }

            _lastBackupTimestamp.value = targetFile.lastModified()
            Result.success(targetFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getBackupFileSizeBytes(): Long {
        val file = getBackupFile()
        return if (file.exists()) file.length() else 0L
    }

    fun getShareableUri(): Uri? {
        val file = getBackupFile()
        if (!file.exists()) return null
        return try {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        } catch (e: Exception) {
            null
        }
    }

    companion object {
        private const val BACKUP_FILE_NAME = "siteledger_backup.json"
        private const val TMP_FILE_NAME = "siteledger_backup.json.tmp"
    }
}
