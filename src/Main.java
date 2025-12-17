import javafx.application.Application;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.scene.Scene;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javafx.scene.control.*;
import javafx.geometry.Pos;
import javafx.geometry.Insets;
import javafx.animation.TranslateTransition;
import javafx.util.Duration;
import javafx.scene.shape.Rectangle;
import javafx.scene.input.TransferMode;

import java.io.*;
import java.net.*;
import java.util.List;

public class Main extends Application {
    private ImageView imageView = new ImageView();
    private File currentImageFile = null;
    private AIAssistantService aiService = new AIAssistantService();
    private TextArea chatLog = new TextArea();

    // Wrapper: Holds the Frame + Button. Has padding so Button "fits" in layout
    // while looking "outside".
    private StackPane imageWrapper = new StackPane();
    private StackPane imageContainer = new StackPane();

    private Button removeButton = new Button("✕");
    private Label placeholder = new Label("Upload or Drag Photo");

    private AudioRecorder recorder = new AudioRecorder();
    private boolean isRecording = false;
    private boolean isChatOpen = false;

    private VBox chatDrawer;
    private TranslateTransition slideAnimation;
    private Button toggleChatBtn; // Added Field

    @Override
    public void start(Stage stage) {

        Label titleLabel = new Label("Virtual Stylist");
        titleLabel.getStyleClass().add("header-label");

        // --- Image Area Setup ---
        imageView.setPreserveRatio(true);
        imageView.setSmooth(true);

        imageContainer.getStyleClass().add("image-view-container");
        imageContainer.setAlignment(Pos.CENTER);

        // Drag and Drop Logic
        imageContainer.setOnDragOver(event -> {
            if (event.getDragboard().hasFiles()) {
                event.acceptTransferModes(TransferMode.COPY_OR_MOVE);
            }
            event.consume();
        });

        imageContainer.setOnDragDropped(event -> {
            var db = event.getDragboard();
            boolean success = false;
            if (db.hasFiles()) {
                File file = db.getFiles().get(0);
                // Check if image
                String name = file.getName().toLowerCase();
                if (name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg")) {
                    currentImageFile = file;
                    imageView.setImage(new Image(file.toURI().toString()));
                    updateImageState();
                    success = true;
                }
            }
            event.setDropCompleted(success);
            event.consume();
        });

        placeholder.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 16px; -fx-font-weight: bold;");

        // Stylish Outside Button
        removeButton.getStyleClass().add("remove-button");
        removeButton.setVisible(false);
        removeButton.setOnAction(e -> removeImage());

        // Wrapper Padding allows the button to sit "outside" the visible container
        // without clipping
        imageWrapper.setPadding(new Insets(20));

        updateImageState();

        // --- Settings Card ---
        ComboBox<String> p1 = new ComboBox<>();
        p1.setPromptText("Occasion");
        p1.setMaxWidth(Double.MAX_VALUE);
        p1.getItems().addAll("Gala", "Business", "Casual", "Date", "Club");

        ComboBox<String> p2 = new ComboBox<>();
        p2.setPromptText("Style");
        p2.setMaxWidth(Double.MAX_VALUE);
        p2.getItems().addAll("Minimalist", "Avant-Garde", "Classic", "Bohemian", "Tech");

        ComboBox<String> p3 = new ComboBox<>();
        p3.setPromptText("Fit");
        p3.setMaxWidth(Double.MAX_VALUE);
        p3.getItems().addAll("Structured", "Fluid", "Fitted", "Oversized");

        ComboBox<String> p4 = new ComboBox<>();
        p4.setPromptText("Palette");
        p4.setMaxWidth(Double.MAX_VALUE);
        p4.getItems().addAll("Monochrome", "Pastel", "Earth", "Cyber", "Void");

        ComboBox<String> p5 = new ComboBox<>();
        p5.setPromptText("Vibe");
        p5.setMaxWidth(Double.MAX_VALUE);
        p5.getItems().addAll("Comfortable", "Bold", "Elegant");

        VBox settingsBox = new VBox(20, p1, p2, p3, p4, p5);
        settingsBox.setAlignment(Pos.CENTER);
        settingsBox.setPadding(new Insets(30));
        settingsBox.getStyleClass().add("settings-card");
        settingsBox.setMaxWidth(300);

        HBox centralLayout = new HBox(30, imageWrapper, settingsBox);
        centralLayout.setAlignment(Pos.CENTER);
        centralLayout.setPadding(new Insets(10));

        // --- Action Buttons ---
        Button uploadButton = new Button("Upload");
        Button generateButton = new Button("Analyze Look");
        generateButton.getStyleClass().add("button-primary");
        Button historyButton = new Button("History");

        HBox actionBar = new HBox(0, uploadButton, generateButton, historyButton);
        actionBar.setSpacing(20);
        actionBar.setAlignment(Pos.CENTER);
        actionBar.setPadding(new Insets(20));

        VBox centerArea = new VBox(25, titleLabel, centralLayout, actionBar);
        centerArea.setAlignment(Pos.CENTER);
        centerArea.setPadding(new Insets(50, 0, 80, 0)); // Top padding 50 (Title), Bottom 80 (Buttons)

        // --- Chat Drawer ---
        chatDrawer = new VBox(20);
        chatDrawer.getStyleClass().add("chat-area");
        chatDrawer.setPadding(new Insets(30));
        chatDrawer.setPrefWidth(400);
        chatDrawer.setMaxWidth(400);

        Label chatTitle = new Label("Assistant");
        chatTitle.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: white;");

        // Removed internal close button in favor of unified floating toggle
        HBox chatHeader = new HBox(chatTitle);
        chatHeader.setAlignment(Pos.CENTER_LEFT);

        chatLog.setEditable(false);
        chatLog.setWrapText(true);
        chatLog.setText("Assistant: Welcome.\n\n");
        chatLog.setStyle(
                "-fx-control-inner-background: rgba(15,23,42,0.5); -fx-background-color: transparent; -fx-text-fill: #e2e8f0; -fx-font-family: 'Segoe UI'; -fx-font-size: 14px;");
        chatLog.setPrefHeight(600);

        TextField chatInput = new TextField();
        chatInput.setPromptText("Ask...");

        Button micButton = new Button("🎙");
        micButton.setTooltip(new Tooltip("Voice Input")); // Added Tag
        micButton.setStyle("-fx-font-size: 16px; -fx-padding: 8 15;");
        micButton.setOnAction(e -> {
            if (!isRecording) {
                isRecording = true;
                micButton.setStyle("-fx-background-color: #ef4444; -fx-text-fill: white;");
                recorder.startRecording();
            } else {
                isRecording = false;
                micButton.setStyle("");
                File audio = recorder.stopRecording();
                chatLog.appendText("... Listening ...\n");
                aiService.processAudioInput(audio).thenAccept(response -> {
                    javafx.application.Platform.runLater(() -> {
                        chatLog.appendText("Assistant: " + response + "\n\n");
                        // Temporarily using Windows TTS (ElevenLabs account flagged)
                        TextToSpeech.speak(response);
                        openChat();
                    });
                });
            }
        });

        Button sendButton = new Button("➤");
        sendButton.setTooltip(new Tooltip("Send Message")); // Added Tag
        sendButton.getStyleClass().add("button");
        sendButton.setStyle("-fx-padding: 8 15; -fx-font-size: 14px; -fx-background-radius: 10;");
        sendButton.setOnAction(e -> handleChatInput(chatInput));

        chatInput.setOnAction(e -> handleChatInput(chatInput));

        HBox chatControls = new HBox(10, chatInput, sendButton, micButton);
        chatInput.prefWidthProperty().bind(chatControls.widthProperty().subtract(110)); // Adjusted for extra button

        chatDrawer.getChildren().addAll(chatHeader, chatLog, chatControls);
        chatDrawer.setTranslateX(450);
        slideAnimation = new TranslateTransition(Duration.millis(350), chatDrawer);

        // --- Root ---
        StackPane root = new StackPane();
        root.getChildren().add(centerArea);
        root.getChildren().add(chatDrawer);
        StackPane.setAlignment(chatDrawer, Pos.CENTER_RIGHT);

        toggleChatBtn = new Button("💬");
        toggleChatBtn.getStyleClass().add("launcher-button");
        toggleChatBtn.setOnAction(e -> toggleChat());

        root.getChildren().add(toggleChatBtn);
        StackPane.setAlignment(toggleChatBtn, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(toggleChatBtn, new Insets(0, 30, 100, 0)); // Moved up (Bottom 100)

        // Logic
        uploadButton.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            File f = fc.showOpenDialog(stage);
            if (f != null) {
                currentImageFile = f;
                imageView.setImage(new Image(f.toURI().toString()));
                updateImageState();
            }
        });

