
import java.io.IOException;

public class TextToSpeech {

    // Voice configuration
    private static final String VOICE_GENDER = "Female"; // Options: Female, Male, Neutral
    private static final int SPEECH_RATE = 2; // -10 to 10 (0 = normal, positive = faster, negative = slower)
    private static final int VOLUME = 100; // 0 to 100

    /**
     * Speaks the given text using Windows Speech Synthesis with enhanced
     * personality
     */
    public static void speak(String text) {
        speak(text, VOICE_GENDER, SPEECH_RATE, VOLUME);
    }

    /**
     * Speaks with custom voice settings
     * 
     * @param text   The text to speak
     * @param gender "Female", "Male", or "Neutral"
     * @param rate   Speech rate: -10 (slowest) to 10 (fastest), 0 = normal
     * @param volume Volume: 0 (silent) to 100 (loudest)
     */
    public static void speak(String text, String gender, int rate, int volume) {
        // Run in a separate thread to avoid freezing UI
        new Thread(() -> {
            try {
                // Escape quotes for PowerShell
                String sanitized = text.replace("\"", "'").replace("\n", " ");

                // Truncate if too long to prevent command line overflow
                if (sanitized.length() > 500) {
                    sanitized = sanitized.substring(0, 500) + "...";
                }

                // Build PowerShell command with enhanced voice settings
                String command = "powershell -Command \"Add-Type -AssemblyName System.Speech; " +
                        "$synth = New-Object System.Speech.Synthesis.SpeechSynthesizer; " +
                        "$synth.SelectVoiceByHints('" + gender + "'); " +
                        "$synth.Rate = " + rate + "; " +
                        "$synth.Volume = " + volume + "; " +
                        "$synth.Speak('" + sanitized + "');\"";

                ProcessBuilder pb = new ProcessBuilder("cmd.exe", "/c", command);
                pb.redirectErrorStream(true);
                Process p = pb.start();
                p.waitFor();

            } catch (Exception e) {
                System.err.println("TTS Error: " + e.getMessage());
            }
        }).start();
    }

    /**
     * Lists all available voices on the system
     * Useful for debugging and voice selection
     */
    public static void listAvailableVoices() {
        try {
            String command = "powershell -Command \"Add-Type -AssemblyName System.Speech; " +
                    "$synth = New-Object System.Speech.Synthesis.SpeechSynthesizer; " +
                    "$synth.GetInstalledVoices() | ForEach-Object { $_.VoiceInfo.Name }\"";

            ProcessBuilder pb = new ProcessBuilder("cmd.exe", "/c", command);
            pb.redirectErrorStream(true);
            Process p = pb.start();

            java.io.BufferedReader reader = new java.io.BufferedReader(
                    new java.io.InputStreamReader(p.getInputStream()));
            String line;
            System.out.println("Available voices:");
            while ((line = reader.readLine()) != null) {
                System.out.println("  - " + line);
            }
            p.waitFor();

        } catch (Exception e) {
            System.err.println("Error listing voices: " + e.getMessage());
        }
    }
}
