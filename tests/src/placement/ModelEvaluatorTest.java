package placement;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** UT-06 - ModelEvaluator::evaluate(). The fake model predicts Placed when GPA >= 3.0. */
class ModelEvaluatorTest {
    private static final double DELTA = 1e-4;
    private final ModelEvaluator evaluator = new ModelEvaluator();
    private final PlacementModel model = new TestData.GpaThresholdModel(3.0);

    @Test
    void computesAccuracyPrecisionAndRecall() {
        // TP = 4, TN = 4, FP = 1, FN = 1
        Dataset test = records(new double[]{3.2, 3.3, 3.4, 3.5}, new double[]{2.7},   // actually Placed
                               new double[]{2.6, 2.7, 2.8, 2.9}, new double[]{3.1});  // actually NotPlaced

        TrainingResult report = evaluator.evaluate(model, test);

        assertEquals(0.80, report.getAccuracy(), DELTA);   // (4 + 4) / 10
        assertEquals(0.80, report.getPrecision(), DELTA);  // 4 / (4 + 1)
        assertEquals(0.80, report.getRecall(), DELTA);     // 4 / (4 + 1)
    }

    @Test
    void tenOfTenCorrect() {
        Dataset test = records(new double[]{3.2, 3.3, 3.4, 3.5, 3.6}, new double[]{},
                               new double[]{2.6, 2.7, 2.8, 2.9, 2.95}, new double[]{});
        assertEquals(1.00, evaluator.evaluate(model, test).getAccuracy(), DELTA);
    }

    @Test
    void zeroOfTenCorrect() {
        Dataset test = records(new double[]{}, new double[]{2.6, 2.7, 2.8, 2.9, 2.95},
                               new double[]{}, new double[]{3.2, 3.3, 3.4, 3.5, 3.6});
        assertEquals(0.00, evaluator.evaluate(model, test).getAccuracy(), DELTA);
    }

    @Test
    void noPredictedPlacedGivesPrecisionZero() {
        // Every GPA is below 3.0, so TP + FP = 0
        Dataset test = records(new double[]{}, new double[]{2.7, 2.8}, new double[]{2.6, 2.9}, new double[]{});
        assertEquals(0.0, evaluator.evaluate(model, test).getPrecision(), DELTA);
    }

    @Test
    void emptyTestSetIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> evaluator.evaluate(model, new Dataset()));
    }

    /** Builds records from GPAs: placed students the model gets right / wrong, then not-placed right / wrong. */
    private static Dataset records(double[] placedRight, double[] placedWrong, double[] notPlacedRight, double[] notPlacedWrong) {
        List<StudentProfile> list = new ArrayList<>();
        for (double[] group : new double[][]{placedRight, placedWrong}) {
            for (double gpa : group) list.add(new StudentProfile("", gpa, 1, 1, 1, 4.0, true, true, true));
        }
        for (double[] group : new double[][]{notPlacedRight, notPlacedWrong}) {
            for (double gpa : group) list.add(new StudentProfile("", gpa, 1, 1, 1, 4.0, true, true, false));
        }
        return new Dataset(list);
    }
}
