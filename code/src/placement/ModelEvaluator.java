package placement;

/**
 * Measures model quality on a test set. After evaluate(), the metrics can be read
 * with the getters.
 * <p>
 * Confusion matrix layout: matrix[actual][predicted], index 0 = NotPlaced, 1 = Placed.
 * <pre>
 *                 predicted NotPlaced   predicted Placed
 * actual NotPlaced      TN [0][0]          FP [0][1]
 * actual Placed         FN [1][0]          TP [1][1]
 * </pre>
 */
public class ModelEvaluator {
    private static final int NOT_PLACED = PlacementModel.NOT_PLACED;
    private static final int PLACED = PlacementModel.PLACED;

    private double accuracy;
    private double precision;
    private double recall;
    private double f1Score;
    private int[][] confusionMatrix = new int[2][2];

    /**
     * Predicts every test record and computes the confusion matrix and the metrics.
     * The test data must already be preprocessed the same way as the training data.
     */
    public TrainingResult evaluate(PlacementModel model, Dataset testData) {
        if (testData == null || testData.isEmpty()) {
            throw new IllegalArgumentException("The test set is empty, so the model cannot be evaluated.");
        }
        int[][] m = new int[2][2];
        for (StudentProfile p : testData.getRecords()) {
            int actual = p.isPlaced() ? PLACED : NOT_PLACED;
            int predicted = model.predictClass(p.toFeatureArray());
            m[actual][predicted]++;
        }
        confusionMatrix = m;

        int tn = m[NOT_PLACED][NOT_PLACED];
        int fp = m[NOT_PLACED][PLACED];
        int fn = m[PLACED][NOT_PLACED];
        int tp = m[PLACED][PLACED];
        int total = tn + fp + fn + tp;

        accuracy = (double) (tp + tn) / total;                          // (TP + TN) / total
        precision = tp + fp == 0 ? 0.0 : (double) tp / (tp + fp);       // TP / (TP + FP)
        recall = tp + fn == 0 ? 0.0 : (double) tp / (tp + fn);          // TP / (TP + FN)
        f1Score = precision + recall == 0 ? 0.0 : 2 * precision * recall / (precision + recall);

        return new TrainingResult(model, m, accuracy, precision, recall, f1Score, testData.size());
    }

    public double getAccuracy() { return accuracy; }
    public double getPrecision() { return precision; }
    public double getRecall() { return recall; }
    public double getF1Score() { return f1Score; }
    public int[][] getConfusionMatrix() { return confusionMatrix; }
}
