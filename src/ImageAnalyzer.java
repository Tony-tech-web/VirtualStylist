/**
 * Scaled down Analyzer that doesn't require OpenCV (Stubbed).
 */
public class ImageAnalyzer {

    // Using a simple array/class to represent Scalar since opencv is missing
    public static class SimpleScalar {
        public double[] val;

        public SimpleScalar(double v0, double v1, double v2) {
            this.val = new double[] { v0, v1, v2 };
        }

        @Override
        public String toString() {
            return "[" + val[0] + ", " + val[1] + ", " + val[2] + "]";
        }
    }

    public static SimpleScalar analyze(String imagePath) {
        // Stub: Return a fixed "Skin Tone"
        System.out.println("Analyzing image (Stub): " + imagePath);
        return new SimpleScalar(120, 140, 200);
    }
}
