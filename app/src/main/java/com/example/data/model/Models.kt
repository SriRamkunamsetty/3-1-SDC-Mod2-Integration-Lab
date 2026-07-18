package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

// --- Room Entity ---
@Entity(tableName = "documents")
@JsonClass(generateAdapter = true)
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val content: String,
    val embedding: List<Float>,
    val timestamp: Long = System.currentTimeMillis()
)

// --- Gemini Content Generation Models ---
@JsonClass(generateAdapter = true)
data class GeminiRequest(
    val contents: List<GeminiContent>,
    val generationConfig: GeminiGenerationConfig? = null,
    val systemInstruction: GeminiContent? = null
)

@JsonClass(generateAdapter = true)
data class GeminiContent(
    val parts: List<GeminiPart>
)

@JsonClass(generateAdapter = true)
data class GeminiPart(
    val text: String
)

@JsonClass(generateAdapter = true)
data class GeminiGenerationConfig(
    val temperature: Float? = null,
    val maxOutputTokens: Int? = null
)

@JsonClass(generateAdapter = true)
data class GeminiResponse(
    val candidates: List<GeminiCandidate>?
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(
    val content: GeminiContent?
)

// --- Gemini Embedding Models ---
@JsonClass(generateAdapter = true)
data class EmbedRequest(
    val model: String = "models/text-embedding-004",
    val content: GeminiContent
)

@JsonClass(generateAdapter = true)
data class EmbedResponse(
    val embedding: EmbeddingValues?
)

@JsonClass(generateAdapter = true)
data class EmbeddingValues(
    val values: List<Float>
)

// --- Local UI Models ---
data class SearchResult(
    val document: DocumentEntity,
    val similarityScore: Float
)

data class ChatMessage(
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val retrievedSources: List<SearchResult> = emptyList()
)
