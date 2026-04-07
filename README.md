# 🚀 DaBestSearchEngineEverMade

A high-performance Java Swing application that combines **Apache Lucene** for local indexing and **Ollama (Llama 3.2)** for AI-powered query expansion and response generation.

## Features
* **Smart Analysis:** Uses Porter Stemming and Stop-word filtering for precise indexing.
* **AI Integration:** Connects to a local Ollama instance to rewrite queries and summarize results.
* **Asynchronous UI:** Uses `SwingWorker` to keep the interface smooth during AI processing.

## Getting Started
1. **Install Ollama:** Download it from [ollama.com](https://ollama.com).
2. **Download the Model:** Run `ollama pull llama3.2` in your terminal.
3. **Build the Project:** Run `mvn clean install` or open in your favorite IDE.

## Usage
* Enter a search query in the text field.
* Click **Ask AI** to see the system find local context and generate a smart answer.