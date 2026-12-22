package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class DeviceCodeResponseDto(
    @Json(name = "device_code") val deviceCode: String = "",
    @Json(name = "user_code") val userCode: String = "",
    @Json(name = "verification_uri") val verificationUri: String = "https://github.com/login/device",
    @Json(name = "expires_in") val expiresIn: Int = 900,
    val interval: Int = 5
)

@JsonClass(generateAdapter = true)
data class OAuthTokenResponseDto(
    @Json(name = "access_token") val accessToken: String? = null,
    @Json(name = "token_type") val tokenType: String? = null,
    val scope: String? = null,
    @Json(name = "expires_in") val expiresIn: Long? = null,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    @Json(name = "refresh_token_expires_in") val refreshTokenExpiresIn: Long? = null,
    val error: String? = null,
    @Json(name = "error_description") val errorDescription: String? = null
)

@JsonClass(generateAdapter = true)
data class GitHubUserDto(
    val id: Long = 0L,
    val login: String,
    val name: String? = null,
    @Json(name = "avatar_url") val avatarUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class CreateRepoRequestDto(
    val name: String,
    val description: String = "",
    val private: Boolean = true,
    @Json(name = "auto_init") val autoInit: Boolean = true
)

@JsonClass(generateAdapter = true)
data class UpdateRepoVisibilityRequestDto(
    val private: Boolean
)

@JsonClass(generateAdapter = true)
data class GitHubLicenseDto(
    @Json(name = "spdx_id") val spdxId: String? = null,
    val name: String? = null
)

@JsonClass(generateAdapter = true)
data class GitHubRepoDto(
    val name: String,
    @Json(name = "full_name") val fullName: String,
    val private: Boolean,
    val language: String? = null,
    @Json(name = "updated_at") val updatedAt: String? = null,
    @Json(name = "default_branch") val defaultBranch: String = "main",
    val description: String? = null,
    @Json(name = "stargazers_count") val stargazersCount: Int = 0,
    @Json(name = "forks_count") val forksCount: Int = 0,
    val license: GitHubLicenseDto? = null,
    val topics: List<String> = emptyList(),
    val archived: Boolean = false,
    @Json(name = "html_url") val htmlUrl: String = ""
)

@JsonClass(generateAdapter = true)
data class GitHubDirEntryDto(
    val name: String,
    val path: String,
    val type: String,
    val size: Long = 0L
)

@JsonClass(generateAdapter = true)
data class GitHubRepoSearchResponseDto(
    @Json(name = "total_count") val totalCount: Int = 0,
    val items: List<GitHubRepoDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GitHubBranchDto(
    val name: String
)

@JsonClass(generateAdapter = true)
data class GitHubContentDto(
    val sha: String? = null,
    val content: String? = null
)

@JsonClass(generateAdapter = true)
data class PutFileRequestDto(
    val message: String,
    val content: String,
    val branch: String,
    val sha: String? = null
)

@JsonClass(generateAdapter = true)
data class PutFileResponseDto(
    val commit: GitHubCommitDto? = null
)

@JsonClass(generateAdapter = true)
data class GitHubCommitDto(
    val sha: String? = null
)

@JsonClass(generateAdapter = true)
data class GitRefDto(
    val ref: String = "",
    @Json(name = "object") val obj: GitRefObjectDto = GitRefObjectDto()
)

@JsonClass(generateAdapter = true)
data class GitRefObjectDto(
    val sha: String = "",
    val type: String = "commit"
)

@JsonClass(generateAdapter = true)
data class GitCommitObjectDto(
    val sha: String = "",
    val tree: GitTreeRefDto = GitTreeRefDto()
)

@JsonClass(generateAdapter = true)
data class GitTreeRefDto(
    val sha: String = ""
)

@JsonClass(generateAdapter = true)
data class CreateBlobRequestDto(
    val content: String,
    val encoding: String = "base64"
)

@JsonClass(generateAdapter = true)
data class CreateBlobResponseDto(
    val sha: String = ""
)

@JsonClass(generateAdapter = true)
data class GitTreeListResponseDto(
    val sha: String = "",
    val truncated: Boolean = false,
    val tree: List<GitTreeItemDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GitTreeItemDto(
    val path: String = "",
    val mode: String = "100644",
    val type: String = "blob",
    val sha: String = "",
    val size: Long? = null
)

@JsonClass(generateAdapter = true)
data class DeleteFileRequestDto(
    val message: String,
    val sha: String,
    val branch: String
)

@JsonClass(generateAdapter = true)
data class GitTreeEntryDto(
    val path: String,
    val mode: String = "100644",
    val type: String = "blob",
    val sha: String? = null,
    val content: String? = null
)

@JsonClass(generateAdapter = true)
data class CreateTreeRequestDto(
    @Json(name = "base_tree") val baseTree: String? = null,
    val tree: List<GitTreeEntryDto>
)

@JsonClass(generateAdapter = true)
data class CreateTreeResponseDto(
    val sha: String = ""
)

@JsonClass(generateAdapter = true)
data class CreateCommitRequestDto(
    val message: String,
    val tree: String,
    val parents: List<String>
)

@JsonClass(generateAdapter = true)
data class CreateRefRequestDto(
    val ref: String,
    val sha: String
)

@JsonClass(generateAdapter = true)
data class UpdateRefRequestDto(
    val sha: String,
    val force: Boolean = true
)

@JsonClass(generateAdapter = true)
data class WorkflowDispatchRequestDto(
    val ref: String
)

@JsonClass(generateAdapter = true)
data class WorkflowRunsResponseDto(
    @Json(name = "workflow_runs") val workflowRuns: List<WorkflowRunDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class WorkflowRunDto(
    val id: Long,
    val name: String = "",
    val path: String = "",
    @Json(name = "run_number") val runNumber: Int = 1,
    val status: String = "queued",
    val conclusion: String? = null,
    @Json(name = "head_sha") val headSha: String = "",
    @Json(name = "head_branch") val headBranch: String = "main",
    @Json(name = "html_url") val htmlUrl: String = "",
    @Json(name = "created_at") val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
data class WorkflowJobsResponseDto(
    val jobs: List<WorkflowJobDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class WorkflowJobDto(
    val id: Long,
    val name: String,
    val status: String,
    val conclusion: String? = null,
    val steps: List<WorkflowStepDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class WorkflowStepDto(
    val name: String,
    val status: String,
    val conclusion: String? = null,
    val number: Int = 0
)

@JsonClass(generateAdapter = true)
data class ArtifactsResponseDto(
    val artifacts: List<ArtifactDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GitHubReleaseAssetDto(
    val id: Long,
    val name: String,
    val size: Long = 0L,
    val url: String = "",
    @Json(name = "browser_download_url") val browserDownloadUrl: String = ""
)

@JsonClass(generateAdapter = true)
data class GitHubReleaseDto(
    @Json(name = "tag_name") val tagName: String = "",
    val name: String? = null,
    val body: String? = null,
    @Json(name = "published_at") val publishedAt: String? = null,
    val assets: List<GitHubReleaseAssetDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GitHubPagesSourceDto(
    val branch: String = "main",
    val path: String = "/"
)

@JsonClass(generateAdapter = true)
data class CreateGitHubPagesRequestDto(
    @Json(name = "build_type") val buildType: String = "workflow",
    val source: GitHubPagesSourceDto? = null
)

@JsonClass(generateAdapter = true)
data class GitHubPagesInfoDto(
    val url: String? = null,
    val status: String? = null,
    @Json(name = "html_url") val htmlUrl: String? = null,
    @Json(name = "build_type") val buildType: String? = null,
    val source: GitHubPagesSourceDto? = null
)

@JsonClass(generateAdapter = true)
data class ArtifactDto(
    val id: Long,
    val name: String,
    @Json(name = "size_in_bytes") val sizeInBytes: Long = 0,
    @Json(name = "archive_download_url") val archiveDownloadUrl: String = ""
)

interface GitHubOAuthService {
    @FormUrlEncoded
    @POST("login/device/code")
    suspend fun requestDeviceCode(
        @Field("client_id") clientId: String,
        @Field("scope") scope: String = "repo workflow user"
    ): Response<DeviceCodeResponseDto>

    @FormUrlEncoded
    @POST("login/oauth/access_token")
    suspend fun exchangeCodeForToken(
        @Field("client_id") clientId: String,
        @Field("code") code: String,
        @Field("redirect_uri") redirectUri: String = "buildbox://oauth/callback",
        @Field("code_verifier") codeVerifier: String? = null
    ): Response<OAuthTokenResponseDto>

    @FormUrlEncoded
    @POST("login/oauth/access_token")
    suspend fun pollAccessToken(
        @Field("client_id") clientId: String,
        @Field("device_code") deviceCode: String,
        @Field("grant_type") grantType: String = "urn:ietf:params:oauth:grant-type:device_code"
    ): Response<OAuthTokenResponseDto>


    companion object {
        fun create(): GitHubOAuthService {
            val client = OkHttpClient.Builder()
                .addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .header("Accept", "application/json")
                        .build()
                    chain.proceed(request)
                }
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .build()

            return Retrofit.Builder()
                .baseUrl("https://github.com/")
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create())
                .build()
                .create(GitHubOAuthService::class.java)
        }
    }
}

@JsonClass(generateAdapter = true)
data class GitHubActionsPublicKeyDto(
    @Json(name = "key_id") val keyId: String = "",
    val key: String = ""
)

@JsonClass(generateAdapter = true)
data class GitHubActionsSecretItemDto(
    val name: String = "",
    @Json(name = "created_at") val createdAt: String? = null,
    @Json(name = "updated_at") val updatedAt: String? = null
)

@JsonClass(generateAdapter = true)
data class GitHubActionsSecretsListDto(
    @Json(name = "total_count") val totalCount: Int = 0,
    val secrets: List<GitHubActionsSecretItemDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class PutGitHubActionsSecretRequestDto(
    @Json(name = "encrypted_value") val encryptedValue: String,
    @Json(name = "key_id") val keyId: String
)

interface GitHubApiService {
    @GET("user")
    suspend fun getAuthenticatedUser(
        @Header("Authorization") authHeader: String
    ): Response<GitHubUserDto>

    @GET("repos/{owner}/{repo}")
    suspend fun getRepository(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<GitHubRepoDto>

    @PATCH("repos/{owner}/{repo}")
    suspend fun updateRepositoryVisibility(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body body: UpdateRepoVisibilityRequestDto
    ): Response<GitHubRepoDto>

    @POST("user/repos")
    suspend fun createRepository(
        @Header("Authorization") authHeader: String,
        @Body body: CreateRepoRequestDto
    ): Response<GitHubRepoDto>

    @GET("search/repositories")
    suspend fun searchRepositories(
        @Header("Authorization") authHeader: String?,
        @Query("q") query: String,
        @Query("sort") sort: String = "stars",
        @Query("order") order: String = "desc",
        @Query("per_page") perPage: Int = 25,
        @Query("page") page: Int = 1
    ): Response<GitHubRepoSearchResponseDto>

    @GET("user/repos")
    suspend fun getUserRepos(
        @Header("Authorization") authHeader: String,
        @Query("sort") sort: String = "updated",
        @Query("per_page") perPage: Int = 50
    ): Response<List<GitHubRepoDto>>

    @GET("repos/{owner}/{repo}/branches")
    suspend fun getRepoBranches(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<List<GitHubBranchDto>>

    @GET("repos/{owner}/{repo}/contents/{path}")
    suspend fun listRepoContents(
        @Header("Authorization") authHeader: String?,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("path", encoded = true) path: String = "",
        @Query("ref") ref: String
    ): Response<List<GitHubDirEntryDto>>

    @GET("repos/{owner}/{repo}/readme")
    suspend fun getRepoReadme(
        @Header("Authorization") authHeader: String?,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("ref") ref: String
    ): Response<GitHubContentDto>

    @GET("repos/{owner}/{repo}/contents/{path}")
    suspend fun getFileContent(
        @Header("Authorization") authHeader: String?,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("path", encoded = true) path: String,
        @Query("ref") ref: String
    ): Response<GitHubContentDto>

    @PUT("repos/{owner}/{repo}/contents/{path}")
    suspend fun putFileContent(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("path", encoded = true) path: String,
        @Body body: PutFileRequestDto
    ): Response<PutFileResponseDto>

    @GET("repos/{owner}/{repo}/git/trees/{tree_sha}")
    suspend fun getGitTreeRecursive(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("tree_sha", encoded = true) treeSha: String,
        @Query("recursive") recursive: Int = 1
    ): Response<GitTreeListResponseDto>

    @retrofit2.http.HTTP(method = "DELETE", path = "repos/{owner}/{repo}/contents/{path}", hasBody = true)
    suspend fun deleteFileContent(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("path", encoded = true) path: String,
        @Body body: DeleteFileRequestDto
    ): Response<Unit>

    @GET("repos/{owner}/{repo}/git/ref/heads/{branch}")
    suspend fun getBranchRef(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("branch", encoded = true) branch: String
    ): Response<GitRefDto>

    @GET("repos/{owner}/{repo}/git/commits/{commit_sha}")
    suspend fun getGitCommit(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("commit_sha") commitSha: String
    ): Response<GitCommitObjectDto>

    @POST("repos/{owner}/{repo}/git/blobs")
    suspend fun createBlob(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body body: CreateBlobRequestDto
    ): Response<CreateBlobResponseDto>

    @POST("repos/{owner}/{repo}/git/trees")
    suspend fun createTree(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body body: CreateTreeRequestDto
    ): Response<CreateTreeResponseDto>

    @POST("repos/{owner}/{repo}/git/commits")
    suspend fun createCommit(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body body: CreateCommitRequestDto
    ): Response<GitCommitObjectDto>

    @POST("repos/{owner}/{repo}/git/refs")
    suspend fun createGitRef(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body body: CreateRefRequestDto
    ): Response<GitRefDto>

    @PATCH("repos/{owner}/{repo}/git/refs/heads/{branch}")
    suspend fun updateBranchRef(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("branch", encoded = true) branch: String,
        @Body body: UpdateRefRequestDto
    ): Response<GitRefDto>

    @POST("repos/{owner}/{repo}/actions/workflows/{workflow_id}/dispatches")
    suspend fun dispatchWorkflow(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("workflow_id") workflowId: String,
        @Body body: WorkflowDispatchRequestDto
    ): Response<Unit>

    @GET("repos/{owner}/{repo}/actions/runs")
    suspend fun listWorkflowRuns(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("per_page") perPage: Int = 10
    ): Response<WorkflowRunsResponseDto>

    @GET("repos/{owner}/{repo}/actions/runs/{run_id}/jobs")
    suspend fun listWorkflowRunJobs(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("run_id") runId: Long
    ): Response<WorkflowJobsResponseDto>

    @GET("repos/{owner}/{repo}/actions/runs/{run_id}/artifacts")
    suspend fun listRunArtifacts(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("run_id") runId: Long
    ): Response<ArtifactsResponseDto>

    @GET("repos/{owner}/{repo}/releases/latest")
    suspend fun getLatestRelease(
        @Header("Authorization") authHeader: String?,
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<GitHubReleaseDto>

    @GET("repos/{owner}/{repo}/releases/tags/{tag}")
    suspend fun getReleaseByTag(
        @Header("Authorization") authHeader: String?,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("tag") tag: String
    ): Response<GitHubReleaseDto>

    @GET("repos/{owner}/{repo}/pages")
    suspend fun getGitHubPagesInfo(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<GitHubPagesInfoDto>

    @POST("repos/{owner}/{repo}/pages")
    suspend fun createGitHubPages(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body body: CreateGitHubPagesRequestDto
    ): Response<GitHubPagesInfoDto>

    @PUT("repos/{owner}/{repo}/pages")
    suspend fun updateGitHubPages(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body body: CreateGitHubPagesRequestDto
    ): Response<Unit>

    @POST("repos/{owner}/{repo}/actions/runs/{run_id}/cancel")
    suspend fun cancelWorkflowRun(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("run_id") runId: Long
    ): Response<Unit>


    @GET("repos/{owner}/{repo}/actions/secrets/public-key")
    suspend fun getActionsPublicKey(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<GitHubActionsPublicKeyDto>

    @GET("repos/{owner}/{repo}/actions/secrets")
    suspend fun listActionsSecrets(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("per_page") perPage: Int = 50
    ): Response<GitHubActionsSecretsListDto>

    @PUT("repos/{owner}/{repo}/actions/secrets/{secret_name}")
    suspend fun createOrUpdateActionsSecret(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("secret_name") secretName: String,
        @Body body: PutGitHubActionsSecretRequestDto
    ): Response<Unit>

    companion object {
        fun createHttpClient(): OkHttpClient {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
                redactHeader("Authorization")
                redactHeader("Cookie")
            }
            val dispatcher = okhttp3.Dispatcher().apply {
                maxRequests = 32
                maxRequestsPerHost = 12
            }
            val connectionPool = okhttp3.ConnectionPool(16, 5, TimeUnit.MINUTES)
            return OkHttpClient.Builder()
                .dispatcher(dispatcher)
                .connectionPool(connectionPool)
                .retryOnConnectionFailure(true)
                .addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .header("Accept", "application/vnd.github+json")
                        .header("X-GitHub-Api-Version", "2022-11-28")
                        .header("User-Agent", "BuildBox-Android")
                        .build()
                    chain.proceed(request)
                }
                .addInterceptor(logging)
                .connectTimeout(25, TimeUnit.SECONDS)
                .readTimeout(120, TimeUnit.SECONDS)
                .writeTimeout(180, TimeUnit.SECONDS)
                .build()
        }

        fun create(): GitHubApiService {
            return Retrofit.Builder()
                .baseUrl("https://api.github.com/")
                .client(createHttpClient())
                .addConverterFactory(MoshiConverterFactory.create())
                .build()
                .create(GitHubApiService::class.java)
        }
    }
}
