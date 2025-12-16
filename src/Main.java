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

    // static { System.loadLibrary(Core.NATIVE_LIBRARY_NAME); } removed

    @Override
    public void start(Stage stage) {
        AIAssistantService aiService = new AIAssistantService();

        // --- Left Side: Controls & Image ---
        Button uploadButton = new Button("UPLOAD IMAGE");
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
        historyButton.getStyleClass().add("button");
        imageView.getStyleClass().add("image-view");

        // Image Container for HUD
        StackPane imageContainer = new StackPane();
        imageContainer.getStyleClass().add("image-view-container");
        imageContainer.setMinSize(320, 320);
        imageContainer.getChildren().add(imageView);

        Label titleLabel = new Label("VIRTUAL STYLIST // V2.0");
        titleLabel.getStyleClass().add("header-label");

        VBox leftPane = new VBox(15, titleLabel, uploadButton, imageContainer, occasionBox, weatherBox, historyButton);
        leftPane.setAlignment(Pos.TOP_CENTER);
        leftPane.setPadding(new Insets(20));

        // --- Right Side: AI Assistant Chat ---
        VBox chatBox = new VBox(10);
        chatBox.getStyleClass().add("chat-area");
        chatBox.setPadding(new Insets(10));

        Label chatHeader = new Label("AI ASSISTANT LINK");
        chatHeader.setStyle("-fx-text-fill: #ff00ff; -fx-font-weight: bold;");

        TextArea chatLog = new TextArea();
        chatLog.setEditable(false);
        chatLog.setWrapText(true);
        chatLog.setText("AI: " + aiService.getGreeting() + "\n\n");
        chatLog.setStyle("-fx-control-inner-background: #000000; -fx-text-fill: #00ff00; -fx-font-family: 'Consolas';");
        chatLog.setPrefHeight(400);

        TextField chatInput = new TextField();
        chatInput.setPromptText("Enter command/query...");
        chatInput.setStyle("-fx-background-color: #111; -fx-text-fill: white; -fx-border-color: #555;");

        Button sendButton = new Button("SEND");
        sendButton.setOnAction(e -> {
            String msg = chatInput.getText();
            if (!msg.isEmpty()) {
                chatLog.appendText("USER: " + msg + "\n");
                chatInput.clear();
                chatLog.appendText("AI: Processing query '" + msg + "'... [Standby]\n\n");
            }
        });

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
                Image image = new Image(file.toURI().toString());
                imageView.setImage(image);
                imageView.setFitWidth(300);
                imageView.setPreserveRatio(true);

                // Run Analysis
                try {
                    // Use Stubbed Analyzer
                    ImageAnalyzer.SimpleScalar skinTone = ImageAnalyzer.analyze(file.getAbsolutePath());
                    String gender = GenderDetector.detectGender(file);
                    String shape = BodyShapeAnalyzer.analyzeShape(file);

                    // Add Overlay
                    javafx.application.Platform.runLater(() -> {
                        TrackingOverlay.addTrackingUI(imageContainer, imageView.getBoundsInParent().getWidth(),
                                imageView.getBoundsInParent().getHeight());
                    });

                    String weather = (weatherBox.getValue() != null) ? weatherBox.getValue()
                            : WeatherService.getCurrentWeather();
                    String occasion = (occasionBox.getValue() != null) ? occasionBox.getValue() : "Casual";

                    String outfit = OutfitRecommender.recommend(gender, shape, skinTone, weather, occasion);

                    // Update AI Chat
                    chatLog.appendText("AI: Analysis Complete.\n");
                    chatLog.appendText("   > Gender: " + gender + "\n");
                    chatLog.appendText("   > Skin Tone: " + skinTone + "\n");
                    chatLog.appendText("   > Suggested Outfit: " + outfit + "\n\n");

                    // Trigger Async Deep Analysis
                    aiService.analyzeOutfitAsync(outfit, occasion).thenAccept(aiResponse -> {
                        javafx.application.Platform
                                .runLater(() -> chatLog.appendText("AI (Deep Scan): " + aiResponse + "\n\n"));
                    });

                    HistoryManager.saveHistory(file.getAbsolutePath(), gender, shape, outfit);
                } catch (Exception ex) {
                    chatLog.appendText("ERROR: Scan failed. " + ex.getMessage() + "\n");
                    ex.printStackTrace();
                }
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
        try {
            String apiKey = "22b24a6d5d15d87089c20ce9b1ebc0de";
            String location = "Akure,NG";
            String urlStr = "https://api.openweathermap.org/data/2.5/weather?q=" + location + "&appid=" + apiKey;
            URL url = new URL(urlStr);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");

            BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            String inputLine;
            StringBuilder content = new StringBuilder();
            while ((inputLine = in.readLine()) != null) {
                content.append(inputLine);
            }
            in.close();

            String json = content.toString().toLowerCase();
            if (json.contains("rain"))
                return "Rainy";
            if (json.contains("cloud"))
                return "Cloudy";
            if (json.contains("clear"))
                return "Sunny";
            return "Unknown";
        } catch (Exception e) {
            return "Weather unavailable";
        }
    }
}

class OutfitRecommender {
    public static String recommend(String gender, String shape, ImageAnalyzer.SimpleScalar skinTone, String weather,
            String occasion) {
        double r = skinTone.val[2];

        if (gender.equals("Female")) {
            if (occasion.equals("Party")) {
                return "Stylish sequin dress with heels";
            } else if (occasion.equals("Interview")) {
                return "Blazer with tailored pants";
            } else if (r > 150 && weather.equals("Sunny")) {
                return "Flowy floral dress with sandals";
            } else {
                return "Cardigan with jeans and boots";
            }
        } else {
            if (occasion.equals("Party")) {
                return "Dark jeans with a fitted shirt and loafers";
            } else if (occasion.equals("Interview")) {
                return "Button-down shirt with blazer and dress pants";
            } else if (shape.equals("Slim")) {
                return "Slim-fit shirt with chinos";
            } else {
                return "Relaxed-fit t-shirt and joggers";
            }
        }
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
