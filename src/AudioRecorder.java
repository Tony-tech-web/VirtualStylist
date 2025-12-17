
import javax.sound.sampled.*;
import java.io.*;

public class AudioRecorder {
    private TargetDataLine targetLine;
    private ByteArrayOutputStream audioBuffer;
    private boolean isRecording = false;

    /**
     * Starts recording audio from the microphone into memory
     */
    public void startRecording() {
        audioBuffer = new ByteArrayOutputStream();
        isRecording = true;

        new Thread(() -> {
            try {
                // 16kHz, 16-bit, Mono - optimal for AI speech recognition
                AudioFormat format = new AudioFormat(16000, 16, 1, true, false);
                DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);

                if (!AudioSystem.isLineSupported(info)) {
                    System.err.println("Microphone not supported");
                    return;
                }

                targetLine = (TargetDataLine) AudioSystem.getLine(info);
                targetLine.open(format);
                targetLine.start();

                byte[] buffer = new byte[4096];
                while (isRecording) {
                    int bytesRead = targetLine.read(buffer, 0, buffer.length);
                    if (bytesRead > 0) {
                        audioBuffer.write(buffer, 0, bytesRead);
                    }
                }

            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    /**
     * Stops recording and returns a temporary audio file
     * File is created in temp directory and should be deleted after use
     */
    public File stopRecording() {
        isRecording = false;

        if (targetLine != null) {
            targetLine.stop();
            targetLine.close();
        }

        try {
            // Create temp file in system temp directory (auto-cleanup on exit)
            File tempFile = File.createTempFile("voice_input_", ".wav");
            tempFile.deleteOnExit(); // Auto-delete when JVM exits

            // Write audio data to file
            AudioFormat format = new AudioFormat(16000, 16, 1, true, false);
            byte[] audioData = audioBuffer.toByteArray();
            ByteArrayInputStream bais = new ByteArrayInputStream(audioData);
            AudioInputStream ais = new AudioInputStream(bais, format, audioData.length / format.getFrameSize());

            AudioSystem.write(ais, AudioFileFormat.Type.WAVE, tempFile);

            System.out.println("Audio saved to: " + tempFile.getAbsolutePath());
            return tempFile;

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Gets the current recording duration in seconds
     */
    public double getRecordingDuration() {
        if (audioBuffer == null)
            return 0;

        // Calculate duration: bytes / (sample_rate * bytes_per_sample * channels)
        int bytes = audioBuffer.size();
        double duration = bytes / (16000.0 * 2.0 * 1.0); // 16kHz, 16-bit (2 bytes), mono
        return duration;
    }
}
