
import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Properties;

public class TestAPI {
    private static final String API_KEY;

    // Load API key from configuration file
    static {
        Properties config = new Properties();
        try {
            config.load(new FileInputStream("config.properties"));
            API_KEY = config.getProperty("google.api.key");
            if (API_KEY == null || API_KEY.trim().isEmpty()) {
                throw new RuntimeException("API key not found in config.properties");
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to load API key from config.properties", e);
        }
    }

    public static void main(String[] args) {
        testModel("gemini-pro");
    }

    private static void testModel(String modelName) {
        try {
            String urlString = "https://generativelanguage.googleapis.com/v1beta/models/" + modelName
                    + ":generateContent?key=" + API_KEY;
            System.out.println("Testing Model: " + modelName);
            URL url = new URL(urlString);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setDoOutput(true);

            String jsonPayload = "{\"contents\": [{\"parts\": [{\"text\": \"Hello\"}]}]}";

            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = jsonPayload.getBytes("utf-8");
                os.write(input, 0, input.length);
            }

            int code = conn.getResponseCode();
            System.out.println("Response Code: " + code);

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
            System.out.println("Response Body: " + response.toString());

        } catch (Exception e) {
            System.out.println("Exception testing " + modelName + ": " + e.getMessage());
        }
    }
}
