package com.siteledger.app.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class TransactionType {
    INCOME,
    OUTGOING
}
