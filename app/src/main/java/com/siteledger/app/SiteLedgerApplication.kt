package com.siteledger.app

import android.app.Application
import com.siteledger.app.auth.AuthRepository
import com.siteledger.app.data.backup.LocalJsonBackupManager
import com.siteledger.app.data.remote.FirestoreDataSource
import com.siteledger.app.data.repository.SiteLedgerRepository

class SiteLedgerApplication : Application() {

    val authRepository by lazy { AuthRepository() }
    val localJsonBackupManager by lazy { LocalJsonBackupManager(this) }
    val firestoreDataSource by lazy { FirestoreDataSource() }
    val siteLedgerRepository by lazy { SiteLedgerRepository(firestoreDataSource, localJsonBackupManager) }

}
