package com.siteledger.app.data.remote

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import com.siteledger.app.data.model.Project
import com.siteledger.app.data.model.Transaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class FirestoreDataSource(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    init {
        try {
            val settings = firestoreSettings {
                setLocalCacheSettings(persistentCacheSettings {})
            }
            firestore.firestoreSettings = settings
        } catch (_: Exception) {
            // Local cache persistence may already be initialized
        }
    }

    fun observeProjects(): Flow<List<Project>> = callbackFlow {
        val registration = firestore.collection("projects")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val projects = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(Project::class.java)?.copy(id = doc.id)
                    }
                    trySend(projects)
                }
            }
        awaitClose { registration.remove() }
    }

    fun observeTransactions(projectId: String): Flow<List<Transaction>> = callbackFlow {
        val registration = firestore.collection("projects")
            .document(projectId)
            .collection("transactions")
            .orderBy("txnDate", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val transactions = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(Transaction::class.java)?.copy(id = doc.id)
                    }
                    trySend(transactions)
                }
            }
        awaitClose { registration.remove() }
    }

    suspend fun upsertProject(project: Project): String = withContext(Dispatchers.IO) {
        val docRef = if (project.id.isBlank()) {
            firestore.collection("projects").document()
        } else {
            firestore.collection("projects").document(project.id)
        }
        val docId = docRef.id
        val now = System.currentTimeMillis()
        val created = if (project.createdAt <= 0) now else project.createdAt
        val updatedProject = project.copy(id = docId, createdAt = created, updatedAt = now)

        docRef.set(updatedProject, SetOptions.merge()).await()
        docId
    }

    suspend fun deleteProject(projectId: String) = withContext(Dispatchers.IO) {
        val batch = firestore.batch()

        val txnsSnapshot = firestore.collection("projects")
            .document(projectId)
            .collection("transactions")
            .get()
            .await()

        for (doc in txnsSnapshot.documents) {
            batch.delete(doc.reference)
        }

        val projRef = firestore.collection("projects").document(projectId)
        batch.delete(projRef)

        batch.commit().await()
    }

    suspend fun upsertTransaction(transaction: Transaction): String = withContext(Dispatchers.IO) {
        val batch = firestore.batch()
        val txnDocRef = if (transaction.id.isBlank()) {
            firestore.collection("projects")
                .document(transaction.projectId)
                .collection("transactions")
                .document()
        } else {
            firestore.collection("projects")
                .document(transaction.projectId)
                .collection("transactions")
                .document(transaction.id)
        }

        val txnId = txnDocRef.id
        val now = System.currentTimeMillis()
        val created = if (transaction.createdAt <= 0) now else transaction.createdAt
        val finalTxn = transaction.copy(id = txnId, createdAt = created)

        batch.set(txnDocRef, finalTxn, SetOptions.merge())

        val projRef = firestore.collection("projects").document(transaction.projectId)
        batch.update(projRef, "updatedAt", now)

        batch.commit().await()
        txnId
    }

    suspend fun deleteTransaction(projectId: String, transactionId: String) = withContext(Dispatchers.IO) {
        val batch = firestore.batch()

        val txnRef = firestore.collection("projects")
            .document(projectId)
            .collection("transactions")
            .document(transactionId)
        batch.delete(txnRef)

        val projRef = firestore.collection("projects").document(projectId)
        batch.update(projRef, "updatedAt", System.currentTimeMillis())

        batch.commit().await()
    }

    suspend fun fetchFullSnapshotData(): List<Pair<Project, List<Transaction>>> = withContext(Dispatchers.IO) {
        val projectsSnapshot = firestore.collection("projects").get().await()
        val projects = projectsSnapshot.documents.mapNotNull { doc ->
            doc.toObject(Project::class.java)?.copy(id = doc.id)
        }

        projects.map { project ->
            val txnsSnapshot = firestore.collection("projects")
                .document(project.id)
                .collection("transactions")
                .get()
                .await()

            val txns = txnsSnapshot.documents.mapNotNull { doc ->
                doc.toObject(Transaction::class.java)?.copy(id = doc.id)
            }
            Pair(project, txns)
        }
    }
}
