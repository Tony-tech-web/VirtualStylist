
import java.io.IOException;

public class TextToSpeech {

    public static void speak(String text) {
        // Run in a separate thread to avoid freezing UI
        new Thread(() -> {
            try {
                // Escape quotes for PowerShell
                String sanitized = text.replace("\"", "'").replace("\n", " ");

                // Truncate if too long to prevent command line overflow
                if (sanitized.length() > 500) {
                    sanitized = sanitized.substring(0, 500) + "...";
                }

                String command = "powershell -Command \"Add-Type -AssemblyName System.Speech; " +
                        "$synth = New-Object System.Speech.Synthesis.SpeechSynthesizer; " +
                        "$synth.SelectVoiceByHints('Female'); " +
                        "$synth.Speak('" + sanitized + "');\"";

                ProcessBuilder pb = new ProcessBuilder("cmd.exe", "/c", command);
                // Correctly hide window/output
                pb.redirectErrorStream(true);
                Process p = pb.start();
                p.waitFor();

            } catch (Exception e) {
                System.err.println("TTS Error: " + e.getMessage());
            }
        }).start();
    }
}
