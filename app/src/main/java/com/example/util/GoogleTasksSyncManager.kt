package com.example.util

import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.coroutines.resume

data class GoogleTaskItem(
  val googleTaskId: String,
  val title: String,
  val notes: String,
  val dueDate: String?, // YYYY-MM-DD
  val listTitle: String
)

/**
 * Official Google Sign-In OAuth + Google Tasks REST v1 client (read-only scope).
 * Uses `https://www.googleapis.com/auth/tasks.readonly` granted during OAuth setup.
 */
object GoogleTasksSyncManager {
  const val TASKS_READONLY_SCOPE = "https://www.googleapis.com/auth/tasks.readonly"
  private const val TASKS_API_BASE = "https://tasks.googleapis.com/tasks/v1"

  fun getSignInClient(context: Context): GoogleSignInClient {
    val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
      .requestEmail()
      .requestScopes(Scope(TASKS_READONLY_SCOPE))
      .build()
    return GoogleSignIn.getClient(context, gso)
  }

  fun getSignInIntent(context: Context): Intent = getSignInClient(context).signInIntent

  fun getConnectedAccount(context: Context): GoogleSignInAccount? {
    val account = GoogleSignIn.getLastSignedInAccount(context) ?: return null
    val hasScope = GoogleSignIn.hasPermissions(account, Scope(TASKS_READONLY_SCOPE))
    return if (hasScope) account else null
  }

  fun getConnectedEmail(context: Context): String? = getConnectedAccount(context)?.email

