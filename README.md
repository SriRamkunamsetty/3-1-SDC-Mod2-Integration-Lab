# DocuAssist 🧠📄

DocuAssist is a smart, fully-functional mobile document assistant and on-device vector search environment built with modern **Android, Jetpack Compose, Room SQLite, Retrofit,** and the **Google Gemini API**. 

Unlike conventional applications that rely on complex server-side vector databases (like Pinecone or Milvus), DocuAssist implements a complete **Retrieval-Augmented Generation (RAG)** pipeline entirely on-device!

---

## 🚀 Key Features

*   **⚡ Grounded AI Chat Assistant (RAG)**: Ask any question and DocuAssist will automatically retrieve relevant text segments from your local document library, formulate a grounded prompt, and stream an answer from **Gemini 3.5 Flash**—ensuring results are accurate and sourced.
*   **📐 On-Device Vector Search**: Compute and compare 768-dimension floating-point vectors in real-time. Input any query, generate its embedding via **text-embedding-004**, and perform cosine similarity matching instantly over Room SQLite datasets.
*   **📚 Private Document Index**: A fully managed local library where you can add custom files, reports, or documentation segments. Each entry is vectorized and securely saved on-device.
*   **🎨 High-Fidelity Technical Dark UI**: Adheres to modern Material Design 3 guidelines, using a customized Obsidian/Slate palette with electric sapphire and emerald teal accents, smooth micro-interactions, and edge-to-edge layout styling.

---

## 🛠️ Architecture

DocuAssist adheres strictly to modern Android development best practices and **MVVM Architecture**:

```
+-----------------------------------------------------------+
|                        UI LAYER                           |
|  [MainActivity] (Compose Screens, Custom Tabs, Forms)    |
|                          ▲                                |
|                          ▼                                |
|  [DocumentViewModel] (Reactive UI State Flow Management)  |
+----------------------------▲------------------------------+
                             │
+----------------------------▼------------------------------+
|                     REPOSITORY LAYER                      |
|  [DocumentRepository]                                     |
|  - Cosine Similarity computations on Float Vectors        |
|  - Grounded RAG Prompt assembly                           |
+----------------------------▲------------------------------+
                             │
            +----------------┴----------------+
            ▼                                 ▼
+-----------------------+         +-----------------------+
|      DATA LAYER       |         |     NETWORK LAYER     |
| [Room SQLite Database]|         |   [Gemini API REST]   |
| - DocumentEntity      |         |  - text-embedding-004 |
| - DocumentDao         |         |  - gemini-3.5-flash   |
| - VectorConverter     |         |  - Retrofit + Moshi   |
+-----------------------+         +-----------------------+
```

### Technical Specs:
*   **Vector Metric**: Cosine Similarity ($\frac{A \cdot B}{\|A\| \|B\|}$) mapped between $-1.0$ and $1.0$.
*   **Embedding Model**: `models/text-embedding-004` (768-dimensional float arrays).
*   **Generative Model**: `models/gemini-3.5-flash` for fast, cost-efficient, context-driven synthesis.

---

## ⚙️ Configuration & Secrets

API keys are securely handled using the **Secrets Gradle Plugin** and local `.env` environment loading:

1.  Add your Gemini API Key directly inside the **Secrets Panel in the AI Studio UI**, OR write it inside the root `/.env` file:
    ```properties
    GEMINI_API_KEY=your_actual_gemini_api_key
    ```
2.  The key is injected into `BuildConfig.GEMINI_API_KEY` at compile-time and is never hardcoded inside the code.

---

## 📖 How to Use

1.  **Auto-Seeding**: On first run, the app detects an empty database and automatically seeds three educational documents (explaining Jetpack Compose, vector searches, and Gemini) by calling the embedding API to index them.
2.  **Add Custom Data**: Navigate to the **Library** tab, click the floating `+` button, enter a Title and Body content, and tap **Vectorize & Save**.
3.  **Perform Semantic Search**: Go to the **AI Assistant** tab and select **Vector Search**. Type a concept (e.g. "edge-to-edge") to view sorted matches with exact cosine similarity percentages.
4.  **Chat with Library**: Switch to the **Grounded Chat** tab, ask any question, and tap **Send**. The assistant will show you exactly which documents were retrieved as sources to answer your query!
