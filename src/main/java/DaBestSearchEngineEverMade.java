import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.custom.CustomAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexReader;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.queryparser.classic.QueryParser;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.Query;
import org.apache.lucene.search.TopDocs;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.apache.lucene.store.Directory;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class DaBestSearchEngineEverMade {

    private static final String OLLAMA_URL = "http://localhost:11434/api/generate";
    private static final String MODEL_NAME = "llama3.2";
    private static final ObjectMapper mapper = new ObjectMapper();

    private JFrame frame;
    private JTextField inputField;
    private JTextArea resultArea;
    private JButton searchButton, clearButton, exitButton;

    private Analyzer analyzer;
    private IndexSearcher searcher;
    private QueryParser parser;
    private Directory directory;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                // FIXED: Changed from AISmartSearchEngineGUI to DaBestSearchEngineEverMade
                new DaBestSearchEngineEverMade().createAndShowGUI();
            } catch (Exception e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null, "Error: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    public void createAndShowGUI() throws Exception {
        directory = new ByteBuffersDirectory();
        analyzer = createSmartAnalyzer();
        indexSampleDocuments(directory, analyzer);

        IndexReader reader = DirectoryReader.open(directory);
        searcher = new IndexSearcher(reader);
        parser = new QueryParser("content", analyzer);

        frame = new JFrame("AI Smart Search Engine");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(950, 700);
        frame.setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout(15, 15));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel topPanel = new JPanel(new BorderLayout(10, 0));
        inputField = new JTextField();
        inputField.setFont(new Font("SansSerif", Font.PLAIN, 16));
        searchButton = new JButton("Ask AI");
        searchButton.setPreferredSize(new Dimension(120, 40));

        topPanel.add(new JLabel("Query: "), BorderLayout.WEST);
        topPanel.add(inputField, BorderLayout.CENTER);
        topPanel.add(searchButton, BorderLayout.EAST);

        resultArea = new JTextArea();
        resultArea.setEditable(false);
        resultArea.setFont(new Font("Monospaced", Font.PLAIN, 14));
        resultArea.setLineWrap(true);
        resultArea.setWrapStyleWord(true);
        resultArea.setMargin(new Insets(10, 10, 10, 10));
        JScrollPane scrollPane = new JScrollPane(resultArea);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        clearButton = new JButton("Clear");
        exitButton = new JButton("Exit");
        bottomPanel.add(new JLabel("Status: Ollama Ready "));
        bottomPanel.add(clearButton);
        bottomPanel.add(exitButton);

        mainPanel.add(topPanel, BorderLayout.NORTH);
        mainPanel.add(scrollPane, BorderLayout.CENTER);
        mainPanel.add(bottomPanel, BorderLayout.SOUTH);

        frame.add(mainPanel);

        searchButton.addActionListener(this::performSearch);
        inputField.addActionListener(this::performSearch);
        clearButton.addActionListener(e -> resultArea.setText(""));
        exitButton.addActionListener(e -> System.exit(0));

        frame.setVisible(true);
        resultArea.setText("System Ready.\n");
    }

    private Analyzer createSmartAnalyzer() throws Exception {
        return CustomAnalyzer.builder()
                .withTokenizer("standard")
                .addTokenFilter("englishpossessive")
                .addTokenFilter("lowercase")
                .addTokenFilter("stop")
                .addTokenFilter("porterstem")
                .build();
    }

    private void indexSampleDocuments(Directory directory, Analyzer analyzer) throws Exception {
        IndexWriterConfig config = new IndexWriterConfig(analyzer);
        try (IndexWriter writer = new IndexWriter(directory, config)) {
            addDoc(writer, "Java is a versatile, object-oriented programming language used for Android and web servers.", "Java Overview");
            addDoc(writer, "Lucene is a high-performance, full-featured text search engine library written in Java.", "Lucene Search");
            addDoc(writer, "Ollama allows you to run open-source large language models locally on your machine.", "Ollama Guide");
            addDoc(writer, "Natural Language Processing involves stemming and tokenization for better indexing.", "NLP Basics");
        }
    }

    private void addDoc(IndexWriter writer, String content, String title) throws Exception {
        Document doc = new Document();
        doc.add(new TextField("content", content, Field.Store.YES));
        doc.add(new TextField("title", title, Field.Store.YES));
        writer.addDocument(doc);
    }

    private void performSearch(ActionEvent e) {
        String userQuery = inputField.getText().trim();
        if (userQuery.isEmpty()) return;

        resultArea.setText("Processing...\n");
        searchButton.setEnabled(false);

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                String rewritten = rewriteQueryWithAI(userQuery);
                Query luceneQuery = parser.parse(rewritten);
                TopDocs results = searcher.search(luceneQuery, 5);

                StringBuilder output = new StringBuilder();
                StringBuilder contextForAI = new StringBuilder();

                if (results.totalHits.value > 0) {
                    for (var hit : results.scoreDocs) {
                        Document doc = searcher.doc(hit.doc);
                        contextForAI.append(doc.get("content")).append(" ");
                    }
                }

                String aiResponse = generateAIAnswer(userQuery, contextForAI.toString());
                output.append("💡 AI ANSWER:\n").append(aiResponse);

                return output.toString();
            }

            @Override
            protected void done() {
                try {
                    resultArea.setText(get());
                } catch (Exception ex) {
                    resultArea.setText("Error: " + ex.getCause().getMessage());
                }
                searchButton.setEnabled(true);
            }
        }.execute();
    }

    private String rewriteQueryWithAI(String query) throws Exception {
        String prompt = "Extract only search keywords from: " + query;
        return callOllama(prompt);
    }

    private String generateAIAnswer(String question, String context) throws Exception {
        String prompt = context.isEmpty() 
            ? "Answer based on general knowledge: " + question 
            : "Context: " + context + "\nQuestion: " + question;
        return callOllama(prompt);
    }

    private String callOllama(String prompt) throws Exception {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();

        ObjectNode body = mapper.createObjectNode();
        body.put("model", MODEL_NAME);
        body.put("prompt", prompt);
        body.put("stream", false);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(OLLAMA_URL))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .build();

        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                return mapper.readTree(response.body()).get("response").asText().trim();
            } else {
                return "Error " + response.statusCode();
            }
        } catch (Exception e) {
            return "Connection Failed.";
        }
    }
}