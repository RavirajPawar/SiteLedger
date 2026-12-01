package com.siteledger.app.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class ProjectStatus(val label: String) {
    IN_PROGRESS("In Progress"),
    ON_HOLD("On Hold"),
    COMPLETED("Completed")
}
