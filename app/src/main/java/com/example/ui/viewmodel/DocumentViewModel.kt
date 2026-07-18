package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.model.ChatMessage
import com.example.data.model.DocumentEntity
import com.example.data.model.SearchResult
import com.example.data.repository.DocumentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DocumentViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val repository = DocumentRepository(database.documentDao())

    val allDocuments: StateFlow<List<DocumentEntity>> = repository.allDocuments
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _searchResults = MutableStateFlow<List<SearchResult>>(emptyList())
    val searchResults: StateFlow<List<SearchResult>> = _searchResults.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(listOf(
        ChatMessage(
            text = "Welcome to DocuAssist! I am your AI document assistant. Ask me anything, and I'll find the answers grounded in your Document Library.",
            isUser = false
        )
    ))
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _isAddingDoc = MutableStateFlow(false)
    val isAddingDoc: StateFlow<Boolean> = _isAddingDoc.asStateFlow()

    private val _isInitializing = MutableStateFlow(false)
    val isInitializing: StateFlow<Boolean> = _isInitializing.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    /**
     * Seed initial professional documents if the database is currently empty.
     */
    fun seedIfEmpty() {
        viewModelScope.launch {
            // Give database a tiny moment to load
            val docs = allDocuments.value
            if (docs.isEmpty()) {
                _isInitializing.value = true
                _errorMessage.value = null
                try {
                    val seeds = listOf(
                        Pair(
                            "Jetpack Compose State & Layouts",
                            "In Jetpack Compose, UI is declarative and defined using Composable functions. State is managed using MutableState and StateFlow. To ensure proper layout flow, always use modern Material 3 containers like Scaffold, Box, Column, and Row. Edge-to-edge support is enabled using enableEdgeToEdge(), and you must apply proper safeDrawing and navigationBars padding to avoid notches and system navigation bars overlaying your views."
                        ),
                        Pair(
                            "Understanding On-Device Vector Search",
                            "On-device vector search allows applications to perform intelligent semantic searches offline. Text snippets are passed to an embedding model like text-embedding-004, which transforms the semantic meaning of the words into a dense vector of floating-point numbers. To find relevant content, we calculate the Cosine Similarity between the search query's vector and the document vectors. Similarity scores represent how closely aligned two segments are, ranging from -1.0 to 1.0 (with 1.0 being identical)."
                        ),
                        Pair(
                            "Gemini 3.5 Flash Model Overview",
                            "Gemini 3.5 Flash is Google's highly efficient, fast, and intelligent model optimized for lightweight, high-volume tasks. It supports large context windows and is perfect for RAG (Retrieval-Augmented Generation) setups. In DocuAssist, we use Gemini 3.5 Flash to synthesize clear, grounded answers to user questions, drawing direct context from retrieved documents inside our local vector database."
                        )
                    )

                    for (seed in seeds) {
                        repository.addDocument(seed.first, seed.second)
                    }
                } catch (e: Exception) {
                    _errorMessage.value = "Failed to auto-seed library: ${e.localizedMessage ?: "Unknown error"}. Please check your API key and Internet connection."
                } finally {
                    _isInitializing.value = false
                }
            }
        }
    }

    /**
     * Performs a direct vector similarity search in the Document Library.
     */
    fun searchVectors(query: String) {
        if (query.trim().isEmpty()) {
            _searchResults.value = emptyList()
            return
        }
        viewModelScope.launch {
            _isSearching.value = true
            _errorMessage.value = null
            try {
                val results = repository.performVectorSearch(query)
                _searchResults.value = results
                if (results.isEmpty()) {
                    _errorMessage.value = "No relevant matches found."
                }
            } catch (e: Exception) {
                _errorMessage.value = "Vector search failed: ${e.localizedMessage ?: "Unknown error"}"
            } finally {
                _isSearching.value = false
            }
        }
    }

    /**
     * Sends a question to the RAG AI Assistant.
     */
    fun askAssistant(question: String) {
        if (question.trim().isEmpty()) return
        
        // Add user message to log
        val userMsg = ChatMessage(text = question, isUser = true)
        _chatMessages.value = _chatMessages.value + userMsg

        viewModelScope.launch {
            _isSearching.value = true
            _errorMessage.value = null
            try {
                val (answer, sources) = repository.queryRAGAssistant(question)
                val aiMsg = ChatMessage(
                    text = answer,
                    isUser = false,
                    retrievedSources = sources
                )
                _chatMessages.value = _chatMessages.value + aiMsg
            } catch (e: Exception) {
                val errorMsg = ChatMessage(
                    text = "I ran into an error trying to search the library or generate a response: ${e.localizedMessage ?: "Unknown error"}. Make sure your internet connection is active and API key is correct.",
                    isUser = false
                )
                _chatMessages.value = _chatMessages.value + errorMsg
            } finally {
                _isSearching.value = false
            }
        }
    }

    /**
     * Adds a new document to the library and triggers embedding generation.
     */
    fun addNewDocument(title: String, content: String, onSuccess: () -> Unit) {
        if (title.trim().isEmpty() || content.trim().isEmpty()) {
            _errorMessage.value = "Title and Content cannot be empty."
            return
        }
        viewModelScope.launch {
            _isAddingDoc.value = true
            _errorMessage.value = null
            try {
                repository.addDocument(title, content)
                onSuccess()
            } catch (e: Exception) {
                _errorMessage.value = "Failed to add document: ${e.localizedMessage ?: "Unknown error"}"
            } finally {
                _isAddingDoc.value = false
            }
        }
    }

    /**
     * Deletes a document by its ID.
     */
    fun deleteDocument(id: Int) {
        viewModelScope.launch {
            _errorMessage.value = null
            try {
                repository.deleteDocumentById(id)
            } catch (e: Exception) {
                _errorMessage.value = "Failed to delete document: ${e.localizedMessage ?: "Unknown error"}"
            }
        }
    }

    /**
     * Clears all documents and resets search results/chat.
     */
    fun clearLibrary() {
        viewModelScope.launch {
            _errorMessage.value = null
            try {
                repository.clearAll()
                _searchResults.value = emptyList()
                _chatMessages.value = listOf(
                    ChatMessage(
                        text = "Document Library cleared. You can add new custom documents or ask questions (results will be limited until you add context).",
                        isUser = false
                    )
                )
            } catch (e: Exception) {
                _errorMessage.value = "Failed to clear library: ${e.localizedMessage ?: "Unknown error"}"
            }
        }
    }

    fun dismissError() {
        _errorMessage.value = null
    }
}

class DocumentViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DocumentViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return DocumentViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
