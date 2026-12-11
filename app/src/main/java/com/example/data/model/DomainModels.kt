package com.example.data.model

enum class ProjectFramework(
    val title: String,
    val description: String,
    val badge: String?,
    val defaultSdk: String,
    val iconKey: String
) {
    FLUTTER(
        title = "Flutter",
        description = "تطبيقات أندرويد و iOS سريعة بكود واحد بلغة Dart.",
        badge = "موصى به",
        defaultSdk = "3.24.3 (stable)",
        iconKey = "flutter_dash"
    ),
    KOTLIN_NATIVE(
        title = "Kotlin / Java (أصلي)",
        description = "مشروع أندرويد Gradle قياسي باستخدام Jetpack.",
        badge = null,
        defaultSdk = "JDK 21 · Gradle 9.3.1",
        iconKey = "android"
    ),
    REACT_NATIVE(
        title = "React Native",
        description = "بناء واجهات أندرويد أصلية باستخدام JavaScript و React.",
        badge = null,
        defaultSdk = "Node 20 LTS",
        iconKey = "javascript"
    ),
    CAPACITOR(
        title = "Capacitor / تطبيق ويب",
        description = "تحويل موقع HTML/CSS/JS إلى تطبيق أندرويد APK.",
        badge = "سهل للمبتدئين",
        defaultSdk = "Capacitor 6.1",
        iconKey = "language"
    ),
    CUSTOM_REPO(
        title = "استيراد مستودع GitHub موجود",
        description = "اختر أي مستودع تملكه بالفعل على حسابك في GitHub.",
        badge = null,
        defaultSdk = "كشف تلقائي",
        iconKey = "cloud_download"
    )
}

enum class BuildOutputType(val label: String, val extension: String) {
    DEBUG_APK("APK تجريبي (Debug)", "apk"),
    RELEASE_APK("APK نهائي (Release)", "apk"),
    RELEASE_AAB("حزمة متجر Play (AAB)", "aab"),
    WINDOWS_APP("تطبيق ويندوز (Windows)", "zip")
}

enum class BuildStatus {
    RUNNING,
    SUCCESS,
    FAILED,
    CANCELLED
}

enum class LogFilter(val label: String) {
    ALL("الكل"),
    WARNINGS("التحذيرات"),
    ERRORS("الأخطاء")
}

enum class EmptyErrorStateKind(val tabLabel: String) {
    NO_PROJECTS("لا توجد مشاريع"),
    NO_INTERNET("لا يوجد إنترنت"),
    TOKEN_EXPIRED("انتهت الصلاحية")
}

data class GitHubRepoItem(
    val fullName: String,
    val name: String,
    val isPrivate: Boolean,
    val language: String,
    val updatedLabel: String,
    val defaultBranch: String,
    val branches: List<String> = listOf("main", "develop"),
    val description: String = "",
    val starsCount: Int = 0,
    val forksCount: Int = 0,
    val licenseName: String = "",
    val topics: List<String> = emptyList(),
    val archived: Boolean = false,
    val htmlUrl: String = ""
)

data class GitHubRepoTreeEntry(
    val name: String,
    val path: String,
    val type: String,
    val sizeBytes: Long = 0L
)

data class GitHubRepoPreviewData(
    val repo: GitHubRepoItem,
    val readmeMarkdown: String = "",
    val currentPath: String = "",
    val entries: List<GitHubRepoTreeEntry> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val openedFilePath: String? = null,
    val openedFileContent: String? = null,
    val isLoadingFile: Boolean = false
)

data class GitHubUserProfile(
    val login: String,
    val name: String,
    val avatarUrl: String,
    val isDemo: Boolean = false
)

data class BuildLogLine(
    val timestamp: String,
    val message: String,
    val level: LogLevel = LogLevel.INFO
) {
    enum class LogLevel { INFO, WARNING, ERROR, HIGHLIGHT }
}

data class LocalProjectZipInfo(
    val uriString: String,
    val fileName: String,
    val fileCount: Int,
    val totalSizeBytes: Long,
    val detectedFramework: ProjectFramework,
    val hasExistingWorkflow: Boolean,
    val existingWorkflowPath: String?,
    val suggestedRepoName: String
)

data class OAuthDeviceFlowPrompt(
    val clientId: String,
    val deviceCode: String,
    val userCode: String,
    val verificationUri: String,
    val expiresInSeconds: Int,
    val intervalSeconds: Int
)

