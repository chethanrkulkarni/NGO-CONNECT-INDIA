package com.example.google

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

sealed interface ScopeAuthOutcome {
    data class Authorized(val accessToken: String) : ScopeAuthOutcome
    data class NeedsUserConsent(val pendingIntent: PendingIntent) : ScopeAuthOutcome
    data class Failed(val message: String) : ScopeAuthOutcome
}

/**
 * Manages incremental Google OAuth 2.0 authorization via Google Identity Services
 * (`Identity.getAuthorizationClient`).
 *
 * Security design:
 * - Requests ONLY the scopes needed for the specific Google service being used.
 * - Never persists access tokens to SharedPreferences, Room, or disk (in-memory only).
 * - Automatically invalidates expired tokens (55-minute TTL or HTTP 401) and re-authorizes cleanly.
 * - Supports real OAuth 2.0 token revocation via https://oauth2.googleapis.com/revoke.
 */
class GoogleWorkspaceAuthManager(
    private val context: Context,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    private data class CachedToken(
        val accessToken: String,
        val grantedScopes: Set<String>,
        val acquiredAtMillis: Long
    ) {
        fun isFresh(): Boolean = (System.currentTimeMillis() - acquiredAtMillis) < TOKEN_TTL_MS
    }

    private val tokenCache = ConcurrentHashMap<GoogleWorkspaceService, CachedToken>()

    companion object {
        private const val TAG = "GoogleOAuthManager"
        private const val TOKEN_TTL_MS = 50L * 60L * 1000L // Refresh proactively before 60m expiry
        private const val REVOKE_ENDPOINT = "https://oauth2.googleapis.com/revoke"
        const val GOOGLE_PERMISSIONS_URL = "https://myaccount.google.com/permissions"
    }

    fun getConnectedServices(): Set<GoogleWorkspaceService> =
        tokenCache.filterValues { it.isFresh() }.keys.toSet()

    fun getCachedToken(service: GoogleWorkspaceService): String? {
        val entry = tokenCache[service] ?: return null
        return if (entry.isFresh()) entry.accessToken else {
            tokenCache.remove(service)
            null
        }
    }

    fun invalidateToken(service: GoogleWorkspaceService) {
        tokenCache.remove(service)
    }

    fun clearAllInMemoryTokens() {
        tokenCache.clear()
    }

    /**
     * Verifies the currently authenticated Firebase + Google user identity and session token.
     */
    suspend fun verifyIdentitySession(): VerifiedIdentitySummary {
        val user = try {
            Firebase.auth.currentUser
        } catch (_: Exception) {
            null
        } ?: return VerifiedIdentitySummary(sessionActive = false)
        return try {
            val tokenResult = user.getIdToken(false).await()
            val provider = user.providerData.firstOrNull { it.providerId != "firebase" }?.providerId
                ?: "google.com"
            VerifiedIdentitySummary(
                uid = user.uid,
                displayName = user.displayName?.ifBlank { "Verified Google User" } ?: "Verified Google User",
                email = user.email.orEmpty(),
                emailVerified = user.isEmailVerified,
                providerId = provider,
                sessionActive = !tokenResult.token.isNullOrBlank()
            )
        } catch (e: Exception) {
            Log.w(TAG, "Identity session verification check failed: ${e.message}")
            VerifiedIdentitySummary(
                uid = user.uid,
                displayName = user.displayName.orEmpty(),
                email = user.email.orEmpty(),
                emailVerified = user.isEmailVerified,
                sessionActive = false
            )
        }
    }

    /**
     * Requests incremental OAuth 2.0 authorization for a single Google Workspace service.
     * Returns an access token immediately if already granted, or a PendingIntent to display
     * Google's official OAuth consent screen.
     */
    suspend fun authorizeService(
        service: GoogleWorkspaceService,
        forceRefresh: Boolean = false
    ): ScopeAuthOutcome {
        if (!forceRefresh) {
            getCachedToken(service)?.let { return ScopeAuthOutcome.Authorized(it) }
        } else {
            tokenCache.remove(service)
        }

        val requestedScopes = service.scopes.map { Scope(it) }
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(requestedScopes)
            .build()

        return try {
            val result: AuthorizationResult = Identity.getAuthorizationClient(context)
                .authorize(request)
                .await()

            if (result.hasResolution()) {
                val pendingIntent = result.pendingIntent
                if (pendingIntent != null) {
                    ScopeAuthOutcome.NeedsUserConsent(pendingIntent)
                } else {
                    ScopeAuthOutcome.Failed("Google consent screen could not be opened. Please try again.")
                }
            } else {
                val token = result.accessToken
                if (!token.isNullOrBlank()) {
                    cacheToken(service, token, result.grantedScopes.toSet())
                    ScopeAuthOutcome.Authorized(token)
                } else {
                    ScopeAuthOutcome.Failed("Google did not return an access token for ${service.title}.")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "OAuth authorization failed for ${service.name}", e)
            ScopeAuthOutcome.Failed(
                e.localizedMessage ?: "Could not connect ${service.title}. Please check Google Play services."
            )
        }
    }

    /**
     * Parses the result returned after the user interacts with Google's official OAuth consent screen.
     */
    fun handleConsentResult(
        service: GoogleWorkspaceService,
        data: Intent?
    ): ScopeAuthOutcome {
        if (data == null) {
            return ScopeAuthOutcome.Failed("Permission request was cancelled for ${service.title}.")
        }
        return try {
            val result = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(data)
            val token = result.accessToken
            if (!token.isNullOrBlank()) {
                cacheToken(service, token, result.grantedScopes.toSet())
                ScopeAuthOutcome.Authorized(token)
            } else {
                ScopeAuthOutcome.Failed("Permission was not granted for ${service.title}.")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Consent flow denied or failed for ${service.name}: ${e.message}")
            ScopeAuthOutcome.Failed("Access to ${service.title} was denied or cancelled.")
        }
    }

    /**
     * Revokes the OAuth 2.0 token with Google's revocation endpoint and clears local memory state.
     */
    suspend fun revokeServiceAccess(service: GoogleWorkspaceService): Result<Unit> =
        withContext(Dispatchers.IO) {
            val token = tokenCache.remove(service)?.accessToken
            if (token.isNullOrBlank()) {
                return@withContext Result.success(Unit)
            }
            try {
                val body = FormBody.Builder().add("token", token).build()
                val req = Request.Builder()
                    .url(REVOKE_ENDPOINT)
                    .post(body)
                    .build()
                httpClient.newCall(req).execute().use { response ->
                    // Google returns 200 on success (or 400 if token was already expired/revoked)
                    if (response.isSuccessful || response.code == 400) {
                        Result.success(Unit)
                    } else {
                        Result.failure(Exception("Revoke returned HTTP ${response.code}"))
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Token revoke network error for ${service.name}: ${e.message}")
                Result.failure(e)
            }
        }

    fun buildManageGooglePermissionsIntent(): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse(GOOGLE_PERMISSIONS_URL))

    private fun cacheToken(
        service: GoogleWorkspaceService,
        accessToken: String,
        grantedScopes: Set<String>
    ) {
        tokenCache[service] = CachedToken(
            accessToken = accessToken,
            grantedScopes = grantedScopes,
            acquiredAtMillis = System.currentTimeMillis()
        )
    }
}
