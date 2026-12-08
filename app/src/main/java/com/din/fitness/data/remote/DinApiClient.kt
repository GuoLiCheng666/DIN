package com.din.fitness.data.remote

import android.content.Context
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

data class HealthStatusDto(
    val service: String,
    val version: String,
    val users: Int,
    val posts: Int
)

data class CloudUserDto(
    val id: Long,
    val username: String,
    val nickname: String,
    val bio: String,
    val avatarColorHex: Long,
    val avatarUrl: String?,
    val streakDays: Int,
    val totalCheckins: Int,
    val postCount: Int
)

data class AuthResponseDto(
    val token: String,
    val user: CloudUserDto
)

data class RemoteCommentDto(
    val id: Long,
    val postId: Long,
    val authorName: String,
    val content: String,
    val createdAt: Long,
    val isOwnComment: Boolean
)

data class RemotePostDto(
    val id: Long,
    val authorName: String,
    val authorTagline: String,
    val authorAvatarColorHex: Long,
    val authorAvatarUrl: String?,
    val content: String,
    val imageUrl: String?,
    val workoutTag: String?,
    val createdAt: Long,
    val likeCount: Int,
    val isLiked: Boolean,
    val isSaved: Boolean,
    val isOwnPost: Boolean,
    val comments: List<RemoteCommentDto>
)

data class CheckInBuddyDto(
    val userId: Long,
    val nickname: String,
    val avatarColorHex: Long,
    val avatarUrl: String?,
    val weekCheckins: Int,
    val streakDays: Int
)

data class CheckInSyncResultDto(
    val date: String,
    val streakDays: Int,
    val totalDays: Int
)

/**
 * DIN 动印多人云端社区 REST API 客户端（基于 OkHttp + 原生 JSON，零反射问题，适配国内任意自建/云服务器）
 */
