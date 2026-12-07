package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.BuildOutputType
import com.example.data.model.BuildStatus
import com.example.data.model.ProjectFramework

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val repoFullName: String,
    val branch: String,
    val framework: ProjectFramework,
    val packageName: String,
    val versionName: String,
    val versionCode: Int,
    val buildType: BuildOutputType,
    val signApp: Boolean,
    val keystoreName: String,
    val sdkVersion: String,
    val envVars: String,
    val autoBuildOnPush: Boolean,
    val autoGenerateWorkflow: Boolean,
    val customWorkflowYaml: String?,
    val iconKey: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "build_runs")
data class BuildRunEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val projectName: String,
    val repoFullName: String,
    val branch: String,
    val versionName: String,
    val versionCode: Int,
    val buildType: BuildOutputType,
    val status: BuildStatus,
    val runNumber: Int,
    val githubRunId: Long?,
    val commitSha: String,
    val elapsedSeconds: Int,
    val progressPercent: Int,
    val currentStepIndex: Int,
    val artifactName: String,
    val artifactSizeMb: String,
    val artifactDownloadUrl: String?,
    val errorHeadline: String?,
    val errorDetail: String?,
    val errorSuggestion: String?,
    val logsText: String,
    val startedAtMillis: Long,
    val finishedAtMillis: Long?,
    val iconKey: String
)

@Entity(tableName = "keystores")
data class KeystoreEntity(
    @PrimaryKey val id: String,
    val fileName: String,
    val alias: String,
    val validityYears: Int,
    val createdAtLabel: String,
    val filePath: String?,
    val sha256Fingerprint: String,
    val isSelected: Boolean
)
