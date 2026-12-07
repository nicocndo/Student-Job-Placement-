package placement;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ModelEvaluatorTest {
    private static final double DELTA = 1e-9;
    private final ModelEvaluator evaluator = new ModelEvaluator();
    private final PlacementModel model = new TestData.CgpaModel(true); // Placed if CGPA > 5.0

    /** TP=2, FN=1, FP=1, TN=2 with the CgpaModel. */
    private Dataset mixedTestData() {
        return new Dataset(List.of(
                new StudentProfile(9.0, 1, 1, 80, 4, true),    // TP
                new StudentProfile(8.0, 1, 1, 80, 4, true),    // TP
                new StudentProfile(4.0, 1, 1, 80, 4, true),    // FN
                new StudentProfile(7.0, 1, 1, 80, 4, false),   // FP
                new StudentProfile(3.0, 1, 1, 80, 4, false),   // TN
                new StudentProfile(2.0, 1, 1, 80, 4, false))); // TN
    }

    @Test
    void evaluateBuildsConfusionMatrix() {
        evaluator.evaluate(model, mixedTestData());
        int[][] m = evaluator.getConfusionMatrix();

        assertEquals(2, m[PlacementModel.NOT_PLACED][PlacementModel.NOT_PLACED]); // TN
        assertEquals(1, m[PlacementModel.NOT_PLACED][PlacementModel.PLACED]);     // FP
        assertEquals(1, m[PlacementModel.PLACED][PlacementModel.NOT_PLACED]);     // FN
        assertEquals(2, m[PlacementModel.PLACED][PlacementModel.PLACED]);         // TP
    }

    @Test
    void getAccuracyPrecisionRecallF1() {
        evaluator.evaluate(model, mixedTestData());

        assertEquals(4.0 / 6.0, evaluator.getAccuracy(), DELTA);
        assertEquals(2.0 / 3.0, evaluator.getPrecision(), DELTA);
        assertEquals(2.0 / 3.0, evaluator.getRecall(), DELTA);
        assertEquals(2.0 / 3.0, evaluator.getF1Score(), DELTA);
    }

    @Test
    void precisionAndRecallDiffer() {
        // TN=1, FP=0, FN=2, TP=1  -> precision 1.0, recall 1/3
        Dataset data = new Dataset(List.of(
                new StudentProfile(9.0, 1, 1, 80, 4, true),
                new StudentProfile(4.0, 1, 1, 80, 4, true),
                new StudentProfile(3.0, 1, 1, 80, 4, true),
                new StudentProfile(2.0, 1, 1, 80, 4, false)));

        evaluator.evaluate(model, data);

        assertEquals(0.5, evaluator.getAccuracy(), DELTA);
        assertEquals(1.0, evaluator.getPrecision(), DELTA);
        assertEquals(1.0 / 3.0, evaluator.getRecall(), DELTA);
        assertEquals(0.5, evaluator.getF1Score(), DELTA); // 2 * 1 * (1/3) / (4/3)
    }

    @Test
    void evaluateReturnsTrainingResultWithSameMetrics() {
        TrainingResult result = evaluator.evaluate(model, mixedTestData());

        assertSame(model, result.getModel());
        assertEquals(6, result.getTestSize());
        assertEquals(evaluator.getAccuracy(), result.getAccuracy(), DELTA);
        assertEquals(evaluator.getF1Score(), result.getF1Score(), DELTA);
    }

    @Test
    void emptyTestDataGivesZeros() {
        evaluator.evaluate(model, new Dataset());

        assertEquals(0.0, evaluator.getAccuracy(), DELTA);
        assertEquals(0.0, evaluator.getPrecision(), DELTA);
        assertEquals(0.0, evaluator.getRecall(), DELTA);
        assertEquals(0.0, evaluator.getF1Score(), DELTA);
    }

    @Test
    void noPlacedPredictionsGivesZeroPrecision() {
        Dataset lowCgpa = new Dataset(List.of(
                new StudentProfile(3.0, 1, 1, 80, 4, true),
                new StudentProfile(2.0, 1, 1, 80, 4, false)));

        evaluator.evaluate(model, lowCgpa);

        assertEquals(0.0, evaluator.getPrecision(), DELTA);
        assertEquals(0.0, evaluator.getRecall(), DELTA);
        assertEquals(0.5, evaluator.getAccuracy(), DELTA);
    }
}
