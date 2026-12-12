package placement;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * UT-10 - PlacementSimulationService::simulate() (uses generateAlternativeValues(),
 * createTemporaryProfile() and calculateDifference()). A fake model stands in for the trained one.
 */
class PlacementSimulationServiceTest {
    private static final double DELTA = 1e-4;

    @Test
    void triesTheAlternativeInternshipValues() {
        // original 0.55, then internships 1 -> 0.65, internships 2 -> 0.72
        TestData.ScriptedModel model = new TestData.ScriptedModel(0.55, 0.65, 0.72);
        PlacementSimulationService service = new PlacementSimulationService(new PlacementPredictionService(model));
        StudentProfile original = TestData.profile("23"); // internships = 0

        SimulationResult result = service.simulate(original, StudentProfile.INTERNSHIPS, List.of(0, 1, 2));

        assertEquals(2, result.getScenarios().size()); // the current value 0 is excluded
        assertEquals(1, result.getScenarios().get(0).getSimulatedValue());
        assertEquals(0.10, result.getScenarios().get(0).getDifference(), DELTA);
        assertEquals(2, result.getScenarios().get(1).getSimulatedValue());
        assertEquals(0.17, result.getScenarios().get(1).getDifference(), DELTA);
        assertEquals(0, original.getInternships());     // the original profile is unchanged
        assertEquals(3, model.predictProbabilityCalls); // original + 2 scenarios
        assertEquals(0, model.trainCalls);              // never retrained
    }

    @Test
    void temporaryProfileChangesOnlyTheSelectedAttribute() {
        PlacementSimulationService service = new PlacementSimulationService(new PlacementPredictionService());
        StudentProfile original = TestData.profile("23");

        StudentProfile temporary = service.createTemporaryProfile(original, StudentProfile.INTERNSHIPS, 1);

        for (String attribute : StudentProfile.FEATURE_NAMES) {
            double expected = attribute.equals(StudentProfile.INTERNSHIPS) ? 1 : original.getFeature(attribute);
            assertEquals(expected, temporary.getFeature(attribute), DELTA, attribute);
        }
        assertEquals(0, original.getInternships());
    }

    @Test
    void maximumInternshipsGivesAlternatives0And1() {
        PlacementSimulationService service = new PlacementSimulationService(new PlacementPredictionService());
        assertEquals(List.of(0, 1), service.generateAlternativeValues(StudentProfile.INTERNSHIPS, 2, List.of(0, 1, 2)));
    }

    @Test
    void outOfRangePredefinedValueIsRejected() {
        PlacementSimulationService service = new PlacementSimulationService(new PlacementPredictionService());
        assertThrows(IllegalArgumentException.class,
                () -> service.generateAlternativeValues(StudentProfile.INTERNSHIPS, 0, List.of(1, 3)));
        assertThrows(IllegalArgumentException.class,
                () -> service.generateAlternativeValues(StudentProfile.INTERNSHIPS, 0, List.of(-1, 1)));
    }

    @Test
    void noAlternativeValuesIsReported() {
        PlacementSimulationService service = new PlacementSimulationService(
                new PlacementPredictionService(new TestData.ScriptedModel(0.55)));
        assertThrows(IllegalStateException.class,
                () -> service.simulate(TestData.profile("23"), StudentProfile.INTERNSHIPS, List.of(0)));
    }

    @Test
    void lowerScenarioProbabilityGivesNegativeDifference() {
        PlacementSimulationService service = new PlacementSimulationService(new PlacementPredictionService());
        assertEquals(-0.14, service.calculateDifference(0.62, 0.48), DELTA);
    }
}