class DinApiClient {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    fun normalizeBaseUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isEmpty()) return "http://10.0.2.2:8080"
        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "http://$trimmed"
        }
    }

    fun resolveAssetUrl(baseUrl: String, relativeOrFull: String?): String? {
        if (relativeOrFull.isNullOrBlank()) return null
        if (relativeOrFull.startsWith("http://") || relativeOrFull.startsWith("https://") || relativeOrFull.startsWith("file://")) {
            return relativeOrFull
        }
        return "${normalizeBaseUrl(baseUrl)}$relativeOrFull"
    }

    suspend fun healthCheck(baseUrl: String): Result<HealthStatusDto> = withContext(Dispatchers.IO) {
        runCatching {
            val json = executeJson(baseUrl, "GET", "/api/v1/health", null, null)
            HealthStatusDto(
                service = json.optString("service", "DIN Server"),
                version = json.optString("version", "2.1.0"),
                users = json.optInt("users", 0),
                posts = json.optInt("posts", 0)
            )
        }
    }

    suspend fun register(
        baseUrl: String,
        username: String,
        password: String,
        nickname: String
    ): Result<AuthResponseDto> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("username", username.trim())
                put("password", password)
                put("nickname", nickname.trim())
            }
            val json = executeJson(baseUrl, "POST", "/api/v1/auth/register", null, payload)
            parseAuthResponse(baseUrl, json)
        }
    }

    suspend fun login(
        baseUrl: String,
        username: String,
        password: String
    ): Result<AuthResponseDto> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("username", username.trim())
                put("password", password)
            }
            val json = executeJson(baseUrl, "POST", "/api/v1/auth/login", null, payload)
            parseAuthResponse(baseUrl, json)
        }
    }

    suspend fun fetchPosts(
        baseUrl: String,
        token: String?,
        filter: String = "all"
    ): Result<List<RemotePostDto>> = withContext(Dispatchers.IO) {
        runCatching {
            val json = executeJson(baseUrl, "GET", "/api/v1/posts?filter=$filter&limit=40", token, null)
            val arr = json.optJSONArray("posts")
            val result = mutableListOf<RemotePostDto>()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val commentsArr = obj.optJSONArray("comments")
                    val comments = mutableListOf<RemoteCommentDto>()
                    if (commentsArr != null) {
                        for (j in 0 until commentsArr.length()) {
                            val c = commentsArr.getJSONObject(j)
                            comments.add(
                                RemoteCommentDto(
                                    id = c.getLong("id"),
                                    postId = c.getLong("postId"),
                                    authorName = c.optString("authorName", "伙伴"),
                                    content = c.optString("content", ""),
                                    createdAt = c.optLong("createdAt", System.currentTimeMillis()),
                                    isOwnComment = c.optBoolean("isOwnComment", false)
                                )
                            )
                        }
                    }
                    result.add(
                        RemotePostDto(
                            id = obj.getLong("id"),
                            authorName = obj.optString("authorName", "伙伴"),
                            authorTagline = obj.optString("authorTagline", ""),
                            authorAvatarColorHex = obj.optLong("authorAvatarColorHex", 0xFFF26D4BL),
                            authorAvatarUrl = resolveAssetUrl(baseUrl, obj.optString("authorAvatarUrl").takeIf { it.isNotBlank() && it != "null" }),
                            content = obj.optString("content", ""),
                            imageUrl = resolveAssetUrl(baseUrl, obj.optString("imageUrl").takeIf { it.isNotBlank() && it != "null" }),
                            workoutTag = obj.optString("workoutTag").takeIf { it.isNotBlank() && it != "null" },
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                            likeCount = obj.optInt("likeCount", 0),
                            isLiked = obj.optBoolean("isLiked", false),
                            isSaved = obj.optBoolean("isSaved", false),
                            isOwnPost = obj.optBoolean("isOwnPost", false),
                            comments = comments
                        )
                    )
                }
            }
            result
        }
    }

    suspend fun createPost(
        baseUrl: String,
        token: String,
        content: String,
        imageBase64: String?,
        workoutTag: String?
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("content", content)
                if (!imageBase64.isNullOrBlank()) put("imageBase64", imageBase64)
                if (!workoutTag.isNullOrBlank()) put("workoutTag", workoutTag)
            }
            val json = executeJson(baseUrl, "POST", "/api/v1/posts", token, payload)
            json.getLong("id")
        }
    }

    suspend fun toggleLike(baseUrl: String, token: String, postId: Long): Result<Pair<Boolean, Int>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val json = executeJson(baseUrl, "POST", "/api/v1/posts/$postId/like", token, JSONObject())
                json.getBoolean("isLiked") to json.getInt("likeCount")
            }
        }

    suspend fun toggleSave(baseUrl: String, token: String, postId: Long): Result<Boolean> =
        withContext(Dispatchers.IO) {
            runCatching {
                val json = executeJson(baseUrl, "POST", "/api/v1/posts/$postId/save", token, JSONObject())
                json.getBoolean("isSaved")
            }
        }

    suspend fun deletePost(baseUrl: String, token: String, postId: Long): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                executeJson(baseUrl, "DELETE", "/api/v1/posts/$postId", token, null)
                Unit
            }
        }

    suspend fun addComment(
        baseUrl: String,
        token: String,
        postId: Long,
        content: String
    ): Result<RemoteCommentDto> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply { put("content", content) }
            val c = executeJson(baseUrl, "POST", "/api/v1/posts/$postId/comments", token, payload)
            RemoteCommentDto(
                id = c.getLong("id"),
                postId = c.getLong("postId"),
                authorName = c.optString("authorName", "我"),
                content = c.optString("content", content),
                createdAt = c.optLong("createdAt", System.currentTimeMillis()),
                isOwnComment = true
            )
        }
    }

    suspend fun deleteComment(baseUrl: String, token: String, commentId: Long): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                executeJson(baseUrl, "DELETE", "/api/v1/comments/$commentId", token, null)
                Unit
            }
        }

    suspend fun submitCheckIn(
        baseUrl: String,
        token: String,
        date: String,
        mood: String,
        note: String,
        habitsSummary: String,
        waterCups: Int,
        workoutMinutes: Int
    ): Result<CheckInSyncResultDto> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("date", date)
                put("mood", mood)
                put("note", note)
                put("habitsSummary", habitsSummary)
                put("waterCups", waterCups)
                put("workoutMinutes", workoutMinutes)
            }
            val json = executeJson(baseUrl, "POST", "/api/v1/checkins", token, payload)
            CheckInSyncResultDto(
                date = json.optString("date", date),
                streakDays = json.optInt("streakDays", 1),
                totalDays = json.optInt("totalDays", 1)
            )
        }
    }

    suspend fun fetchLeaderboard(baseUrl: String): Result<List<CheckInBuddyDto>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val json = executeJson(baseUrl, "GET", "/api/v1/leaderboard/checkins", null, null)
                val arr = json.optJSONArray("buddies")
                val list = mutableListOf<CheckInBuddyDto>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val b = arr.getJSONObject(i)
                        list.add(
                            CheckInBuddyDto(
                                userId = b.getLong("userId"),
                                nickname = b.optString("nickname", "伙伴"),
                                avatarColorHex = b.optLong("avatarColorHex", 0xFFF26D4BL),
                                avatarUrl = resolveAssetUrl(baseUrl, b.optString("avatarUrl").takeIf { it.isNotBlank() && it != "null" }),
                                weekCheckins = b.optInt("weekCheckins", 1),
                                streakDays = b.optInt("streakDays", 1)
                            )
                        )
                    }
                }
                list
            }
        }

    suspend fun encodeLocalImageToBase64(context: Context, uriString: String?): String? =
        withContext(Dispatchers.IO) {
            if (uriString.isNullOrBlank()) return@withContext null
            try {
                val bytes = if (uriString.startsWith("file://")) {
                    File(Uri.parse(uriString).path ?: return@withContext null).readBytes()
                } else {
                    context.contentResolver.openInputStream(Uri.parse(uriString))?.use { it.readBytes() }
                } ?: return@withContext null
                if (bytes.size > 4_800_000) return@withContext null
                Base64.encodeToString(bytes, Base64.NO_WRAP)
            } catch (_: Exception) {
                null
            }
        }

    private fun parseAuthResponse(baseUrl: String, json: JSONObject): AuthResponseDto {
        val u = json.getJSONObject("user")
        return AuthResponseDto(
            token = json.getString("token"),
            user = CloudUserDto(
                id = u.getLong("id"),
                username = u.getString("username"),
                nickname = u.getString("nickname"),
                bio = u.optString("bio", ""),
                avatarColorHex = u.optLong("avatarColorHex", 0xFFF26D4BL),
                avatarUrl = resolveAssetUrl(baseUrl, u.optString("avatarUrl").takeIf { it.isNotBlank() && it != "null" }),
                streakDays = u.optInt("streakDays", 0),
                totalCheckins = u.optInt("totalCheckins", 0),
                postCount = u.optInt("postCount", 0)
            )
        )
    }

    private fun executeJson(
        baseUrl: String,
        method: String,
        path: String,
        token: String?,
        body: JSONObject?
    ): JSONObject {
        val fullUrl = "${normalizeBaseUrl(baseUrl)}$path"
        val builder = Request.Builder().url(fullUrl)
        if (!token.isNullOrBlank()) {
            builder.header("Authorization", "Bearer $token")
        }
        when (method) {
            "GET" -> builder.get()
            "DELETE" -> builder.delete()
            "POST" -> builder.post((body?.toString() ?: "{}").toRequestBody(jsonMediaType))
            "PATCH" -> builder.patch((body?.toString() ?: "{}").toRequestBody(jsonMediaType))
        }
        client.newCall(builder.build()).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            val parsed = runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
            if (!response.isSuccessful) {
                val msg = parsed.optString("error").ifBlank { "请求失败 (HTTP ${response.code})" }
                throw IllegalStateException(msg)
            }
            return parsed
        }
    }
}
