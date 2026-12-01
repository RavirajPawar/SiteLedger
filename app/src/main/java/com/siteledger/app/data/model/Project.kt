package com.siteledger.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class Project(
    val id: String = "",
    val name: String = "",
    val location: String = "",
    val ownerName: String = "",
    val ownerPhones: List<String> = emptyList(),
    val status: ProjectStatus = ProjectStatus.IN_PROGRESS,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
