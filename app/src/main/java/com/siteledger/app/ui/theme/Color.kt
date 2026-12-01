package com.siteledger.app.ui.theme

import androidx.compose.ui.graphics.Color

val NavyPrimaryLight = Color(0xFF1B365D)
val NavyOnPrimaryLight = Color(0xFFFFFFFF)
val NavyPrimaryContainerLight = Color(0xFFD8E2FF)
val NavyOnPrimaryContainerLight = Color(0xFF001A41)

val SlateSecondaryLight = Color(0xFF565E71)
val SlateOnSecondaryLight = Color(0xFFFFFFFF)

val NavyPrimaryDark = Color(0xFFA9C7FF)
val NavyOnPrimaryDark = Color(0xFF003063)

val IncomeGreen = Color(0xFF1B8A5A)
val IncomeContainerLight = Color(0xFFE8F5E9)

val OutgoingRed = Color(0xFFC62828)
val OutgoingContainerLight = Color(0xFFFFEBEE)

val StatusInProgress = Color(0xFF0288D1)
val StatusOnHold = Color(0xFFF57C00)
val StatusCompleted = Color(0xFF1B8A5A)

object SiteLedgerColors {
    val income = IncomeGreen
    val incomeContainer = IncomeContainerLight
    val outgoing = OutgoingRed
    val outgoingContainer = OutgoingContainerLight

    val statusInProgress = StatusInProgress
    val statusOnHold = StatusOnHold
    val statusCompleted = StatusCompleted
}
