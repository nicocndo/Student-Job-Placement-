package placement;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ModelTrainingServiceTest {
    private static final double DELTA = 1e-9;
    private ModelTrainingService service;

    @BeforeEach
    void setUp() {
        service = new ModelTrainingService();
        service.setParameters(15, 5, TestData.SEED);
    }

    @Test
    void trainsAndEvaluatesWith80By20Split() {
        TrainingResult result = service.trainModel(TestData.toyDataset());

        assertEquals(16, result.getTrainingSize());
        assertEquals(4, result.getTestSize());
        assertTrue(result.getModel().isTrained());
        assertSame(service.getModel(), result.getModel());

        int[][] m = result.getConfusionMatrix();
        assertEquals(4, m[0][0] + m[0][1] + m[1][0] + m[1][1]);
    }

    @Test
    void toyDataIsPredictedPerfectly() {
        // GPA separates the toy classes perfectly, so the test set is classified correctly
        TrainingResult result = service.trainModel(TestData.toyDataset());

        assertEquals(1.0, result.getAccuracy(), DELTA);
        assertEquals(1.0, result.getPrecision(), DELTA);
        assertEquals(1.0, result.getRecall(), DELTA);
        assertEquals(1.0, result.getF1Score(), DELTA);
    }

    @Test
    void resultContainsFittedPreprocessingConfig() {
        TrainingResult result = service.trainModel(TestData.toyDataset());

        assertTrue(result.getPreprocessingConfig().isFitted());
        assertTrue(result.getPreprocessingConfig().getScalers().containsKey(StudentProfile.GPA));
    }

    @Test
    void sameSeedGivesSameResult() {
        TrainingResult a = service.trainModel(TestData.toyDataset());
        TrainingResult b = service.trainModel(TestData.toyDataset());

        assertEquals(a.getAccuracy(), b.getAccuracy(), DELTA);
        for (StudentProfile p : TestData.toyDataset().getRecords()) {
            double[] f = p.toFeatureArray();
            assertEquals(a.getModel().predictProbability(f), b.getModel().predictProbability(f), DELTA);
        }
    }

    @Test
    void invalidRecordsAreRemovedBeforeTraining() {
        Dataset data = TestData.toyDataset();
        data.add(new StudentProfile(4.8, 1, 1, 4.0, true));   // GPA > 4.0
        data.add(new StudentProfile(3.2, 1, 1, 7.0, false)); // soft skills > 5
        data.add(new StudentProfile(3.2, -1, 1, 4.0, false)); // negative internships

        TrainingResult result = service.trainModel(data);

        assertEquals(20, result.getTrainingSize() + result.getTestSize());
    }

    @Test
    void tooLittleDataThrows() {
        Dataset one = new Dataset(TestData.toyDataset().getRecords().subList(0, 1));
        assertThrows(IllegalArgumentException.class, () -> service.trainModel(one));
    }
}
