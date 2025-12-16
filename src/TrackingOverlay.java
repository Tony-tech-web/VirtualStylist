import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;

/**
 * Creates visual overlays to simulate AI tracking/scanning.
 */
public class TrackingOverlay {

    public static void addTrackingUI(Pane imageContainer, double width, double height) {
        // Clear previous overlays (retain the image view which should be at index 0)
        if (imageContainer.getChildren().size() > 1) {
            imageContainer.getChildren().remove(1, imageContainer.getChildren().size());
        }

        Color neonColor = Color.CYAN;
        Color alertColor = Color.MAGENTA;

        // 1. Face Tracking Box (Simulated center)
        double boxSize = 100;
        double centerX = width / 2;
        double centerY = height / 3;

        Rectangle faceRect = new Rectangle(centerX - boxSize / 2, centerY - boxSize / 2, boxSize, boxSize);
        faceRect.setFill(null);
        faceRect.setStroke(neonColor);
        faceRect.setStrokeWidth(2);
        faceRect.getStrokeDashArray().addAll(10d, 5d); // Dashed

        // 2. Corner Brackets
        double bracketLen = 20;
        Line l1 = new Line(10, 10, 10 + bracketLen, 10);
        l1.setStroke(alertColor);
        l1.setStrokeWidth(3);
        Line l2 = new Line(10, 10, 10, 10 + bracketLen);
        l2.setStroke(alertColor);
        l2.setStrokeWidth(3);

        // 3. Scanning Line Animation (Static for now, but implies motion)
        Line scanLine = new Line(0, centerY, width, centerY);
        scanLine.setStroke(Color.rgb(0, 255, 255, 0.5));
        scanLine.setStrokeWidth(1);

        // 4. Data Text
        Text dataText = new Text(15, height - 15, "AI_Model: ONLINE | Face_Detect: TRUE | Confidence: 98%");
        dataText.setFill(neonColor);
        dataText.setStyle("-fx-font-family: 'Consolas'; -fx-font-size: 10px;");

        // Add circle points (keypoints)
        Circle p1 = new Circle(centerX - 20, centerY - 10, 3, neonColor);
        Circle p2 = new Circle(centerX + 20, centerY - 10, 3, neonColor);

        // Add everything to pane
        imageContainer.getChildren().addAll(faceRect, l1, l2, scanLine, dataText, p1, p2);
    }
}
