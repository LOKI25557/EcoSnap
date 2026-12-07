package com.ecosnap.app.core.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.ecosnap.app.domain.model.EcoPointsSummary
import com.ecosnap.app.domain.model.UserProfile
import com.ecosnap.app.domain.model.WasteCategory
import com.ecosnap.app.domain.model.WasteItem
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExportBackupHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun buildJsonExport(
        profile: UserProfile,
        scans: List<WasteItem>,
        points: EcoPointsSummary
    ): String {
        val root = JSONObject()
        root.put("exportDate", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date()))
        root.put("version", "2.0-native")

        val profileJson = JSONObject().apply {
            put("id", profile.id)
            put("displayName", profile.displayName)
            put("email", profile.email)
            put("totalPoints", points.totalPoints)
            put("currentStreak", points.currentStreak)
        }
        root.put("profile", profileJson)

        val scansArray = JSONArray()
        scans.forEach { scan ->
            scansArray.put(
                JSONObject().apply {
                    put("id", scan.id)
                    put("category", scan.category.displayName)
                    put("confidence", scan.confidenceScore)
                    put("pointsAwarded", scan.pointsAwarded)
                    put("detectedAtMillis", scan.detectedAtMillis)
                }
            )
        }
        root.put("scans", scansArray)
        return root.toString(2)
    }

    fun buildCsvExport(scans: List<WasteItem>): String {
        val sb = StringBuilder("ID,Date,Category,Confidence,Points\n")
        val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        scans.forEach { scan ->
            val date = isoFormat.format(Date(scan.detectedAtMillis))
            sb.append("${scan.id},$date,${scan.category.displayName},${scan.confidenceScore},${scan.pointsAwarded}\n")
        }
        return sb.toString()
    }

    fun shareTextAsFile(fileName: String, mimeType: String, content: String, chooserTitle: String) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        file.writeText(content)
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun readBackupJsonFromUri(uri: Uri): List<WasteItem> {
        val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?: error("Unable to open backup file")
        return parseBackupJson(text)
    }

    fun parseBackupJson(jsonString: String): List<WasteItem> {
        val root = JSONObject(jsonString)
        val scansArr = root.optJSONArray("scans") ?: error("Invalid EcoSnap backup format: missing scans")
        val profileObj = root.optJSONObject("profile")
        val uid = profileObj?.optString("id")?.takeIf { it.isNotBlank() } ?: "guest-offline-user"

        return buildList {
            for (i in 0 until scansArr.length()) {
                val obj = scansArr.getJSONObject(i)
                val cat = WasteCategory.fromPersistedString(obj.optString("category"))
                add(
                    WasteItem(
                        id = obj.getString("id"),
                        userId = uid,
                        category = cat,
                        confidenceScore = obj.optDouble("confidence", 0.9).toFloat(),
                        imageUri = null,
                        detectedAtMillis = obj.optLong("detectedAtMillis", System.currentTimeMillis()),
                        pointsAwarded = obj.optInt(
                            "pointsAwarded",
                            EcoScoreAndAnalyticsCalculator.calculatePoints(cat)
                        ),
                        isSynced = true
                    )
                )
            }
        }
    }
}
