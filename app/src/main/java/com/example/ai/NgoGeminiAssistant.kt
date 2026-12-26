package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "NgoGeminiAssistant"
private const val MODEL_NAME = "gemini-3.8-flash"
private const val TIMEOUT_MS = 60_000L

enum class AiToolMode(
    val title: String,
    val subtitle: String,
    val placeholder: String
) {
    NGO_ASSISTANT(
        "NGO & Donor Assistant",
        "Ask about NGOs, 80G tax receipts, volunteering, or social schemes",
        "e.g., How can I organize a weekend food & book drive in Bengaluru?"
    ),
    VOLUNTEER_MATCHER(
        "Volunteer Skill Matcher",
        "Match volunteer skills to safe NGO tasks (human approval required)",
        "e.g., Skills: First aid, Teaching, Kannada, Weekend mornings, City: Mysuru"
    ),
    TRANSLATOR(
        "Kannada / English / Hindi",
        "Translate NGO notices, beneficiary forms, or event updates clearly",
        "e.g., Translate to Kannada & Hindi: Free eye check-up camp this Sunday 9 AM."
    ),
    EVENT_WRITER(
        "Event & Campaign Writer",
        "Generate clear public descriptions for NGO drives and camps",
        "e.g., Lake cleaning drive at Hebbal Lake on Saturday 7 AM, bring gloves."
    ),
    EMERGENCY_SUMMARY(
        "Emergency Report Summary",
        "Summarize disaster reports for coordinator triage (escalate 112/108)",
        "e.g., Heavy rain in Kodagu, 40 families stranded near school, need dry rations and blankets."
    ),
    FOOD_INVENTORY_FORECAST(
        "Kitchen & Stock Forecast",
        "Estimate meal servings, rice/dal quantities, and grocery replenishment",
        "e.g., 350 lunch servings daily for 7 days, current stock: 80kg rice, 20kg dal."
    ),
    DUPLICATE_CHECK(
        "Duplicate Help Check",
        "Check if a beneficiary help request looks like a duplicate for human review",
        "e.g., New request: Ramesh, Food & Shelter, Mysuru vs existing open requests..."
    ),
    MONTHLY_REPORT(
        "Monthly Impact Report",
        "Draft transparent NGO monthly activity & utilization summaries",
        "e.g., 1,200 meals served, 45 volunteers, ₹1,45,000 received, 2 medical camps."
    )
}

data class StructuredTriageResult(
    val summary: String,
    val recommendedActions: List<String>,
    val safetyWarning: String,
    val requiresHumanApproval: Boolean
)

/**
 * Gemini AI service powered by Firebase AI Logic (`Firebase.ai`) and App Check.
 * Uses `gemini-3.8-flash` lazily with realistic 60-second timeouts and strict safety boundaries:
 * AI NEVER autonomously approves sensitive requests or deploys untrained volunteers to hazardous rescue.
 */
class NgoGeminiAssistant {

    private val safetySystemInstruction = content {
        text(
            "You are the official NGO Connect India AI Operations Assistant. " +
                "Write in clear, simple, compassionate language suitable for everyday Indian citizens, NGO staff, and volunteers. " +
                "CRITICAL SAFETY RULES:\n" +
                "1. NEVER autonomously approve financial donations, beneficiary payouts, medical records, or sensitive requests — always state that a human coordinator or admin must review and approve.\n" +
                "2. NEVER assign untrained volunteers to hazardous rescue operations (floods, fire, landslides, structural collapse, medical trauma). Always instruct calling official Indian emergency services (112, 108 Ambulance, 101 Fire, 1078 NDRF) first.\n" +
                "3. Protect beneficiary privacy and child safety (require guardian consent for minors).\n" +
                "4. Support English, Kannada (ಕನ್ನಡ), and Hindi (हिन्दी) accurately when asked."
        )
    }

    private val streamingModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            systemInstruction = safetySystemInstruction
        )
    }

    private val structuredTriageSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Concise plain-language summary of the analysis"),
            "recommendedActions" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 safe, actionable next steps for a human coordinator"
            ),
            "safetyWarning" to Schema.string(description = "Important safety, privacy, or emergency escalation reminder"),
            "requiresHumanApproval" to Schema.boolean(description = "Always true for sensitive approvals or deployments")
        )
    )

    private val structuredModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            systemInstruction = safetySystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = structuredTriageSchema
            }
        )
    }

    fun streamAssistantResponse(mode: AiToolMode, userInput: String, contextSummary: String = ""): Flow<String> = flow {
        val fullPrompt = buildString {
            appendLine("Tool Mode: ${mode.title}")
            if (contextSummary.isNotBlank()) {
                appendLine("Live App Context:\n$contextSummary")
            }
            appendLine("User Input:\n$userInput")
            appendLine("\nRemember: Keep advice practical, plain, and clearly note where human coordinator approval is mandatory.")
        }

        val accumulated = StringBuilder()
        try {
            withTimeout(TIMEOUT_MS) {
                streamingModel.generateContentStream(fullPrompt).collect { chunk ->
                    val piece = chunk.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        accumulated.append(piece)
                        emit(accumulated.toString())
                    }
                }
            }
            if (accumulated.isBlank()) {
                throw IllegalStateException("Gemini returned an empty response. Please try again.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Streaming timed out for ${mode.name}", e)
            throw IllegalStateException("AI request timed out after 60 seconds. Please retry.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI streaming failed for ${mode.name}", e)
            throw e
        }
    }

    suspend fun runStructuredAnalysis(
        mode: AiToolMode,
        userInput: String,
        contextSummary: String = ""
    ): Result<StructuredTriageResult> {
        val fullPrompt = buildString {
            appendLine("Perform structured analysis for: ${mode.title}")
            if (contextSummary.isNotBlank()) {
                appendLine("Live App Context:\n$contextSummary")
            }
            appendLine("Input:\n$userInput")
            appendLine("Return strict JSON matching the schema. Set requiresHumanApproval to true whenever human verification or safety review is needed.")
        }

        return try {
            val response = withTimeout(TIMEOUT_MS) {
                structuredModel.generateContent(fullPrompt)
            }
            val rawJson = response.text ?: throw IllegalStateException("Empty structured response from Gemini.")
            val obj = JSONObject(rawJson)
            val actionsArr = obj.optJSONArray("recommendedActions")
            val actions = buildList {
                if (actionsArr != null) {
                    for (i in 0 until actionsArr.length()) {
                        add(actionsArr.optString(i))
                    }
                }
            }.filter { it.isNotBlank() }

            Result.success(
                StructuredTriageResult(
                    summary = obj.optString("summary", "Analysis complete."),
                    recommendedActions = actions,
                    safetyWarning = obj.optString(
                        "safetyWarning",
                        "Human coordinator review is required before approving requests or deploying rescue teams."
                    ),
                    requiresHumanApproval = true // Enforced invariant regardless of model output
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Structured analysis timed out", e)
            Result.failure(IllegalStateException("AI analysis timed out after 60 seconds. Please retry.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Structured analysis failed", e)
            Result.failure(e)
        }
    }
}
