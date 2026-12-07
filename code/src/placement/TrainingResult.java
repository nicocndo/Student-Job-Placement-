package placement;

/** Trained model, its preprocessing settings, and its evaluation on the test set. */
public class TrainingResult {
    private final PlacementModel model;
    private final int[][] confusionMatrix;
    private final double accuracy;
    private final double precision;
    private final double recall;
    private final double f1Score;
    private final int testSize;
    private int trainingSize;
    private PreprocessingConfig preprocessingConfig = new PreprocessingConfig();

    public TrainingResult(PlacementModel model, int[][] confusionMatrix, double accuracy,
                          double precision, double recall, double f1Score, int testSize) {
        this.model = model;
        this.confusionMatrix = confusionMatrix;
        this.accuracy = accuracy;
        this.precision = precision;
        this.recall = recall;
        this.f1Score = f1Score;
        this.testSize = testSize;
    }

    public PlacementModel getModel() { return model; }
    public int[][] getConfusionMatrix() { return confusionMatrix; }
    public double getAccuracy() { return accuracy; }
    public double getPrecision() { return precision; }
    public double getRecall() { return recall; }
    public double getF1Score() { return f1Score; }
    public int getTestSize() { return testSize; }
    public int getTrainingSize() { return trainingSize; }
    public PreprocessingConfig getPreprocessingConfig() { return preprocessingConfig; }

    public void setTrainingSize(int trainingSize) { this.trainingSize = trainingSize; }
    public void setPreprocessingConfig(PreprocessingConfig config) { this.preprocessingConfig = config; }

    public String getSummary() {
        int[][] m = confusionMatrix;
        return String.format(
                "Trained on %d records, tested on %d.%n"
                        + "Accuracy: %.1f%%   Precision: %.1f%%   Recall: %.1f%%   F1: %.1f%%%n"
                        + "Confusion matrix (rows = actual, columns = predicted):%n"
                        + "                 NotPlaced   Placed%n"
                        + "  NotPlaced      %8d   %6d%n"
                        + "  Placed         %8d   %6d",
                trainingSize, testSize, accuracy * 100, precision * 100, recall * 100, f1Score * 100,
                m[0][0], m[0][1], m[1][0], m[1][1]);
    }
}
