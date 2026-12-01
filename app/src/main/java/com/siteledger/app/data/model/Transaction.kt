package com.siteledger.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class Transaction(
    val id: String = "",
    val projectId: String = "",
    val type: TransactionType = TransactionType.OUTGOING,
    val amount: Double = 0.0,
    val category: String = "",
    val partyName: String = "",
    val paymentMode: PaymentMode = PaymentMode.CASH,
    val note: String = "",
    val txnDate: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)
