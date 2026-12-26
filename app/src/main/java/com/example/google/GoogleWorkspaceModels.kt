package com.example.google

/**
 * Google Workspace services integrated via incremental Google OAuth 2.0 scopes.
 * Each service requests ONLY its own least-privilege scopes on demand — never all at login.
 */
enum class GoogleWorkspaceService(
    val title: String,
    val shortLabel: String,
    val description: String,
    val scopes: List<String>
) {
    CALENDAR_MEET(
        title = "Google Calendar & Meet",
        shortLabel = "Calendar",
        description = "View, create, and manage events with live Google Meet video links",
        scopes = listOf("https://www.googleapis.com/auth/calendar.events")
    ),
    GMAIL(
        title = "Gmail",
        shortLabel = "Gmail",
        description = "Read, search, compose, and send NGO receipts or emails with permission",
        scopes = listOf(
            "https://www.googleapis.com/auth/gmail.readonly",
            "https://www.googleapis.com/auth/gmail.send"
        )
    ),
    DRIVE(
        title = "Google Drive",
        shortLabel = "Drive",
        description = "Upload, download, view, and organize receipts, files, and selected photos",
        scopes = listOf("https://www.googleapis.com/auth/drive.file")
    ),
    CONTACTS(
        title = "Google Contacts",
        shortLabel = "Contacts",
        description = "View contacts and save verified NGO phone numbers directly to your account",
        scopes = listOf("https://www.googleapis.com/auth/contacts")
    ),
    TASKS(
        title = "Google Tasks",
        shortLabel = "Tasks",
        description = "Create and track volunteering checklists and 80G tax-filing reminders",
        scopes = listOf("https://www.googleapis.com/auth/tasks")
    ),
    SHEETS(
        title = "Google Sheets",
        shortLabel = "Sheets",
        description = "Read and export your NGO donation ledger directly in Google Sheets",
        scopes = listOf("https://www.googleapis.com/auth/spreadsheets")
    ),
    DOCS(
        title = "Google Docs",
        shortLabel = "Docs",
        description = "Create and view formatted 80G donation impact reports in Google Docs",
        scopes = listOf("https://www.googleapis.com/auth/documents")
    );
}

data class VerifiedIdentitySummary(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val emailVerified: Boolean = false,
    val providerId: String = "google.com",
    val sessionActive: Boolean = false
)

data class CalendarEventItem(
    val id: String,
    val summary: String,
    val startTime: String,
    val location: String = "",
    val meetLink: String = "",
    val htmlLink: String = ""
)

data class GmailMessageItem(
    val id: String,
    val subject: String,
    val from: String,
    val date: String,
    val snippet: String
)

data class DriveFileItem(
    val id: String,
    val name: String,
    val mimeType: String,
    val modifiedTime: String = "",
    val webViewLink: String = ""
)

data class GoogleContactItem(
    val resourceName: String,
    val displayName: String,
    val email: String = "",
    val phone: String = ""
)

data class GoogleTaskItem(
    val id: String,
    val title: String,
    val notes: String = "",
    val completed: Boolean = false,
    val due: String = ""
)

data class SheetSummaryItem(
    val spreadsheetId: String,
    val title: String,
    val spreadsheetUrl: String,
    val rows: List<List<String>> = emptyList()
)

data class DocSummaryItem(
    val documentId: String,
    val title: String,
    val documentUrl: String,
    val bodyPreview: String = ""
)

sealed class GoogleApiException(message: String) : Exception(message) {
    class TokenExpiredException(message: String = "Your Google session token expired. Refreshing authorization...") :
        GoogleApiException(message)

    class PermissionDeniedException(message: String = "Permission was denied or revoked for this Google service.") :
        GoogleApiException(message)

    class NetworkOrApiException(val code: Int, message: String) :
        GoogleApiException(message)
}
