package com.ecosnap.app.ai

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LabelLoader @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        val DEFAULT_LABELS = listOf(
            "Plastic",
            "Paper",
            "Glass",
            "Metal",
            "Cardboard",
            "Organic",
            "Battery",
            "E-waste"
        )
    }

    @Volatile
    private var cachedLabels: List<String>? = null

    fun getLabels(): List<String> {
        cachedLabels?.let { return it }
        val loaded = runCatching {
            context.assets.open("models/labels.txt")
                .bufferedReader()
                .use { it.readText() }
                .removePrefix("\uFEFF")
                .lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        }.getOrNull()

        val finalLabels = if (!loaded.isNullOrEmpty() && loaded.size == 8) loaded else DEFAULT_LABELS
        cachedLabels = finalLabels
        return finalLabels
    }

    fun getLabel(index: Int): String = getLabels().getOrElse(index) { "Unknown" }
}
