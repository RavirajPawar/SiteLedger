package com.siteledger.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class ProjectFinancialSummary(
    val totalIncome: Double = 0.0,
    val totalOutgoing: Double = 0.0,
    val netProfitLoss: Double = 0.0
) {
    companion object {
        fun fromTransactions(transactions: List<Transaction>): ProjectFinancialSummary {
            var income = 0.0
            var outgoing = 0.0
            for (txn in transactions) {
                when (txn.type) {
                    TransactionType.INCOME -> income += txn.amount
                    TransactionType.OUTGOING -> outgoing += txn.amount
                }
            }
            return ProjectFinancialSummary(
                totalIncome = income,
                totalOutgoing = outgoing,
                netProfitLoss = income - outgoing
            )
        }
    }
}
