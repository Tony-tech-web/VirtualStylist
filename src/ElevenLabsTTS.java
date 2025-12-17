
import io.github.cdimascio.dotenv.Dotenv;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import javax.sound.sampled.*;

public class ElevenLabsTTS {
    private static final String API_KEY;
    private static final String BASE_URL = "https://api.elevenlabs.io/v1";

    static {
        Dotenv dotenv = Dotenv.configure()
                .directory(".")
                .ignoreIfMissing()
                .load();
        API_KEY = dotenv.get("ELEVENLABS_API_KEY");
    }

    /**
     * Fetches all available voices from ElevenLabs
     */
    public static List<Voice> getVoices() {
        List<Voice> voices = new ArrayList<>();

        if (API_KEY == null || API_KEY.trim().isEmpty()) {
            System.err.println("ElevenLabs API key not configured");
            return voices;
        }

        try {
            URL url = new URL(BASE_URL + "/voices");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("xi-api-key", API_KEY);

            int responseCode = conn.getResponseCode();
            if (responseCode == 200) {
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(conn.getInputStream()));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
                reader.close();

                // Parse JSON response (simple parsing)
                voices = parseVoicesJson(response.toString());
            } else {
                System.err.println("Failed to fetch voices: " + responseCode);
            }

        } catch (Exception e) {
            System.err.println("Error fetching voices: " + e.getMessage());
            e.printStackTrace();
        }

        return voices;
    }

    /**
     * Converts text to speech using specified voice
     */
    public static void speak(String text, String voiceId) {
        if (API_KEY == null || API_KEY.trim().isEmpty()) {
            System.err.println("ElevenLabs API key not configured, falling back to Windows TTS");
            TextToSpeech.speak(text);
            return;
        }

        new Thread(() -> {
            try {
                // Prepare JSON payload
                String jsonPayload = "{"
                        + "\"text\":\"" + text.replace("\"", "\\\"") + "\","
                        + "\"model_id\":\"eleven_multilingual_v2\","
                        + "\"voice_settings\":{"
                        + "\"stability\":0.5,"
                        + "\"similarity_boost\":0.75,"
                        + "\"style\":0.0,"
                        + "\"use_speaker_boost\":true"
                        + "}"
                        + "}";

                URL url = new URL(BASE_URL + "/text-to-speech/" + voiceId);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("xi-api-key", API_KEY);
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);

                // Send request
                try (OutputStream os = conn.getOutputStream()) {
                    byte[] input = jsonPayload.getBytes("utf-8");
                    os.write(input, 0, input.length);
                }

                int responseCode = conn.getResponseCode();
                if (responseCode == 200) {
                    // Read audio data
                    InputStream audioStream = conn.getInputStream();
                    ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                    byte[] data = new byte[4096];
                    int bytesRead;
                    while ((bytesRead = audioStream.read(data, 0, data.length)) != -1) {
                        buffer.write(data, 0, bytesRead);
                    }

                    // Play audio
                    playAudio(buffer.toByteArray());
                } else {
                    System.err.println("TTS failed with code: " + responseCode);
                    // Fallback to Windows TTS
                    TextToSpeech.speak(text);
                }

            } catch (Exception e) {
                System.err.println("ElevenLabs TTS error: " + e.getMessage());
                // Fallback to Windows TTS
                TextToSpeech.speak(text);
            }
        }).start();
    }

    /**
     * Plays MP3 audio data
     */
    private static void playAudio(byte[] audioData) {
        try {
            // Save to temp file (ElevenLabs returns MP3)
            File tempFile = File.createTempFile("elevenlabs_", ".mp3");
            tempFile.deleteOnExit();

            try (FileOutputStream fos = new FileOutputStream(tempFile)) {
                fos.write(audioData);
            }

            // Play using system default player (simple approach)
            if (System.getProperty("os.name").toLowerCase().contains("win")) {
                Runtime.getRuntime().exec("cmd /c start /min \"\" \"" + tempFile.getAbsolutePath() + "\"");
            }

        } catch (Exception e) {
            System.err.println("Error playing audio: " + e.getMessage());
        }
    }

    /**
     * Simple JSON parser for voices (avoids external dependencies)
     */
    private static List<Voice> parseVoicesJson(String json) {
        List<Voice> voices = new ArrayList<>();

        try {
            // Find the "voices" array
            int voicesStart = json.indexOf("\"voices\":[");
            if (voicesStart == -1)
                return voices;

            String voicesArray = json.substring(voicesStart + 10);
            int voicesEnd = voicesArray.indexOf("]");
            voicesArray = voicesArray.substring(0, voicesEnd);

            // Split by voice objects
            String[] voiceObjects = voicesArray.split("\\},\\{");

            for (String voiceObj : voiceObjects) {
                voiceObj = voiceObj.replace("{", "").replace("}", "");

                String voiceId = extractJsonValue(voiceObj, "voice_id");
                String name = extractJsonValue(voiceObj, "name");
                String category = extractJsonValue(voiceObj, "category");
                String description = extractJsonValue(voiceObj, "description");

                if (voiceId != null && name != null) {
                    voices.add(new Voice(voiceId, name, category, description != null ? description : ""));
                }
            }

        } catch (Exception e) {
            System.err.println("Error parsing voices JSON: " + e.getMessage());
        }

        return voices;
    }

    /**
     * Extracts a value from a JSON string
     */
    private static String extractJsonValue(String json, String key) {
        String searchKey = "\"" + key + "\":\"";
        int start = json.indexOf(searchKey);
        if (start == -1)
            return null;

        start += searchKey.length();
        int end = json.indexOf("\"", start);
        if (end == -1)
            return null;

        return json.substring(start, end);
    }
}
