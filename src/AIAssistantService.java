import java.io.FileInputStream;
import java.util.Properties;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.UnknownHostException;
import java.net.SocketTimeoutException;
import java.io.OutputStream;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.Base64;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.CompletableFuture;

public class AIAssistantService {
    private static final String API_KEY;
    private static final String API_URL;

    // Load API key from configuration file
    static {
        Properties config = new Properties();
        String apiKey = null;
        try {
            config.load(new FileInputStream("config.properties"));
            apiKey = config.getProperty("google.api.key");
            if (apiKey == null || apiKey.trim().isEmpty() || apiKey.equals("YOUR_API_KEY_HERE")) {
                throw new RuntimeException(
                        "API key not configured. Please add your Google API key to config.properties");
            }
        } catch (IOException e) {
            throw new RuntimeException(
                    "Failed to load config.properties. Please ensure the file exists in the project root directory.",
                    e);
        }
        API_KEY = apiKey;
        API_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key="
                + API_KEY;
    }

    public CompletableFuture<String> analyzeOutfitReal(File imageFile, String p1, String p2, String p3, String p4,
            String p5) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                if (!imageFile.exists())
                    return "Error: Image file not found.";

                String base64Image = encodeFileToBase64(imageFile);

                // New 5-Point System Prompt
                String promptText = "Analyze this outfit using the V3.0 Stylist Protocol. \n" +
                        "1. Occasion Protocol: " + p1 + "\n" +
                        "2. Style Signature: " + p2 + "\n" +
                        "3. Form & Flow: " + p3 + "\n" +
                        "4. Chromatic Compass: " + p4 + "\n" +
                        "5. Comfort Quotient: " + p5 + "\n" +
                        "Provide a sophisticated, concise critique and 3 specific actionable improvements. Address the user with style and warmth.";

                String jsonPayload = createJsonPayload(promptText, base64Image, "image/jpeg");
                return sendApiRequest(jsonPayload);

            } catch (Exception e) {
                e.printStackTrace();
                return "Analysis Failed: " + e.getMessage();
            }
        });
    }

    public CompletableFuture<String> answerGeneralQuery(String userMessage) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                // Warm Stylist Persona
                String promptText = "You are a warm, helpful, and ultra-stylish Virtual Stylist. Answer this fashion query: "
                        + userMessage;
                String jsonPayload = createJsonPayloadTextOnly(promptText);
                return sendApiRequest(jsonPayload);
            } catch (Exception e) {
                e.printStackTrace();
                return "Fashion Link Error: " + e.getMessage();
            }
        });
    }

    public CompletableFuture<String> processAudioInput(File audioFile) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                if (audioFile == null || !audioFile.exists())
                    return "Error: Audio feed empty.";
                String base64Audio = encodeFileToBase64(audioFile);
                String promptText = "Listen to this user query. Respond as a warm Virtual Stylist.";
                String jsonPayload = createJsonPayload(promptText, base64Audio, "audio/wav");
                return sendApiRequest(jsonPayload);
            } catch (Exception e) {
                e.printStackTrace();
                return "Audio Processing Failure: " + e.getMessage();
            }
        });
    }

    private String sendApiRequest(String jsonPayload) throws IOException {
        int retries = 3;
        while (retries > 0) {
            try {
                URL url = new URL(API_URL);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(12000);

                try (OutputStream os = conn.getOutputStream()) {
                    byte[] input = jsonPayload.getBytes("utf-8");
                    os.write(input, 0, input.length);
                }

                int code = conn.getResponseCode();
                BufferedReader br;
                if (code >= 200 && code < 300) {
                    br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "utf-8"));
                } else {
                    br = new BufferedReader(new InputStreamReader(conn.getErrorStream(), "utf-8"));
                }

                StringBuilder response = new StringBuilder();
                String responseLine;
                while ((responseLine = br.readLine()) != null) {
                    response.append(responseLine.trim());
                }

                if (code != 200) {
                    System.err.println("API Error " + code + ": " + response); // Log for debug
                    return "Stylist Brain Error (" + code + ")";
                }

                return extractTextFromGeminiResponse(response.toString());

            } catch (UnknownHostException | SocketTimeoutException e) {
                System.err.println("Network Glitch: " + e.getMessage() + ". Retrying...");
                retries--;
                if (retries == 0)
                    return "Connection Failed. Please check your internet.";
                try {
                    Thread.sleep(1500);
                } catch (InterruptedException ignored) {
                }
            }
        }
        return "Unknown Network Error";
    }

    private String encodeFileToBase64(File file) throws IOException {
        byte[] fileContent = java.nio.file.Files.readAllBytes(file.toPath());
        return Base64.getEncoder().encodeToString(fileContent);
    }

    private String createJsonPayload(String text, String base64Data, String mimeType) {
        // Safe JSON construction
        String cleanText = text.replace("\"", "\\\"").replace("\n", " ");
        return "{"
                + "\"contents\": [{"
                + "\"parts\": ["
                + "{\"text\": \"" + cleanText + "\"},"
                + "{\"inline_data\": {\"mime_type\": \"" + mimeType + "\", \"data\": \"" + base64Data + "\"}}"
                + "]"
                + "}]"
                + "}";
    }

    private String createJsonPayloadTextOnly(String text) {
        String cleanText = text.replace("\"", "\\\"").replace("\n", " ");
        return "{"
                + "\"contents\": [{"
                + "\"parts\": ["
                + "{\"text\": \"" + cleanText + "\"}"
                + "]"
                + "}]"
                + "}";
    }

    private String extractTextFromGeminiResponse(String jsonResponse) {
        // Quick & Dirty parsing to avoid heavy JSON libraries
        int textIndex = jsonResponse.indexOf("\"text\": \"");
        if (textIndex != -1) {
            int startIndex = textIndex + 9;
            int endIndex = jsonResponse.indexOf("\"", startIndex);
            // Handle escaped quotes in response if possible, but basic substring is usually
            // enough for simple replies
            // A better way is needed for complex responses, but this suffices for the MVP.
            // Better Robustness:
            StringBuilder sb = new StringBuilder();
            boolean escaped = false;
            for (int i = startIndex; i < jsonResponse.length(); i++) {
                char c = jsonResponse.charAt(i);
                if (escaped) {
                    if (c == 'n')
                        sb.append('\n');
                    else if (c == '\"')
                        sb.append('\"');
                    else
                        sb.append(c);
                    escaped = false;
                } else {
                    if (c == '\\')
                        escaped = true;
                    else if (c == '\"')
                        break; // End of string
                    else
                        sb.append(c);
                }
            }
            return sb.toString();
        }
        return "Stylist is speechless. (Parse Error)";
    }
}