  fun handleSignInResult(data: Intent?): Result<GoogleSignInAccount> {
    return try {
      val task = GoogleSignIn.getSignedInAccountFromIntent(data)
      val account = task.getResult(ApiException::class.java)
      Result.success(account)
    } catch (e: ApiException) {
      val msg = when (e.statusCode) {
        10 -> "Google sign-in config error (code 10): this app's signing fingerprint (SHA-1) or Google Tasks OAuth client isn't registered yet for com.aistudio.habittracker.uqxvp. Finish free setup and retry."
        12500 -> "Google sign-in failed (code 12500): check Google Cloud OAuth consent screen & make sure your email is listed as a test user."
        7 -> "Network error during Google sign-in. Check your internet connection and try again."
        12501 -> "Google sign-in was cancelled."
        else -> "Google sign-in failed (code ${e.statusCode}). Please try again."
      }
      Result.failure(Exception(msg))
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun disconnect(context: Context): Boolean = withContext(Dispatchers.IO) {
    val client = getSignInClient(context)
    try {
      val account = GoogleSignIn.getLastSignedInAccount(context)?.account
      if (account != null) {
        try {
          val token = GoogleAuthUtil.getToken(context, account, "oauth2:$TASKS_READONLY_SCOPE")
          GoogleAuthUtil.clearToken(context, token)
        } catch (_: Exception) {}
      }
    } catch (_: Exception) {}
    suspendCancellableCoroutine { cont ->
      client.signOut()
        .addOnCompleteListener { if (cont.isActive) cont.resume(true) }
    }
  }

  suspend fun fetchAllOpenTasks(context: Context): Result<List<GoogleTaskItem>> = withContext(Dispatchers.IO) {
    val account = getConnectedAccount(context)
      ?: return@withContext Result.failure(IllegalStateException("Please connect your Google account first."))
    val androidAccount = account.account
      ?: return@withContext Result.failure(IllegalStateException("Google account email unavailable. Please reconnect."))

    try {
      var token = GoogleAuthUtil.getToken(context, androidAccount, "oauth2:$TASKS_READONLY_SCOPE")
      val firstAttempt = fetchWithToken(token)
      if (firstAttempt.isFailure && firstAttempt.exceptionOrNull()?.message?.contains("401") == true) {
        GoogleAuthUtil.clearToken(context, token)
        token = GoogleAuthUtil.getToken(context, androidAccount, "oauth2:$TASKS_READONLY_SCOPE")
        return@withContext fetchWithToken(token)
      }
      firstAttempt
    } catch (e: Exception) {
      Result.failure(Exception("Could not authorize Google Tasks: ${e.message ?: "check connection"}"))
    }
  }

  private fun fetchWithToken(accessToken: String): Result<List<GoogleTaskItem>> {
    return try {
      val listsJson = httpGet("$TASKS_API_BASE/users/@me/lists?maxResults=50", accessToken)
      val lists = parseTaskListsJson(listsJson)
      val allItems = mutableListOf<GoogleTaskItem>()
      for ((listId, listTitle) in lists) {
        val encodedId = URLEncoder.encode(listId, "UTF-8")
        val tasksUrl = "$TASKS_API_BASE/lists/$encodedId/tasks?showCompleted=false&showHidden=false&maxResults=100"
        val tasksJson = httpGet(tasksUrl, accessToken)
        allItems.addAll(parseTasksJson(tasksJson, listTitle))
      }
      Result.success(allItems)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  private fun httpGet(urlStr: String, bearerToken: String): String {
    val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
      requestMethod = "GET"
      connectTimeout = 15_000
      readTimeout = 20_000
      setRequestProperty("Authorization", "Bearer $bearerToken")
      setRequestProperty("Accept", "application/json")
    }
    return try {
      val code = conn.responseCode
      val stream = if (code in 200..299) conn.inputStream else conn.errorStream
      val body = stream?.let { BufferedReader(InputStreamReader(it)).use { r -> r.readText() } }.orEmpty()
      if (code !in 200..299) {
        throw IllegalStateException("Google Tasks API returned HTTP $code")
      }
      body
    } finally {
      conn.disconnect()
    }
  }

  /**
   * Pure JSON parser for `/users/@me/lists`.
   */
  fun parseTaskListsJson(rawJson: String): List<Pair<String, String>> {
    if (rawJson.isBlank()) return emptyList()
    val root = JSONObject(rawJson)
    val arr = root.optJSONArray("items") ?: return emptyList()
    val out = mutableListOf<Pair<String, String>>()
    for (i in 0 until arr.length()) {
      val obj = arr.optJSONObject(i) ?: continue
      val id = obj.optString("id", "").trim()
      val title = obj.optString("title", "Google Tasks").trim().ifBlank { "Google Tasks" }
      if (id.isNotBlank()) out.add(id to title)
    }
    return out
  }

  /**
   * Pure JSON parser for `/lists/{id}/tasks`. Extracts YYYY-MM-DD from RFC 3339 `due` timestamp.
   */
  fun parseTasksJson(rawJson: String, listTitle: String): List<GoogleTaskItem> {
    if (rawJson.isBlank()) return emptyList()
    val root = JSONObject(rawJson)
    val arr = root.optJSONArray("items") ?: return emptyList()
    val out = mutableListOf<GoogleTaskItem>()
    for (i in 0 until arr.length()) {
      val obj = arr.optJSONObject(i) ?: continue
      val status = obj.optString("status", "")
      if (status.equals("completed", ignoreCase = true)) continue
      if (obj.optBoolean("deleted", false) || obj.optBoolean("hidden", false)) continue
      val id = obj.optString("id", "").trim()
      val title = obj.optString("title", "").trim()
      if (id.isBlank() || title.isBlank()) continue
      val notes = obj.optString("notes", "").trim()
      val rawDue = obj.optString("due", "").trim()
      val dueDate = if (rawDue.length >= 10 && Regex("""\d{4}-\d{2}-\d{2}""").matches(rawDue.substring(0, 10))) {
        rawDue.substring(0, 10)
      } else null
      out.add(
        GoogleTaskItem(
          googleTaskId = id,
          title = title,
          notes = notes,
          dueDate = dueDate,
          listTitle = listTitle
        )
      )
    }
    return out
  }

  /**
   * Pure deduplication filter returning only new tasks not already present in [existingGoogleTaskIds].
   */
  fun filterNewTasks(
    fetched: List<GoogleTaskItem>,
    existingGoogleTaskIds: Set<String>
  ): List<GoogleTaskItem> {
    return fetched.filter { it.googleTaskId !in existingGoogleTaskIds }
  }
}
