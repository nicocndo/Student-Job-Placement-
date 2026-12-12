package placement;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PlacementSimulationServiceTest {
    private static final double DELTA = 1e-9;
    private PlacementSimulationService service;
    private StudentProfile original;

    @BeforeEach
    void setUp() {
        // Fake model: probability = GPA / 4, so results are easy to check
        service = new PlacementSimulationService(new PlacementPredictionService(new TestData.GpaModel(true)));
        original = new StudentProfile("me", 2.8, 1, 2, 0, 4.0, false, false, false);
    }

    @Test
    void comparesOriginalAndEditedProfile() {
        StudentProfile edited = original.copy();
        edited.setAttribute(StudentProfile.GPA, 3.2);
        edited.setAttribute(StudentProfile.INTERNSHIPS, 2);

        SimulationResult result = service.simulateWhatIf(original, edited);

        assertEquals(0.7, result.getOriginalProbability(), DELTA);
        assertEquals(0.8, result.getModifiedProbability(), DELTA);
        assertEquals(0.1, result.getTotalDifference(), DELTA);
    }

    @Test
    void listsTheEffectOfEachChangeAlone() {
        StudentProfile edited = original.copy();
        edited.setAttribute(StudentProfile.GPA, 3.2);
        edited.setAttribute(StudentProfile.PLACEMENT_TRAINING, true);

        List<SimulationScenario> changes = service.simulateWhatIf(original, edited).getScenario();

        assertEquals(2, changes.size()); // only the two changed attributes
        assertEquals(StudentProfile.GPA, changes.get(0).getAttribute());
        assertEquals(3.2, (Double) changes.get(0).getSimulatedValue(), DELTA);
        assertEquals(0.8, changes.get(0).getPlacementProbability(), DELTA);
        assertEquals(0.1, changes.get(0).getDifference(), DELTA);
        assertEquals(StudentProfile.PLACEMENT_TRAINING, changes.get(1).getAttribute());
        assertEquals(1.0, (Double) changes.get(1).getSimulatedValue(), DELTA); // Yes = 1
        assertEquals(0.0, changes.get(1).getDifference(), DELTA); // GpaModel ignores interview prep
    }

    @Test
    void doesNotChangeEitherProfile() {
        StudentProfile edited = original.copy();
        edited.setAttribute(StudentProfile.GPA, 3.6);

        service.simulateWhatIf(original, edited);

        assertEquals(2.8, original.getGpa(), DELTA);
        assertEquals(3.6, edited.getGpa(), DELTA);
    }

    @Test
    void noEditsMeansNoChanges() {
        SimulationResult result = service.simulateWhatIf(original, original.copy());

        assertTrue(result.getScenario().isEmpty());
        assertEquals(0.0, result.getTotalDifference(), DELTA);
    }

    @Test
    void worksWithTrainedRandomForestWithoutRetraining() {
        RandomForestModel model = new RandomForestModel(15, 5, 2, TestData.SEED);
        model.train(TestData.toyDataset());
        PlacementSimulationService rfService = new PlacementSimulationService(new PlacementPredictionService(model));
        StudentProfile weak = TestData.weakStudent();
        StudentProfile improved = weak.copy();
        improved.setAttribute(StudentProfile.GPA, 3.52); // a GPA the toy model sees as "placed"
        double before = model.predictProbability(weak.toFeatureArray());

        SimulationResult result = rfService.simulateWhatIf(weak, improved);

        assertTrue(result.getModifiedProbability() > result.getOriginalProbability());
        assertEquals(before, model.predictProbability(weak.toFeatureArray()), DELTA); // model unchanged
    }

    @Test
    void rejectsMissingProfiles() {
        assertThrows(IllegalArgumentException.class, () -> service.simulateWhatIf(original, null));
        assertThrows(IllegalArgumentException.class, () -> service.simulateWhatIf(null, original));
    }

    @Test
    void withoutATrainedModelThrows() {
        PlacementSimulationService noModel = new PlacementSimulationService(new PlacementPredictionService());
        assertThrows(IllegalStateException.class, () -> noModel.simulateWhatIf(original, original.copy()));
    }
}
