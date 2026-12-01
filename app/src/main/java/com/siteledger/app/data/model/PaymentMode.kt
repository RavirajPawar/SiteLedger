package com.siteledger.app.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class PaymentMode(val label: String) {
    CASH("Cash"),
    UPI("UPI"),
    BANK_TRANSFER("Bank Transfer"),
    CHEQUE("Cheque")
}
