package placement;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** UT-07 - PlacementPredictionService::predict(). A fake model stands in for the saved model. */
class PlacementPredictionServiceTest {
    private static final double DELTA = 1e-4;
    private final StudentProfile profile9 = TestData.profile("9");

    @Test
    void predictsWithTheSavedModel() {
        TestData.ScriptedModel model = new TestData.ScriptedModel(0.35);
        PlacementPredictionService service = new PlacementPredictionService(model);

        PredictionResult result = service.predict(profile9);

        assertNotNull(result);
        assertEquals(PlacementModel.NOT_PLACED, result.getPredictedClass());
        assertEquals(0.35, result.getProbability(), DELTA);
        assertEquals(1, model.predictProbabilityCalls); // the model is called exactly once
    }

    @Test
    void probability050IsPlaced() {
        PredictionResult result = new PlacementPredictionService(new TestData.ScriptedModel(0.50)).predict(profile9);
        assertEquals(PlacementModel.PLACED, result.getPredictedClass());
    }

    @Test
    void probability049IsNotPlaced() {
        PredictionResult result = new PlacementPredictionService(new TestData.ScriptedModel(0.49)).predict(profile9);
        assertEquals(PlacementModel.NOT_PLACED, result.getPredictedClass());
    }

    @Test
    void noSavedModelIsRejected() {
        PlacementPredictionService service = new PlacementPredictionService(); // no model loaded
        assertThrows(ModelNotFoundException.class, () -> service.predict(profile9));
    }
}
