package placement;

/** Result of predicting one student's placement. */
public class PredictionResult {
    private final int predictedClass;
    private final double probability;

    /**
     * @param predictedClass PlacementModel.PLACED (1) or PlacementModel.NOT_PLACED (0)
     */
    public PredictionResult(int predictedClass, double probability) {
        this.predictedClass = predictedClass;
        this.probability = probability;
    }

    public int getPredictedClass() { return predictedClass; }
    public double getProbability() { return probability; }

    public boolean isPlaced() {
        return predictedClass == PlacementModel.PLACED;
    }

    public String getLabel() {
        return isPlaced() ? "Placed" : "Not Placed";
    }
}
