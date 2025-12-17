
import javax.sound.sampled.*;
import java.io.*;

public class AudioRecorder {
    private TargetDataLine targetLine;
    private File audioFile = new File("voice_input.wav");

    public void startRecording() {
        new Thread(() -> {
            try {
                AudioFormat format = new AudioFormat(16000, 16, 1, true, false); // 16kHz, 16-bit, Mono suitable for AI
                DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);

                if (!AudioSystem.isLineSupported(info)) {
                    System.err.println("Microphone not supported");
                    return;
                }

                targetLine = (TargetDataLine) AudioSystem.getLine(info);
                targetLine.open(format);
                targetLine.start();

                AudioInputStream ais = new AudioInputStream(targetLine);
                AudioSystem.write(ais, AudioFileFormat.Type.WAVE, audioFile);

            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    public File stopRecording() {
        if (targetLine != null) {
            targetLine.stop();
            targetLine.close();
        }
        return audioFile;
    }
}
