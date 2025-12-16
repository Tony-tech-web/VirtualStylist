import java.io.*;
import java.net.*;
import java.nio.file.Files;
import java.util.Base64;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AIAssistantService {

    private static final String API_KEY = "AIzaSyC69z9GcSqlZ2oVAgoN0r3cr26_718A8Zw";
    // Using gemini-2.5-flash as requested by user
    private static final String API_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key="
            + API_KEY;

    public String getGreeting() {
        return "System Online. Gemini AI Connected. Ready to analyze style.";
    }

    // --- Image Analysis (Vision) ---
    public CompletableFuture<String> analyzeOutfitReal(File imageFile, String occasion, String weather) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                if (imageFile == null || !imageFile.exists()) {
                    return "Error: No image source found.";
                }

                String base64Image = encodeImageToBase64(imageFile);
                if (base64Image == null)
                    return "Error: Failed to encode image.";

                // Contextual Prompt
                String promptText = "First, verify if there is a person in this image. If no person is clearly visible, reply 'NO_PERSON'. "
                        +
                        "If there is a person, act as a high-end futuristic fashion stylist. " +
                        "Analyze their outfit for a '" + occasion + "' in '" + weather + "' weather. " +
                        "Give a score out of 10 and 2 specific improvements. Keep it brief (under 50 words).";

                String jsonPayload = createJsonPayloadWithImage(promptText, base64Image);
                return sendApiRequest(jsonPayload);

            } catch (Exception e) {
                e.printStackTrace();
                return "System Error: " + e.getMessage();
            }
        });
    }

    // --- General Chat (Text) ---
    public CompletableFuture<String> answerGeneralQuery(String userMessage) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                // Style Persona Prompt
                String promptText = "You are a Futuristic Virtual Stylist AI. Answer this user query briefly and stylishly: "
                        + userMessage;

                String jsonPayload = createJsonPayloadTextOnly(promptText);
                return sendApiRequest(jsonPayload);

            } catch (Exception e) {
                e.printStackTrace();
                return "System Error: " + e.getMessage();
            }
        });
    }

    // --- Helper Methods ---

    private String sendApiRequest(String jsonPayload) throws IOException {
        URL url = new URL(API_URL);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setDoOutput(true);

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

        String rawJson = response.toString();

        if (code != 200) {
            return "API Error (" + code + "): " + rawJson;
        }

        return extractTextFromGeminiResponse(rawJson);
    }

    private String encodeImageToBase64(File file) {
        try {
            byte[] fileContent = Files.readAllBytes(file.toPath());
            return Base64.getEncoder().encodeToString(fileContent);
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    private String createJsonPayloadWithImage(String text, String base64Image) {
        String escapedText = text.replace("\"", "\\\"").replace("\n", "\\n");
        return "{\n" +
                "  \"contents\": [{\n" +
                "    \"parts\": [\n" +
                "      { \"text\": \"" + escapedText + "\" },\n" +
                "      { \"inline_data\": {\n" +
                "          \"mime_type\": \"image/jpeg\",\n" +
                "          \"data\": \"" + base64Image + "\"\n" +
                "        }\n" +
                "      }\n" +
                "    ]\n" +
                "  }]\n" +
                "}";
    }

    // New payload maker for text-only chat
    private String createJsonPayloadTextOnly(String text) {
        String escapedText = text.replace("\"", "\\\"").replace("\n", "\\n");
        return "{\n" +
                "  \"contents\": [{\n" +
                "    \"parts\": [\n" +
                "      { \"text\": \"" + escapedText + "\" }\n" +
                "    ]\n" +
                "  }]\n" +
                "}";
    }

    private String extractTextFromGeminiResponse(String json) {
        try {
            Pattern p = Pattern.compile("\"text\"\\s*:\\s*\"(.*?)\"");
            Matcher m = p.matcher(json);
            if (m.find()) {
                String extracted = m.group(1);
                return extracted.replace("\\n", "\n").replace("\\\"", "\"");
            }
        } catch (Exception e) {
            return "Parsing Error: Could not read AI response.";
        }
        return "AI Response Unreadable (Raw): " + json.substring(0, Math.min(json.length(), 100)) + "...";
    }
}
