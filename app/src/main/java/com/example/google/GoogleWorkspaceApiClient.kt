package com.example.google

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Real Google Workspace REST API client using OkHttp and OAuth 2.0 Bearer access tokens.
 * No fake responses or mock fallbacks — every call executes against the official Google API endpoint.
 */
class GoogleWorkspaceApiClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private suspend fun executeJsonRequest(request: Request): JSONObject =
        withContext(Dispatchers.IO) {
            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                when (response.code) {
                    in 200..299 -> {
                        if (rawBody.isBlank()) JSONObject() else JSONObject(rawBody)
                    }
                    401 -> throw GoogleApiException.TokenExpiredException()
                    403 -> {
                        val apiMsg = parseGoogleErrorMessage(rawBody)
                        throw GoogleApiException.PermissionDeniedException(
                            apiMsg.ifBlank { "Google API permission denied (HTTP 403). Please enable the API or grant permission." }
                        )
                    }
                    else -> {
                        val apiMsg = parseGoogleErrorMessage(rawBody)
                        throw GoogleApiException.NetworkOrApiException(
                            code = response.code,
                            message = apiMsg.ifBlank { "Google API error (HTTP ${response.code})." }
                        )
                    }
                }
            }
        }

    private suspend fun executeRawTextRequest(request: Request): String =
        withContext(Dispatchers.IO) {
            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                when (response.code) {
                    in 200..299 -> rawBody
                    401 -> throw GoogleApiException.TokenExpiredException()
                    403 -> throw GoogleApiException.PermissionDeniedException(
                        parseGoogleErrorMessage(rawBody).ifBlank { "Permission denied (HTTP 403)." }
                    )
                    else -> throw GoogleApiException.NetworkOrApiException(
                        code = response.code,
                        message = parseGoogleErrorMessage(rawBody).ifBlank { "Google API error (HTTP ${response.code})." }
                    )
                }
            }
        }

    private fun parseGoogleErrorMessage(rawBody: String): String {
        return try {
            val root = JSONObject(rawBody)
            root.optJSONObject("error")?.optString("message").orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    private fun authBuilder(url: String, accessToken: String): Request.Builder =
        Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .header("Accept", "application/json")

    // =========================================================================
    // 1. GOOGLE CALENDAR & GOOGLE MEET (Calendar API v3)
    // =========================================================================

    suspend fun listUpcomingCalendarEvents(accessToken: String): List<CalendarEventItem> {
        val nowIso = formatIsoUtc(Date())
        val encodedNow = URLEncoder.encode(nowIso, "UTF-8")
        val url = "https://www.googleapis.com/calendar/v3/calendars/primary/events" +
            "?timeMin=$encodedNow&singleEvents=true&orderBy=startTime&maxResults=15"
        val json = executeJsonRequest(authBuilder(url, accessToken).get().build())
        val items = json.optJSONArray("items") ?: return emptyList()
        return buildList {
            for (i in 0 until items.length()) {
                val obj = items.optJSONObject(i) ?: continue
                val startObj = obj.optJSONObject("start")
                val startTime = startObj?.optString("dateTime").orEmpty()
                    .ifBlank { startObj?.optString("date").orEmpty() }
                val meetLink = obj.optString("hangoutLink").ifBlank {
                    extractMeetEntryPoint(obj.optJSONObject("conferenceData"))
                }
                add(
                    CalendarEventItem(
                        id = obj.optString("id"),
                        summary = obj.optString("summary", "(Untitled event)"),
                        startTime = startTime,
                        location = obj.optString("location"),
                        meetLink = meetLink,
                        htmlLink = obj.optString("htmlLink")
                    )
                )
            }
        }
    }

    suspend fun createCalendarEvent(
        accessToken: String,
        summary: String,
        description: String,
        location: String,
        startMillis: Long,
        durationMinutes: Long = 60L,
        includeGoogleMeet: Boolean = true
    ): CalendarEventItem {
        val startIso = formatIsoUtc(Date(startMillis))
        val endIso = formatIsoUtc(Date(startMillis + durationMinutes * 60_000L))
        val bodyJson = JSONObject().apply {
            put("summary", summary.trim().ifBlank { "NGO Connect Event" })
            put("description", description.trim())
            if (location.isNotBlank()) put("location", location.trim())
            put("start", JSONObject().put("dateTime", startIso))
            put("end", JSONObject().put("dateTime", endIso))
            if (includeGoogleMeet) {
                put(
                    "conferenceData",
                    JSONObject().put(
                        "createRequest",
                        JSONObject()
                            .put("requestId", UUID.randomUUID().toString())
                            .put(
                                "conferenceSolutionKey",
                                JSONObject().put("type", "hangoutsMeet")
                            )
                    )
                )
            }
        }
        val url = "https://www.googleapis.com/calendar/v3/calendars/primary/events?conferenceDataVersion=1"
        val req = authBuilder(url, accessToken)
            .post(bodyJson.toString().toRequestBody(jsonMediaType))
            .build()
        val obj = executeJsonRequest(req)
        val meetLink = obj.optString("hangoutLink").ifBlank {
            extractMeetEntryPoint(obj.optJSONObject("conferenceData"))
        }
        return CalendarEventItem(
            id = obj.optString("id"),
            summary = obj.optString("summary", summary),
            startTime = startIso,
            location = obj.optString("location", location),
            meetLink = meetLink,
            htmlLink = obj.optString("htmlLink")
        )
    }

    suspend fun deleteCalendarEvent(accessToken: String, eventId: String) {
        val url = "https://www.googleapis.com/calendar/v3/calendars/primary/events/${URLEncoder.encode(eventId, "UTF-8")}"
        executeJsonRequest(authBuilder(url, accessToken).delete().build())
    }

    private fun extractMeetEntryPoint(conferenceData: JSONObject?): String {
        val entryPoints = conferenceData?.optJSONArray("entryPoints") ?: return ""
        for (i in 0 until entryPoints.length()) {
            val ep = entryPoints.optJSONObject(i) ?: continue
            if (ep.optString("entryPointType") == "video") {
                return ep.optString("uri")
            }
        }
        return ""
    }

    // =========================================================================
    // 2. GMAIL (Gmail API v1)
    // =========================================================================

    suspend fun searchGmailMessages(
        accessToken: String,
        query: String = "",
        maxResults: Int = 8
    ): List<GmailMessageItem> {
        val qParam = if (query.isNotBlank()) "&q=${URLEncoder.encode(query.trim(), "UTF-8")}" else ""
        val listUrl = "https://gmail.googleapis.com/gmail/v1/users/me/messages?maxResults=$maxResults$qParam"
        val listJson = executeJsonRequest(authBuilder(listUrl, accessToken).get().build())
        val messages = listJson.optJSONArray("messages") ?: return emptyList()

        return buildList {
            for (i in 0 until messages.length().coerceAtMost(maxResults)) {
                val id = messages.optJSONObject(i)?.optString("id").orEmpty()
                if (id.isBlank()) continue
                val detailUrl = "https://gmail.googleapis.com/gmail/v1/users/me/messages/$id" +
                    "?format=metadata&metadataHeaders=Subject&metadataHeaders=From&metadataHeaders=Date"
                val detail = executeJsonRequest(authBuilder(detailUrl, accessToken).get().build())
                val headers = detail.optJSONObject("payload")?.optJSONArray("headers")
                var subject = "(No subject)"
                var from = ""
                var date = ""
                if (headers != null) {
                    for (h in 0 until headers.length()) {
                        val headerObj = headers.optJSONObject(h) ?: continue
                        when (headerObj.optString("name").lowercase()) {
                            "subject" -> subject = headerObj.optString("value", subject)
                            "from" -> from = headerObj.optString("value", "")
                            "date" -> date = headerObj.optString("value", "")
                        }
                    }
                }
                add(
                    GmailMessageItem(
                        id = id,
                        subject = subject,
                        from = from,
                        date = date,
                        snippet = detail.optString("snippet")
                    )
                )
            }
        }
    }

    suspend fun sendGmailMessage(
        accessToken: String,
        toEmail: String,
        subject: String,
        bodyText: String
    ): String {
        val rawMime = buildString {
            append("To: ${toEmail.trim()}\r\n")
            append("Subject: ${subject.trim()}\r\n")
            append("Content-Type: text/plain; charset=utf-8\r\n")
            append("\r\n")
            append(bodyText)
        }
        val encoded = Base64.encodeToString(
            rawMime.toByteArray(Charsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
        val payload = JSONObject().put("raw", encoded)
        val url = "https://gmail.googleapis.com/gmail/v1/users/me/messages/send"
        val res = executeJsonRequest(
            authBuilder(url, accessToken)
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
        )
        return res.optString("id")
    }

    // =========================================================================
    // 3. GOOGLE DRIVE (Drive API v3) + PHOTO UPLOAD
    // =========================================================================

    suspend fun listDriveFiles(
        accessToken: String,
        nameQuery: String = ""
    ): List<DriveFileItem> {
        val queryParts = mutableListOf("trashed = false")
        if (nameQuery.isNotBlank()) {
            val escaped = nameQuery.trim().replace("'", "\\'")
            queryParts.add("name contains '$escaped'")
        }
        val qEncoded = URLEncoder.encode(queryParts.joinToString(" and "), "UTF-8")
        val fieldsEncoded = URLEncoder.encode("files(id,name,mimeType,modifiedTime,webViewLink)", "UTF-8")
        val url = "https://www.googleapis.com/drive/v3/files?q=$qEncoded&fields=$fieldsEncoded&orderBy=modifiedTime%20desc&pageSize=20"
        val json = executeJsonRequest(authBuilder(url, accessToken).get().build())
        val files = json.optJSONArray("files") ?: return emptyList()
        return buildList {
            for (i in 0 until files.length()) {
                val obj = files.optJSONObject(i) ?: continue
                add(
                    DriveFileItem(
                        id = obj.optString("id"),
                        name = obj.optString("name"),
                        mimeType = obj.optString("mimeType"),
                        modifiedTime = obj.optString("modifiedTime"),
                        webViewLink = obj.optString("webViewLink")
                    )
                )
            }
        }
    }

    suspend fun uploadBinaryToDrive(
        accessToken: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): DriveFileItem = withContext(Dispatchers.IO) {
        val boundary = "ngo_connect_boundary_${UUID.randomUUID()}"
        val metadataJson = JSONObject()
            .put("name", fileName.trim().ifBlank { "NGO_Connect_File.txt" })
            .put("mimeType", mimeType)
            .toString()

        val prefix = "--$boundary\r\n" +
            "Content-Type: application/json; charset=UTF-8\r\n\r\n" +
            "$metadataJson\r\n" +
            "--$boundary\r\n" +
            "Content-Type: $mimeType\r\n\r\n"
        val suffix = "\r\n--$boundary--"

        val combined = ByteArray(prefix.toByteArray().size + bytes.size + suffix.toByteArray().size)
        var offset = 0
        val pBytes = prefix.toByteArray(Charsets.UTF_8)
        System.arraycopy(pBytes, 0, combined, offset, pBytes.size)
        offset += pBytes.size
        System.arraycopy(bytes, 0, combined, offset, bytes.size)
        offset += bytes.size
        val sBytes = suffix.toByteArray(Charsets.UTF_8)
        System.arraycopy(sBytes, 0, combined, offset, sBytes.size)

        val url = "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name,mimeType,modifiedTime,webViewLink"
        val req = authBuilder(url, accessToken)
            .post(combined.toRequestBody("multipart/related; boundary=$boundary".toMediaType()))
            .build()
        val obj = executeJsonRequest(req)
        DriveFileItem(
            id = obj.optString("id"),
            name = obj.optString("name", fileName),
            mimeType = obj.optString("mimeType", mimeType),
            modifiedTime = obj.optString("modifiedTime"),
            webViewLink = obj.optString("webViewLink")
        )
    }

    suspend fun downloadDriveTextFile(accessToken: String, fileId: String): String {
        val url = "https://www.googleapis.com/drive/v3/files/${URLEncoder.encode(fileId, "UTF-8")}?alt=media"
        return executeRawTextRequest(authBuilder(url, accessToken).get().build())
    }

    suspend fun deleteDriveFile(accessToken: String, fileId: String) {
        val url = "https://www.googleapis.com/drive/v3/files/${URLEncoder.encode(fileId, "UTF-8")}"
        executeJsonRequest(authBuilder(url, accessToken).delete().build())
    }

    // =========================================================================
    // 4. GOOGLE CONTACTS (People API v1)
    // =========================================================================

    suspend fun listContacts(accessToken: String): List<GoogleContactItem> {
        val url = "https://people.googleapis.com/v1/people/me/connections" +
            "?personFields=names,emailAddresses,phoneNumbers&pageSize=25"
        val json = executeJsonRequest(authBuilder(url, accessToken).get().build())
        val connections = json.optJSONArray("connections") ?: return emptyList()
        return buildList {
            for (i in 0 until connections.length()) {
                val person = connections.optJSONObject(i) ?: continue
                val name = person.optJSONArray("names")?.optJSONObject(0)?.optString("displayName").orEmpty()
                val email = person.optJSONArray("emailAddresses")?.optJSONObject(0)?.optString("value").orEmpty()
                val phone = person.optJSONArray("phoneNumbers")?.optJSONObject(0)?.optString("value").orEmpty()
                if (name.isBlank() && email.isBlank() && phone.isBlank()) continue
                add(
                    GoogleContactItem(
                        resourceName = person.optString("resourceName"),
                        displayName = name.ifBlank { email.ifBlank { phone } },
                        email = email,
                        phone = phone
                    )
                )
            }
        }
    }

    suspend fun createContact(
        accessToken: String,
        displayName: String,
        phone: String,
        email: String = "",
        organization: String = "NGO Connect India"
    ): GoogleContactItem {
        val payload = JSONObject().apply {
            put("names", JSONArray().put(JSONObject().put("givenName", displayName.trim())))
            if (phone.isNotBlank()) {
                put("phoneNumbers", JSONArray().put(JSONObject().put("value", phone.trim())))
            }
            if (email.isNotBlank()) {
                put("emailAddresses", JSONArray().put(JSONObject().put("value", email.trim())))
            }
            if (organization.isNotBlank()) {
                put("organizations", JSONArray().put(JSONObject().put("name", organization.trim())))
            }
        }
        val url = "https://people.googleapis.com/v1/people:createContact"
        val res = executeJsonRequest(
            authBuilder(url, accessToken)
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
        )
        return GoogleContactItem(
            resourceName = res.optString("resourceName"),
            displayName = displayName,
            email = email,
            phone = phone
        )
    }

    // =========================================================================
    // 5. GOOGLE TASKS (Tasks API v1)
    // =========================================================================

    suspend fun listTasks(accessToken: String): List<GoogleTaskItem> {
        val url = "https://tasks.googleapis.com/tasks/v1/lists/@default/tasks?showCompleted=true&maxResults=25"
        val json = executeJsonRequest(authBuilder(url, accessToken).get().build())
        val items = json.optJSONArray("items") ?: return emptyList()
        return buildList {
            for (i in 0 until items.length()) {
                val obj = items.optJSONObject(i) ?: continue
                add(
                    GoogleTaskItem(
                        id = obj.optString("id"),
                        title = obj.optString("title"),
                        notes = obj.optString("notes"),
                        completed = obj.optString("status") == "completed",
                        due = obj.optString("due")
                    )
                )
            }
        }
    }

    suspend fun createTask(
        accessToken: String,
        title: String,
        notes: String = ""
    ): GoogleTaskItem {
        val payload = JSONObject().apply {
            put("title", title.trim())
            if (notes.isNotBlank()) put("notes", notes.trim())
        }
        val url = "https://tasks.googleapis.com/tasks/v1/lists/@default/tasks"
        val res = executeJsonRequest(
            authBuilder(url, accessToken)
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
        )
        return GoogleTaskItem(
            id = res.optString("id"),
            title = res.optString("title", title),
            notes = res.optString("notes", notes),
            completed = res.optString("status") == "completed",
            due = res.optString("due")
        )
    }

    suspend fun setTaskCompleted(
        accessToken: String,
        taskId: String,
        completed: Boolean
    ): GoogleTaskItem {
        val payload = JSONObject().put("status", if (completed) "completed" else "needsAction")
        val url = "https://tasks.googleapis.com/tasks/v1/lists/@default/tasks/${URLEncoder.encode(taskId, "UTF-8")}"
        val res = executeJsonRequest(
            authBuilder(url, accessToken)
                .patch(payload.toString().toRequestBody(jsonMediaType))
                .build()
        )
        return GoogleTaskItem(
            id = res.optString("id", taskId),
            title = res.optString("title"),
            notes = res.optString("notes"),
            completed = res.optString("status") == "completed",
            due = res.optString("due")
        )
    }

    // =========================================================================
    // 6. GOOGLE SHEETS (Sheets API v4)
    // =========================================================================

    suspend fun createDonationLedgerSheet(
        accessToken: String,
        title: String,
        rows: List<List<String>>
    ): SheetSummaryItem {
        val createBody = JSONObject().put(
            "properties",
            JSONObject().put("title", title.trim().ifBlank { "NGO Connect India - Donations" })
        )
        val created = executeJsonRequest(
            authBuilder("https://sheets.googleapis.com/v4/spreadsheets", accessToken)
                .post(createBody.toString().toRequestBody(jsonMediaType))
                .build()
        )
        val sheetId = created.optString("spreadsheetId")
        val sheetUrl = created.optString("spreadsheetUrl")
        val sheetTitle = created.optJSONObject("properties")?.optString("title", title) ?: title

        if (sheetId.isNotBlank() && rows.isNotEmpty()) {
            appendRowsToSheet(accessToken, sheetId, rows)
        }
        return SheetSummaryItem(
            spreadsheetId = sheetId,
            title = sheetTitle,
            spreadsheetUrl = sheetUrl,
            rows = rows
        )
    }

    suspend fun appendRowsToSheet(
        accessToken: String,
        spreadsheetId: String,
        rows: List<List<String>>
    ) {
        val valuesArray = JSONArray()
        rows.forEach { row ->
            val r = JSONArray()
            row.forEach { cell -> r.put(cell) }
            valuesArray.put(r)
        }
        val body = JSONObject().put("values", valuesArray)
        val url = "https://sheets.googleapis.com/v4/spreadsheets/${URLEncoder.encode(spreadsheetId, "UTF-8")}" +
            "/values/Sheet1!A1:append?valueInputOption=USER_ENTERED"
        executeJsonRequest(
            authBuilder(url, accessToken)
                .post(body.toString().toRequestBody(jsonMediaType))
                .build()
        )
    }

    suspend fun readSheetValues(
        accessToken: String,
        spreadsheetId: String,
        range: String = "Sheet1!A1:F30"
    ): List<List<String>> {
        val encodedRange = URLEncoder.encode(range, "UTF-8")
        val url = "https://sheets.googleapis.com/v4/spreadsheets/${URLEncoder.encode(spreadsheetId, "UTF-8")}/values/$encodedRange"
        val json = executeJsonRequest(authBuilder(url, accessToken).get().build())
        val values = json.optJSONArray("values") ?: return emptyList()
        return buildList {
            for (i in 0 until values.length()) {
                val row = values.optJSONArray(i) ?: continue
                add(buildList {
                    for (c in 0 until row.length()) {
                        add(row.optString(c))
                    }
                })
            }
        }
    }

    // =========================================================================
    // 7. GOOGLE DOCS (Docs API v1)
    // =========================================================================

    suspend fun createImpactDocument(
        accessToken: String,
        title: String,
        bodyText: String
    ): DocSummaryItem {
        val createBody = JSONObject().put("title", title.trim().ifBlank { "NGO Connect Impact Report" })
        val created = executeJsonRequest(
            authBuilder("https://docs.googleapis.com/v1/documents", accessToken)
                .post(createBody.toString().toRequestBody(jsonMediaType))
                .build()
        )
        val docId = created.optString("documentId")
        val docTitle = created.optString("title", title)
        if (docId.isNotBlank() && bodyText.isNotBlank()) {
            val batchPayload = JSONObject().put(
                "requests",
                JSONArray().put(
                    JSONObject().put(
                        "insertText",
                        JSONObject()
                            .put("location", JSONObject().put("index", 1))
                            .put("text", bodyText)
                    )
                )
            )
            val updateUrl = "https://docs.googleapis.com/v1/documents/${URLEncoder.encode(docId, "UTF-8")}:batchUpdate"
            executeJsonRequest(
                authBuilder(updateUrl, accessToken)
                    .post(batchPayload.toString().toRequestBody(jsonMediaType))
                    .build()
            )
        }
        return DocSummaryItem(
            documentId = docId,
            title = docTitle,
            documentUrl = "https://docs.google.com/document/d/$docId/edit",
            bodyPreview = bodyText.take(300)
        )
    }

    private fun formatIsoUtc(date: Date): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(date)
    }
}

/**
 * Official Google Maps (navigation, routes, nearby places) & Google Search launchers.
 */
object GoogleEcosystemIntents {
    fun openMapsNavigation(context: Context, latitude: Double, longitude: Double, label: String) {
        val navUri = Uri.parse("google.navigation:q=$latitude,$longitude")
        val mapsIntent = Intent(Intent.ACTION_VIEW, navUri).apply {
            setPackage("com.google.android.apps.maps")
        }
        if (mapsIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(mapsIntent)
        } else {
            val fallbackUrl = "https://www.google.com/maps/dir/?api=1&destination=$latitude,$longitude&destination_place_id=${URLEncoder.encode(label, "UTF-8")}"
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)))
        }
    }

    fun openMapsNearbySearch(context: Context, query: String, latitude: Double? = null, longitude: Double? = null) {
        val encodedQuery = URLEncoder.encode(query.trim(), "UTF-8")
        val uri = if (latitude != null && longitude != null) {
            Uri.parse("geo:$latitude,$longitude?q=$encodedQuery")
        } else {
            Uri.parse("https://www.google.com/maps/search/?api=1&query=$encodedQuery")
        }
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    }

    fun openGoogleSearch(context: Context, query: String) {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val uri = Uri.parse("https://www.google.com/search?q=$encoded")
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    }

    fun openWebUrl(context: Context, url: String) {
        if (url.isBlank()) return
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}
