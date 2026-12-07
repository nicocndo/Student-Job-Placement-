package placement;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PlacementPredictionServiceTest {
    private static final double DELTA = 1e-9;

    @Test
    void predictReturnsProbabilityAndClass() {
        PlacementPredictionService service = new PlacementPredictionService(new TestData.CgpaModel(true));

        PredictionResult result = service.predict(new StudentProfile(8.0, 1, 2, 80, 4.5));

        assertEquals(0.8, result.getProbability(), DELTA);
        assertEquals(PlacementModel.PLACED, result.getPredictedClass());
        assertTrue(result.isPlaced());
        assertEquals("Placed", result.getLabel());
    }

    @Test
    void lowProbabilityIsNotPlaced() {
        PlacementPredictionService service = new PlacementPredictionService(new TestData.CgpaModel(true));

        PredictionResult result = service.predict(new StudentProfile(3.0, 0, 0, 50, 3.0));

        assertEquals(PlacementModel.NOT_PLACED, result.getPredictedClass());
        assertEquals("Not Placed", result.getLabel());
    }

    @Test
    void inputIsScaledWithTheModelsPreprocessingConfig() {
        DataPreprocessor preprocessor = new DataPreprocessor();
        preprocessor.fit(TestData.toyDataset()); // CGPA range 6.5 .. 8.9
        PlacementPredictionService service = new PlacementPredictionService();
        service.setModel(new TestData.CgpaModel(true), preprocessor.getConfiguration());

        // CgpaModel sees the scaled CGPA: (8.9 - 6.5) / 2.4 = 1.0 -> probability 0.1
        assertEquals(0.1, service.predictProbability(new StudentProfile(8.9, 1, 2, 80, 4.5)), DELTA);
    }

    @Test
    void worksWithRealRandomForest() {
        RandomForestModel model = new RandomForestModel(15, 5, 2, TestData.SEED);
        model.train(TestData.toyDataset());
        PlacementPredictionService service = new PlacementPredictionService(model);

        assertTrue(service.predict(TestData.strongStudent()).isPlaced());
        assertFalse(service.predict(TestData.weakStudent()).isPlaced());
    }

    @Test
    void noModelThrows() {
        PlacementPredictionService service = new PlacementPredictionService();
        assertFalse(service.isReady());
        assertThrows(IllegalStateException.class, () -> service.predict(TestData.strongStudent()));
    }

    @Test
    void untrainedModelThrows() {
        PlacementPredictionService service = new PlacementPredictionService(new TestData.CgpaModel(false));
        assertThrows(IllegalStateException.class, () -> service.predict(TestData.strongStudent()));
    }

    @Test
    void nullProfileThrows() {
        PlacementPredictionService service = new PlacementPredictionService(new TestData.CgpaModel(true));
        assertThrows(IllegalArgumentException.class, () -> service.predict(null));
    }
}