object BuildBoxAssets {
    const val ONBOARD_PHONE_BUILD =
        "https://lh3.googleusercontent.com/aida/ALJJyrDBY3Lil2sb5EKy4SGIWZsUeW9f5nuYLLQ1aRzWbA1y7TUo3EtgeUN_d-wLc0uMymUD121m1Cl7vQ1swEPae8SUGNSWqOCUjYg6WeqctSfpbxRzIc6oDX1yxtppOwAJRiFiOdsMOHFQhimLV4rYpbeWQNJgdMMGw3W3b7nnwb3R3L_33Luyt3HyCFtE7JevxTUYdR9uODIugGlkrpC-dd5XnIgY27G0vov7H-dmOKDdCHMa3KkbkjeaKcmDdPt1"
    const val ONBOARD_CLOUD_ACTIONS =
        "https://lh3.googleusercontent.com/aida/ALJJyrAKRnbTaVv0OK8VZFC1fsNGk-i_-CPfi_MD0DtQ7388j7BGceGhcdAu7dM5vGqRbc0OdmXwiE3T50vMsVTOj78lwWBhR7DmhLjggYboDRFBsgzgHiK_ejGBddpwfI8DuHg2m07-3w2T_1yir6o5Q_Kg05EEbtd2_2j74JmCVibRY3AEexWLXFYDIO1I2RidaaadX-kcfPZEVknvjxeWrYQ0DIfGljDDracrmzvK_e_ORwnOV885uzn8AMyiqHW89ak"
    const val ONBOARD_DOWNLOAD_APK =
        "https://lh3.googleusercontent.com/aida/ALJJyrDbvPUajeIhCV3P0jhjts2xbs7TIdfnNdpRQL0U9DCsF2Qh2-MNaSVB_lIXdHAgx45q6rzfwFJtxiNoPOdz2t1ql_XvgnDF6kV9BSCW3g6qM5mr5tbDrxrBOaEmWOFpKDI7i6ng_FTaNi5ZBkUvUM51VW1s2zDN_59RSzFsfezab8b3hG_5yAK-D9_YlC4C2gsoqXxMKB4pjNkxBb-ApXUjVRIAQ_mtTdOP7Y_YUG-t_xTJ9dxeCr35AtgEw6F0DQ"
    const val AVATAR_DEV =
        "https://lh3.googleusercontent.com/aida/ALJJyrC6hI_KF0tQLu9UFD5Br2RIWgF4afM7xxyncuwxd8YalyMKd9ph1kVSlOMAC3KGolZdILm06Cbse1PcyAUZVqZEexehaR_6Y4PN701_qgkbbGC71R-UxiPjrxoaS5v0m1yBvW669ARD-KlxafBoZCB7F0zfUr5JYrcyS0fLb3sY3zsX6FdEzHARcShJvOSvX-zbY8EgGnSINpscuM0kHKiJGQH7ytWbN4E8dygrWbFjqBF1syQ"
    const val ILLUST_BUILD_FAILED =
        "https://lh3.googleusercontent.com/aida/ALJJyrCHNqJH7d51gN0jhiJ4RjqOP1w5nCk7C8jrDd_H_OQwNgPehPiROH-iCKeT8PkDe4ItOA23DeQhxWJs0t2je0ouS_fiw6gWwgQVCRbUynJ9TkQsTblS-CdmtTTh5Otmfkn_3XxruJde8gcSzNoWNzoUYW3pR6c1C875eEvBncrzmPECZWPHO9wUR5CQgDTKqEMDrEZWuBtsDWm58QrXPgpj7F-qoESYSd8KBTU8uyY9JcIfHaToO-5tCSj7UJI"
    const val ILLUST_EMPTY_STATE =
        "https://lh3.googleusercontent.com/aida/ALJJyrBEVVhVIDrrsMnQFbz0EhrFrS3kLTLdzweZAWg6cYobmIpyGkxzU3BX-FtxCrjDLWCGQ8XOKFSKtHLiRO5CpWyzHia2iFuziQw60tyPxNGSV4-DY9EDuIxDLw-k1uUFWYvnWA9QFC6fKDu01cSKUPX1BhzDf95cGZ0a6VQVsJ1WiktgNrKAN8-Hr600cSIArgM_O5742ttly8vPVPI63D35-D3JxYpXnwMKdP-Gr4FMw2SJQ9pCiNY3AvDoS3g"
}


data class RepoSigningSecretStatus(
    val repoFullName: String,
    val secretName: String,
    val exists: Boolean,
    val updatedAt: String? = null
)

data class GitHubSecretSyncResult(
    val repoFullName: String,
    val secretName: String,
    val createdNew: Boolean
)
