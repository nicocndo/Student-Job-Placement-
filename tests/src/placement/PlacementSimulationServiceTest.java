package placement;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * UT-10 - PlacementSimulationService::simulateWhatIf() (uses createTemporaryProfile() and
 * calculateDifference()). A fake model stands in for the trained one.
 */
class PlacementSimulationServiceTest {
    private static final double DELTA = 1e-4;

    @Test
    void comparesTheProfileWithAnEditedCopy() {
        // original 0.55, edited 0.80, internships change alone 0.72, projects change alone 0.60
        TestData.ScriptedModel model = new TestData.ScriptedModel(0.55, 0.80, 0.72, 0.60);
        PlacementSimulationService service = new PlacementSimulationService(new PlacementPredictionService(model));
        StudentProfile original = TestData.profile("23"); // internships 0, projects 1
        StudentProfile edited = original.copy();
        edited.setAttribute(StudentProfile.INTERNSHIPS, 2);
        edited.setAttribute(StudentProfile.PROJECTS, 3);

        SimulationResult result = service.simulateWhatIf(original, edited);

        assertEquals(0.55, result.getOriginalProbability(), DELTA);
        assertEquals(0.80, result.getModifiedProbability(), DELTA);
        assertEquals(0.25, result.getTotalDifference(), DELTA);
        assertEquals(2, result.getScenarios().size()); // one per changed attribute
        SimulationScenario internships = result.getScenarios().get(0);
        assertEquals(StudentProfile.INTERNSHIPS, internships.getAttribute());
        assertEquals(0.17, internships.getDifference(), DELTA);
        SimulationScenario projects = result.getScenarios().get(1);
        assertEquals(StudentProfile.PROJECTS, projects.getAttribute());
        assertEquals(0.05, projects.getDifference(), DELTA);
        assertEquals(0, original.getInternships());     // the original profile is unchanged
        assertEquals(1, original.getProjects());
        assertEquals(4, model.predictProbabilityCalls); // original + edited + 2 single changes
        assertEquals(0, model.trainCalls);              // never retrained
    }

    @Test
    void unchangedCopyGivesNoScenarios() {
        TestData.ScriptedModel model = new TestData.ScriptedModel(0.55);
        PlacementSimulationService service = new PlacementSimulationService(new PlacementPredictionService(model));
        StudentProfile original = TestData.profile("23");

        SimulationResult result = service.simulateWhatIf(original, original.copy());

        assertTrue(result.getScenarios().isEmpty());
        assertEquals(0.0, result.getTotalDifference(), DELTA);
        assertEquals(2, model.predictProbabilityCalls); // original + edited only
    }

    @Test
    void outOfRangeEditIsRejected() {
        PlacementSimulationService service = new PlacementSimulationService(
                new PlacementPredictionService(new TestData.ScriptedModel(0.55)));
        StudentProfile original = TestData.profile("23");
        StudentProfile edited = original.copy();
        edited.setAttribute(StudentProfile.INTERNSHIPS, 3); // maximum is 2

        assertThrows(IllegalArgumentException.class, () -> service.simulateWhatIf(original, edited));
    }

    @Test
    void missingEditedProfileIsRejected() {
        PlacementSimulationService service = new PlacementSimulationService(
                new PlacementPredictionService(new TestData.ScriptedModel(0.55)));
        assertThrows(IllegalArgumentException.class, () -> service.simulateWhatIf(TestData.profile("23"), null));
    }

    @Test
    void lowerProbabilityGivesNegativeDifference() {
        PlacementSimulationService service = new PlacementSimulationService(new PlacementPredictionService());
        assertEquals(-0.14, service.calculateDifference(0.62, 0.48), DELTA);
    }
}
