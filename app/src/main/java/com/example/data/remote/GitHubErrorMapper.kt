package com.example.data.remote

import retrofit2.Response

/**
 * Maps GitHub REST API HTTP status codes and rate-limit headers into clear, actionable messages.
 */
object GitHubErrorMapper {

    enum class ErrorKind {
        UNAUTHORIZED,
        RATE_LIMITED,
        FORBIDDEN_PERMISSION,
        NOT_FOUND,
        CONFLICT,
        ARTIFACT_EXPIRED,
        VALIDATION_FAILED,
        SERVER_OR_OTHER
    }

    data class MappedError(
        val kind: ErrorKind,
        val userMessage: String,
        val retryAfterSeconds: Long? = null
    )

    fun mapHttpFailure(
        code: Int,
        operationLabel: String,
        headers: okhttp3.Headers? = null,
        errorBody: String? = null
    ): MappedError {
        val retryAfter = headers?.get("Retry-After")?.trim()?.toLongOrNull()
        val rateRemaining = headers?.get("X-RateLimit-Remaining")?.trim()?.toLongOrNull()
        val rateResetEpoch = headers?.get("X-RateLimit-Reset")?.trim()?.toLongOrNull()

        return when (code) {
            401 -> MappedError(
                kind = ErrorKind.UNAUTHORIZED,
                userMessage = "انتهت صلاحية جلسة GitHub أو تم إلغاء الرمز (401). يرجى إعادة تسجيل الدخول."
            )
            403 -> {
                if (rateRemaining == 0L || retryAfter != null || errorBody?.contains("rate limit", ignoreCase = true) == true) {
                    val waitHint = computeWaitHint(retryAfter, rateResetEpoch)
                    MappedError(
                        kind = ErrorKind.RATE_LIMITED,
                        userMessage = "تم تجاوز حد طلبات GitHub API مؤقتاً (403). $waitHint",
                        retryAfterSeconds = retryAfter
                    )
                } else {
                    MappedError(
                        kind = ErrorKind.FORBIDDEN_PERMISSION,
                        userMessage = "لا تملك صلاحية كافية لتنفيذ: $operationLabel (403). تحقق من أذونات الحساب أو المستودع."
                    )
                }
            }
            429 -> {
                val waitHint = computeWaitHint(retryAfter, rateResetEpoch)
                MappedError(
                    kind = ErrorKind.RATE_LIMITED,
                    userMessage = "طلبات متكررة لـ GitHub API (429). $waitHint",
                    retryAfterSeconds = retryAfter
                )
            }
            404 -> MappedError(
                kind = ErrorKind.NOT_FOUND,
                userMessage = "لم يتم العثور على المورد المطلوب لـ $operationLabel (404). تأكد من وجود المستودع أو الفرع وصلاحية الوصول."
            )
            409 -> MappedError(
                kind = ErrorKind.CONFLICT,
                userMessage = "تعارض في التحديث لـ $operationLabel (409): تغيّر الفرع على GitHub أثناء العملية. حدّث الحالة ثم أعد المحاولة."
            )
            410 -> MappedError(
                kind = ErrorKind.ARTIFACT_EXPIRED,
                userMessage = "انتهت صلاحية الحزمة أو تم حذفها من GitHub (410 Gone). أعد تشغيل البناء للحصول على حزمة جديدة."
            )
            422 -> MappedError(
                kind = ErrorKind.VALIDATION_FAILED,
                userMessage = "رفض GitHub البيانات المرسلة أثناء $operationLabel (422). تحقق من الاسم أو المسار أو المدخلات."
            )
            else -> MappedError(
                kind = ErrorKind.SERVER_OR_OTHER,
                userMessage = "تعذّر إتمام $operationLabel (HTTP $code)."
            )
        }
    }

    fun <T> mapResponse(response: Response<T>, operationLabel: String): MappedError {
        val rawBody = runCatching { response.errorBody()?.string() }.getOrNull()
        return mapHttpFailure(
            code = response.code(),
            operationLabel = operationLabel,
            headers = response.headers(),
            errorBody = rawBody
        )
    }

    private fun computeWaitHint(retryAfterSeconds: Long?, resetEpochSeconds: Long?): String {
        if (retryAfterSeconds != null && retryAfterSeconds > 0) {
            return "انتظر حوالي $retryAfterSeconds ثانية ثم أعد المحاولة."
        }
        if (resetEpochSeconds != null) {
            val nowSec = System.currentTimeMillis() / 1000L
            val diff = (resetEpochSeconds - nowSec).coerceAtLeast(1L)
            return "يُعاد فتح الحد بعد حوالي ${(diff / 60L).coerceAtLeast(1L)} دقيقة."
        }
        return "انتظر قليلاً ثم أعد المحاولة."
    }
}
