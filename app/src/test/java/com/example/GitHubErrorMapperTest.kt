package com.example

import com.example.data.remote.GitHubErrorMapper
import okhttp3.Headers
import org.junit.Assert.assertEquals
import org.junit.Test

class GitHubErrorMapperTest {

    @Test
    fun `maps 401 and 410 and 404 accurately`() {
        assertEquals(
            GitHubErrorMapper.ErrorKind.UNAUTHORIZED,
            GitHubErrorMapper.mapHttpFailure(401, "fetch").kind
        )
        assertEquals(
            GitHubErrorMapper.ErrorKind.ARTIFACT_EXPIRED,
            GitHubErrorMapper.mapHttpFailure(410, "download").kind
        )
        assertEquals(
            GitHubErrorMapper.ErrorKind.NOT_FOUND,
            GitHubErrorMapper.mapHttpFailure(404, "repo").kind
        )
    }

    @Test
    fun `distinguishes 403 rate limit from 403 permission error`() {
        val rateLimited = GitHubErrorMapper.mapHttpFailure(
            code = 403,
            operationLabel = "sync",
            headers = Headers.headersOf("X-RateLimit-Remaining", "0", "Retry-After", "45")
        )
        assertEquals(GitHubErrorMapper.ErrorKind.RATE_LIMITED, rateLimited.kind)
        assertEquals(45L, rateLimited.retryAfterSeconds)

        val forbidden = GitHubErrorMapper.mapHttpFailure(
            code = 403,
            operationLabel = "sync",
            headers = Headers.headersOf("X-RateLimit-Remaining", "4999")
        )
        assertEquals(GitHubErrorMapper.ErrorKind.FORBIDDEN_PERMISSION, forbidden.kind)
    }
}