        generateButton.setOnAction(e -> {
            if (currentImageFile != null) {
                String sp1 = (p1.getValue() != null) ? p1.getValue() : "General";
                String sp2 = (p2.getValue() != null) ? p2.getValue() : "Modern";
                String sp3 = (p3.getValue() != null) ? p3.getValue() : "Standard";
                String sp4 = (p4.getValue() != null) ? p4.getValue() : "Neutral";
                String sp5 = (p5.getValue() != null) ? p5.getValue() : "Comfortable";

                openChat();
                chatLog.appendText("\nSystem: Analyzing...\n");

                aiService.analyzeOutfitReal(currentImageFile, sp1, sp2, sp3, sp4, sp5).thenAccept(response -> {
                    javafx.application.Platform.runLater(() -> {
                        chatLog.appendText("Assistant: " + response + "\n\n");
                        // Use ElevenLabs with Rachel voice (calm, warm)
                        ElevenLabsTTS.speak(response, "21m00Tcm4TlvDq8ikWAM");
                        HistoryManager.saveHistory(currentImageFile.getAbsolutePath(), sp1 + "/" + sp2, response);
                    });
                });
            } else {
                new Alert(Alert.AlertType.INFORMATION, "Please upload a photo.").show();
            }
        });

        historyButton.setOnAction(e -> ShowHistory());

