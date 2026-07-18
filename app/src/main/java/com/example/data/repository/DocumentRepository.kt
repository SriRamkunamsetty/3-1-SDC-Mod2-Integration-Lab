package com.example.data.repository

import com.example.BuildConfig
import com.example.data.api.RetrofitClient
import com.example.data.database.DocumentDao
import com.example.data.model.DocumentEntity
import com.example.data.model.EmbedRequest
import com.example.data.model.GeminiContent
import com.example.data.model.GeminiPart
import com.example.data.model.GeminiRequest
import com.example.data.model.SearchResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlin.math.sqrt

class DocumentRepository(private val documentDao: DocumentDao) {

    val allDocuments: Flow<List<DocumentEntity>> = documentDao.getAllDocuments()

    /**
     * Call Gemini Text Embedding API to get a dense floating-point vector for any string text.
     */
    suspend fun generateEmbedding(text: String): List<Float> = withContext(Dispatchers.IO) {
        val request = EmbedRequest(
            model = "models/text-embedding-004",
            content = GeminiContent(
                parts = listOf(GeminiPart(text = text))
            )
        )
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            throw IllegalStateException("API key is not configured. Please add your key to the Secrets Panel or .env file.")
        }
        val response = RetrofitClient.service.embedContent(apiKey, request)
        response.embedding?.values ?: throw Exception("Failed to extract embedding from response.")
    }

    /**
     * Adds a new document by generating its embedding first and then saving it to Room.
     */
    suspend fun addDocument(title: String, content: String): DocumentEntity = withContext(Dispatchers.IO) {
        val embedding = generateEmbedding(content)
        val doc = DocumentEntity(
            title = title,
            content = content,
            embedding = embedding
        )
        documentDao.insertDocument(doc)
        doc
    }

    /**
     * Delete document by ID.
     */
    suspend fun deleteDocumentById(id: Int) = withContext(Dispatchers.IO) {
        documentDao.deleteDocumentById(id)
    }

    /**
     * Clears all documents.
     */
    suspend fun clearAll() = withContext(Dispatchers.IO) {
        documentDao.clearAll()
    }

    /**
     * Performs a local vector search against stored document embeddings.
     */
    suspend fun performVectorSearch(query: String, topK: Int = 3): List<SearchResult> = withContext(Dispatchers.IO) {
        val queryVector = generateEmbedding(query)
        val docs = documentDao.getDocumentsSync()
        
        docs.map { doc ->
            val score = cosineSimilarity(queryVector, doc.embedding)
            SearchResult(doc, score)
        }
        .sortedByDescending { it.similarityScore }
        .take(topK)
    }

    /**
     * RAG (Retrieval-Augmented Generation):
     * 1. Retrieves relevant document segments using local on-device vector search.
     * 2. Formulates a structured grounded prompt with these segments.
     * 3. Queries Gemini 3.5 Flash to synthesize a precise answer.
     */
    suspend fun queryRAGAssistant(question: String): Pair<String, List<SearchResult>> = withContext(Dispatchers.IO) {
        // Step 1: Retrieve context
        val retrievedSources = performVectorSearch(question, topK = 3)
        
        // Build the context string
        val contextBuilder = StringBuilder()
        retrievedSources.forEachIndexed { index, source ->
            contextBuilder.append("Source ${index + 1}: ${source.document.title}\n")
            contextBuilder.append("Content: ${source.document.content}\n\n")
        }

        // Step 2: Formulate prompt
        val prompt = """
            You are DocuAssist, an intelligent mobile document assistant.
            Use ONLY the following retrieved document context below to answer the User's Question.
            If the answer cannot be found or inferred from the provided context, politely inform the user that the knowledge is not in the library.
            Keep your answer professional, clear, and well-structured.
            
            Retrieved Context:
            ${if (contextBuilder.isEmpty()) "No matching documents found in the local vector database." else contextBuilder.toString()}
            
            User's Question:
            $question
            
            Synthesized Answer:
        """.trimIndent()

        // Step 3: Run Gemini model
        val request = GeminiRequest(
            contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt))))
        )
        val apiKey = BuildConfig.GEMINI_API_KEY
        val response = RetrofitClient.service.generateContent(apiKey, request)
        val answer = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text 
            ?: "I'm sorry, I was unable to generate an answer from the retrieved context."

        Pair(answer, retrievedSources)
    }

    /**
     * Compute cosine similarity between two float vectors.
     */
    private fun cosineSimilarity(vectorA: List<Float>, vectorB: List<Float>): Float {
        if (vectorA.isEmpty() || vectorB.isEmpty() || vectorA.size != vectorB.size) return 0f
        var dotProduct = 0.0
        var normA = 0.0
        var normB = 0.0
        for (i in vectorA.indices) {
            val a = vectorA[i].toDouble()
            val b = vectorB[i].toDouble()
            dotProduct += a * b
            normA += a * a
            normB += b * b
        }
        if (normA == 0.0 || normB == 0.0) return 0f
        return (dotProduct / (sqrt(normA) * sqrt(normB))).toFloat()
    }
}
