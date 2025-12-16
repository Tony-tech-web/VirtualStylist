import javafx.application.Application;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.scene.Scene;
import javafx.scene.image.*;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.control.*;
import javafx.geometry.Pos;
import javafx.geometry.Insets;

import java.io.*;
import java.net.*;
// OpenCV imports removed

public class Main extends Application {
    private ImageView imageView = new ImageView();
    private File currentImageFile = null;
    private AIAssistantService aiService = new AIAssistantService();
    private TextArea chatLog = new TextArea();
    private StackPane imageContainer = new StackPane();

    @Override
    public void start(Stage stage) {

        // --- Left Side: Controls & Image ---
        Button uploadButton = new Button("UPLOAD IMAGE");
        Button generateButton = new Button("GENERATE ADVICE");
        ComboBox<String> occasionBox = new ComboBox<>();
        ComboBox<String> weatherBox = new ComboBox<>();
        Button historyButton = new Button("HISTORY DB");

        // Initialize combo boxes
        occasionBox.getItems().addAll("Casual", "Formal", "Party", "Interview");
        occasionBox.setPromptText("SELECT PROTOCOL (Occasion)");

        weatherBox.getItems().addAll("Sunny", "Cloudy", "Rainy", "Cold");
        weatherBox.setPromptText("ENV PARAMETERS (Weather)");

        // Add CSS class names
        uploadButton.getStyleClass().add("button");
        generateButton.getStyleClass().add("button");
        generateButton.setStyle("-fx-border-color: #ff00ff; -fx-text-fill: #ff00ff;");
        historyButton.getStyleClass().add("button");
        imageView.getStyleClass().add("image-view");

        // Image Container for HUD
        imageContainer.getStyleClass().add("image-view-container");
        imageContainer.setMinSize(320, 320);
        imageContainer.getChildren().add(imageView);

        Label titleLabel = new Label("VIRTUAL STYLIST // V2.0");
        titleLabel.getStyleClass().add("header-label");

        VBox leftPane = new VBox(15, titleLabel, uploadButton, imageContainer, occasionBox, weatherBox, generateButton,
                historyButton);
        leftPane.setAlignment(Pos.TOP_CENTER);
        leftPane.setPadding(new Insets(20));

        // --- Right Side: AI Assistant Chat ---
        VBox chatBox = new VBox(10);
        chatBox.getStyleClass().add("chat-area");
        chatBox.setPadding(new Insets(10));

        Label chatHeader = new Label("AI ASSISTANT LINK");
        chatHeader.setStyle("-fx-text-fill: #ff00ff; -fx-font-weight: bold;");

        chatLog.setEditable(false);
        chatLog.setWrapText(true);
        chatLog.setText("AI: " + aiService.getGreeting() + "\n\n");
        chatLog.setStyle("-fx-control-inner-background: #000000; -fx-text-fill: #00ff00; -fx-font-family: 'Consolas';");
        chatLog.setPrefHeight(400);

        TextField chatInput = new TextField();
        chatInput.setPromptText("Enter command/query...");
        chatInput.setStyle("-fx-background-color: #111; -fx-text-fill: white; -fx-border-color: #555;");

        Button sendButton = new Button("SEND");

        // Use a shared handler for Button and Enter Key
        javafx.event.EventHandler<javafx.event.ActionEvent> sendHandler = e -> {
            String msg = chatInput.getText();
            if (!msg.isEmpty()) {
                chatLog.appendText("USER: " + msg + "\n");
                chatInput.clear();
                chatLog.appendText("AI: Processing...\n");

                // Call General Chat API
                aiService.answerGeneralQuery(msg).thenAccept(response -> {
                    javafx.application.Platform.runLater(() -> {
                        chatLog.appendText("GEMINI: " + response + "\n\n");
                    });
                });
            }
        };

        sendButton.setOnAction(sendHandler);
        chatInput.setOnAction(sendHandler); // Bind Enter Key

        HBox inputBox = new HBox(5, chatInput, sendButton);
        chatInput.prefWidthProperty().bind(inputBox.widthProperty().subtract(80));

        chatBox.getChildren().addAll(chatHeader, chatLog, inputBox);

        // --- Split Pane Layout ---
        SplitPane mainSplit = new SplitPane();
        mainSplit.getItems().addAll(leftPane, chatBox);
        mainSplit.setDividerPositions(0.6);

        // --- Event Handling ---
        uploadButton.setOnAction(e -> {
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Initiate Image Scan");
            File file = fileChooser.showOpenDialog(stage);

            if (file != null) {
                currentImageFile = file;
                Image image = new Image(file.toURI().toString());
                imageView.setImage(image);
                imageView.setFitWidth(300);
                imageView.setPreserveRatio(true);

                doLocalAnalysis();
            }
        });

        generateButton.setOnAction(e -> {
            if (currentImageFile != null) {
                String occ = (occasionBox.getValue() != null) ? occasionBox.getValue() : "Casual";
                String env = (weatherBox.getValue() != null) ? weatherBox.getValue() : "Sunny";

                chatLog.appendText("\nAI: Initiating Real-Time Deep Scan for " + occ + "/" + env + "...\n");

                // Call Real AI
                aiService.analyzeOutfitReal(currentImageFile, occ, env).thenAccept(response -> {
                    javafx.application.Platform.runLater(() -> {
                        chatLog.appendText("GEMINI: " + response + "\n\n");
                    });
                });
            } else {
                showAlert("ERROR: Upload an image first!");
            }
        });

        // Handle View History button click
        historyButton.setOnAction(e -> {
            try {
                File historyFile = new File("history.txt");
                if (!historyFile.exists()) {
                    showAlert("DATABASE EMPTY: No history found.");
                    return;
                }

                java.util.List<String> lines = java.nio.file.Files.readAllLines(historyFile.toPath());
                VBox historyVBox = new VBox(10);
                historyVBox.getStyleClass().add("history-vbox");

                java.util.List<String> block = new java.util.ArrayList<>();
                for (String line : lines) {
                    if (line.equals("---")) {
                        if (!block.isEmpty()) {
                            historyVBox.getChildren().add(createHistoryEntry(block));
                            block.clear();
                        }
                    } else {
                        block.add(line);
                    }
                }
                if (!block.isEmpty()) {
                    historyVBox.getChildren().add(createHistoryEntry(block));
                }

                ScrollPane scrollPane = new ScrollPane(historyVBox);
                scrollPane.setFitToWidth(true);
                scrollPane.getStyleClass().add("scroll-pane");

                Stage historyStage = new Stage();
                Scene hScene = new Scene(scrollPane, 500, 600);
                URL cssUrl = getClass().getResource("/resources/css/style.css");
                if (cssUrl != null)
                    hScene.getStylesheets().add(cssUrl.toExternalForm());

                historyStage.setTitle("ARCHIVE // HISTORY DB");
                historyStage.setScene(hScene);
                historyStage.show();

            } catch (Exception ex) {
                showAlert("SYSTEM ERROR: " + ex.getMessage());
                ex.printStackTrace();
            }
        });

        // Root layout
        Scene scene = new Scene(mainSplit, 900, 700);

        URL cssUrl = getClass().getResource("/resources/css/style.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }

        stage.setTitle("VIRTUAL STYLIST // AI POWERED");
        stage.setScene(scene);
        stage.show();
    }

    private void doLocalAnalysis() {
        if (currentImageFile == null)
            return;
        try {
            // Use Stubbed Analyzer
            ImageAnalyzer.SimpleScalar skinTone = ImageAnalyzer.analyze(currentImageFile.getAbsolutePath());
            String gender = GenderDetector.detectGender(currentImageFile);
            String shape = BodyShapeAnalyzer.analyzeShape(currentImageFile);

            // Add Overlay
            javafx.application.Platform.runLater(() -> {
                TrackingOverlay.addTrackingUI(imageContainer, imageView.getBoundsInParent().getWidth(),
                        imageView.getBoundsInParent().getHeight());
            });

            // Update AI Chat
            chatLog.appendText("AI: Local Scan Complete. Select Occasion & Click 'GENERATE ADVICE' for Deep Scan.\n");

        } catch (Exception ex) {
            chatLog.appendText("ERROR: Scan failed. " + ex.getMessage() + "\n");
        }
    }

    private HBox createHistoryEntry(java.util.List<String> block) {
        String imagePath = "";
        StringBuilder infoText = new StringBuilder();

        for (String line : block) {
            if (line.startsWith("ImagePath: ")) {
                imagePath = line.substring("ImagePath: ".length());
            } else {
                infoText.append(line).append("\n");
            }
        }

        ImageView imgView = new ImageView();
        try {
            File imgFile = new File(imagePath);
            if (imgFile.exists()) {
                Image img = new Image(imgFile.toURI().toString(), 100, 100, true, true);
                imgView.setImage(img);
            }
        } catch (Exception e) {
            // ignore
        }

        Label infoLabel = new Label(infoText.toString());
        infoLabel.getStyleClass().add("history-info");

        HBox hbox = new HBox(10, imgView, infoLabel);
        hbox.setAlignment(Pos.CENTER_LEFT);
        hbox.getStyleClass().add("history-entry");

        return hbox;
    }

    private void showAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("SYSTEM ALERT");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.getDialogPane().getStyleClass().add("dialog-pane");
        alert.showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}

// Supporting Classes
class GenderDetector {
    public static String detectGender(File imageFile) {
        String fileName = imageFile.getName().toLowerCase();
        return (fileName.contains("female") || fileName.contains("woman")) ? "Female" : "Male";
    }
}

class BodyShapeAnalyzer {
    public static String analyzeShape(File imageFile) {
        return "Slim"; // Stub
    }
}

class WeatherService {
    public static String getCurrentWeather() {
        return "Sunny";
    }
}

class OutfitRecommender {
    public static String recommend(String gender, String shape, ImageAnalyzer.SimpleScalar skinTone, String weather,
            String occasion) {
        return "Deep Scan Required";
    }
}

class HistoryManager {
    private static final File historyFile = new File("history.txt");

    public static void saveHistory(String filepath, String gender, String shape, String outfit) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(historyFile, true))) {
            writer.write("ImagePath: " + filepath);
            writer.newLine();
            writer.write("Gender: " + gender);
            writer.newLine();
            writer.write("Shape: " + shape);
            writer.newLine();
            writer.write("Outfit: " + outfit);
            writer.newLine();
            writer.write("---");
            writer.newLine();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