        Scene scene = new Scene(root, 1000, 700); // Safer default size
        URL cssUrl = getClass().getResource("/resources/css/style.css");
        if (cssUrl != null)
            scene.getStylesheets().add(cssUrl.toExternalForm());

        stage.setTitle("Virtual Stylist");
        stage.setScene(scene);
        stage.setMaximized(true); // AUTO-MAXIMIZE to fit any screen
        stage.show();
    }

    private void handleChatInput(TextField chatInput) {
        String msg = chatInput.getText();
        if (!msg.isEmpty()) {
            chatLog.appendText("You: " + msg + "\n");
            chatInput.clear();
            System.out.println("Processing Query: " + msg); // Debug
            aiService.answerGeneralQuery(msg).thenAccept(response -> {
                javafx.application.Platform.runLater(() -> {
                    chatLog.appendText("Assistant: " + response + "\n\n");
                    // Temporarily using Windows TTS (ElevenLabs account flagged)
                    TextToSpeech.speak(response);
                    openChat();
                });
            }).exceptionally(ex -> {
                ex.printStackTrace();
                return null;
            });
        }
    }

    private void updateImageState() {
        imageContainer.getChildren().clear();
        imageWrapper.getChildren().clear();

        if (currentImageFile == null) {
            // Placeholder
            imageContainer.setMinWidth(360);
            imageContainer.setMinHeight(460);
            imageContainer.setMaxWidth(360);
            imageContainer.setMaxHeight(460);
            imageContainer.getChildren().add(placeholder);
            imageWrapper.getChildren().add(imageContainer);
            removeButton.setVisible(false);
        } else {
            // Dynamic Size
            imageContainer.setMinWidth(Region.USE_COMPUTED_SIZE);
            imageContainer.setMinHeight(Region.USE_COMPUTED_SIZE);
            imageContainer.setMaxWidth(Region.USE_COMPUTED_SIZE);
            imageContainer.setMaxHeight(Region.USE_COMPUTED_SIZE);

            Image img = imageView.getImage();
            if (img != null) {
                double ratio = img.getWidth() / img.getHeight();
                if (ratio > 1) {
                    imageView.setFitWidth(400);
                    imageView.setFitHeight(400 / ratio);
                } else {
                    imageView.setFitHeight(500);
                    imageView.setFitWidth(500 * ratio);
                }
            }
            Rectangle clip = new Rectangle();
            clip.setArcWidth(25);
            clip.setArcHeight(25);
            clip.widthProperty().bind(imageView.fitWidthProperty());
            clip.heightProperty().bind(imageView.fitHeightProperty());
            imageView.setClip(clip);

            imageContainer.getChildren().add(imageView);

            // Add container AND button to Wrapper
            imageWrapper.getChildren().add(imageContainer);
            imageWrapper.getChildren().add(removeButton);

            removeButton.setVisible(true);
            StackPane.setAlignment(removeButton, Pos.TOP_RIGHT);
            // No translation needed if padding handles spacing.
            // Wrapper Padding is 20. Container is centered. Button is Top Right.
            // Button will naturally sit in the drag "corner" of the padding area.
            // Let's negate margin slightly to make it overlap the corner if needed, or
            // translate a bit.
            removeButton.setTranslateX(10);
            removeButton.setTranslateY(-10);
            // Z-order: Button added last, so on top.
        }
    }

    private void removeImage() {
        currentImageFile = null;
        imageView.setImage(null);
        updateImageState();
    }

    // ... History ...
    private void ShowHistory() {
        try {
            File historyFile = new File("history.txt");
            VBox content = new VBox(20);
            content.setPadding(new Insets(40));
            content.setStyle("-fx-background-color: #0f172a;");
            // ... same ...
            Label hTitle = new Label("History");
            hTitle.getStyleClass().add("header-label");
            content.getChildren().add(hTitle);
            if (historyFile.exists()) {
                java.util.List<String> lines = java.nio.file.Files.readAllLines(historyFile.toPath());
                java.util.List<String> block = new java.util.ArrayList<>();
                for (String line : lines) {
                    if (line.equals("---")) {
                        if (!block.isEmpty()) {
                            content.getChildren().add(createHistoryEntry(block));
                            block.clear();
                        }
                    } else {
                        block.add(line);
                    }
                }
                if (!block.isEmpty())
                    content.getChildren().add(createHistoryEntry(block));
            } else {
                content.getChildren().add(new Label("No records."));
            }
            ScrollPane sp = new ScrollPane(content);
            sp.setFitToWidth(true);
            sp.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
            Stage hStage = new Stage();
            hStage.setTitle("History");
            Scene hScene = new Scene(sp, 450, 600); // Reduced size
            URL cssUrl = getClass().getResource("/resources/css/style.css");
            if (cssUrl != null)
                hScene.getStylesheets().add(cssUrl.toExternalForm());
            hStage.setScene(hScene);
            hStage.show();
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    private HBox createHistoryEntry(java.util.List<String> block) {
        // ... (standard logic)
        String imagePath = "";
        StringBuilder infoText = new StringBuilder();
        for (String line : block) {
            if (line.startsWith("ImagePath: "))
                imagePath = line.substring("ImagePath: ".length()).trim(); // Trim added
            else
                infoText.append(line).append("\n");
        }
        ImageView imgView = new ImageView();
        try {
            if (!imagePath.isEmpty()) {
                File imgFile = new File(imagePath);
                if (imgFile.exists()) {
                    Image img = new Image(imgFile.toURI().toString(), 100, 100, true, true);
                    imgView.setImage(img);
                } else {
                    System.out.println("History Image Missing: " + imagePath);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        Label infoLabel = new Label(infoText.toString());
        infoLabel.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 13px;");
        infoLabel.setWrapText(true);
        infoLabel.setMaxWidth(220); // Reduced Text Width too
        HBox hbox = new HBox(20, imgView, infoLabel);
        hbox.setStyle("-fx-background-color: rgba(30,41,59,0.5); -fx-background-radius: 10; -fx-padding: 15;");
        return hbox;
    }

    private void toggleChat() {
        if (isChatOpen) {
            slideAnimation.setToX(450);
            isChatOpen = false;
            toggleChatBtn.setText("💬");
            toggleChatBtn.setTooltip(new Tooltip("Open Assistant"));
            toggleChatBtn.setStyle(""); // Reset style to default launcher
        } else {
            slideAnimation.setToX(0); // Open
            isChatOpen = true;
            toggleChatBtn.setText("✕"); // Compact Icon instead of Text
            toggleChatBtn.setTooltip(new Tooltip("Close Assistant"));
            // Reduce size for Close state
            toggleChatBtn
                    .setStyle("-fx-font-size: 14px; -fx-padding: 5 10; -fx-min-width: 30px; -fx-min-height: 30px;");
        }
        slideAnimation.play();
    }

    private void openChat() {
        if (!isChatOpen) {
            slideAnimation.setToX(0);
            slideAnimation.play();
            isChatOpen = true;
            toggleChatBtn.setText("Close");
            toggleChatBtn.setTooltip(new Tooltip("Close Assistant"));
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}

// RESTORED HistoryManager
class HistoryManager {
    private static final File historyFile = new File("history.txt");

    public static void saveHistory(String filepath, String tags, String advice) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(historyFile, true))) {
            writer.write("ImagePath: " + filepath);
            writer.newLine();
            writer.write("Tags: " + tags);
            writer.newLine();
            writer.write("Advice: " + advice.replace("\n", " ").substring(0, Math.min(100, advice.length())) + "...");
            writer.newLine();
            writer.write("---");
            writer.newLine();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
