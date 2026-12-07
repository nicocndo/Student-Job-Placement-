package placement;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PlacementSimulationServiceTest {
    private static final double DELTA = 1e-9;
    private PlacementPredictionService predictionService;
    private PlacementSimulationService service;
    private StudentProfile profile;

    @BeforeEach
    void setUp() {
        // Fake model: probability = CGPA / 10, so results are easy to check
        predictionService = new PlacementPredictionService(new TestData.CgpaModel(true));
        service = new PlacementSimulationService(predictionService);
        profile = new StudentProfile(7.0, 1, 2, 75, 4.0);
        service.setStudentProfile(profile);
    }

    @Test
    void simulateCreatesOneScenarioPerValue() {
        PlacementSimulationService custom = new PlacementSimulationService(predictionService,
                new SimulationConfiguration(Map.of(StudentProfile.CGPA, List.<Object>of(6.0, 8.0, 9.0))));
        custom.setStudentProfile(profile);

        SimulationResult result = custom.simulate(StudentProfile.CGPA);

        assertEquals(0.7, result.getOriginalProbability(), DELTA);
        List<SimulationScenario> scenarios = result.getScenario();
        assertEquals(3, scenarios.size());
        assertEquals(8.0, scenarios.get(1).getSimulatedValue());
        assertEquals(0.8, scenarios.get(1).getPlacementProbability(), DELTA);
        assertEquals(0.1, scenarios.get(1).getDifference(), DELTA);
        assertEquals(-0.1, scenarios.get(0).getDifference(), DELTA);
        assertSame(result, custom.getSimulationResult());
    }

    @Test
    void simulateUsesDefaultValues() {
        SimulationResult result = service.simulate(StudentProfile.CGPA);
        assertEquals(6, result.getScenario().size()); // 6.5, 7.0, 7.5, 8.0, 8.5, 9.0
    }

    @Test
    void originalProfileIsNotChanged() {
        service.simulate(StudentProfile.CGPA);
        service.simulate(StudentProfile.INTERNSHIPS);

        assertEquals(7.0, profile.getGpa(), DELTA);
        assertEquals(1, profile.getInternships());
    }

    @Test
    void attributeThatModelIgnoresGivesZeroDifference() {
        for (SimulationScenario s : service.simulate(StudentProfile.PROJECTS).getScenario()) {
            assertEquals(0.0, s.getDifference(), DELTA);
        }
    }

    @Test
    void worksWithTrainedRandomForestWithoutRetraining() {
        RandomForestModel model = new RandomForestModel(15, 5, 2, TestData.SEED);
        model.train(TestData.toyDataset());
        PlacementSimulationService rfService = new PlacementSimulationService(
                new PlacementPredictionService(model),
                new SimulationConfiguration(Map.of(StudentProfile.CGPA, List.<Object>of(6.6, 8.8))));
        rfService.setStudentProfile(TestData.weakStudent());
        double before = model.predictProbability(TestData.weakStudent().toFeatureArray());

        List<SimulationScenario> scenarios = rfService.simulate(StudentProfile.CGPA).getScenario();

        // Raising CGPA to a "placed" level should raise the probability
        assertTrue(scenarios.get(1).getPlacementProbability() > scenarios.get(0).getPlacementProbability());
        assertEquals(before, model.predictProbability(TestData.weakStudent().toFeatureArray()), DELTA);
    }

    @Test
    void simulateMultipleReturnsAverageChange() {
        List<StudentProfile> students = List.of(
                new StudentProfile(7.0, 1, 2, 75, 4.0),
                new StudentProfile(6.0, 0, 1, 65, 3.5));

        // CGPA +0.5 and +1 internship; CgpaModel only looks at CGPA -> +0.05 for everyone
        double change = service.simulateMultiple(new double[]{0.5, 1, 0, 0, 0}, students);

        assertEquals(0.05, change, DELTA);
        assertEquals(7.0, students.get(0).getGpa(), DELTA); // not modified
    }

    @Test
    void simulateMultipleRejectsBadInput() {
        assertThrows(IllegalArgumentException.class,
                () -> service.simulateMultiple(new double[]{0.5}, List.of(profile)));
        assertThrows(IllegalArgumentException.class,
                () -> service.simulateMultiple(new double[5], List.of()));
    }

    @Test
    void configurationGetValueHasValuesForEveryAttribute() {
        SimulationConfiguration config = new SimulationConfiguration();
        for (String attribute : StudentProfile.FEATURE_NAMES) {
            assertFalse(config.getValue(attribute).isEmpty());
        }
        assertEquals(List.of(0, 1, 2), config.getValue(StudentProfile.INTERNSHIPS));
    }

    @Test
    void invalidConfigurationThrows() {
        SimulationConfiguration config = new SimulationConfiguration();
        assertThrows(IllegalArgumentException.class, () -> config.getValue("Height"));
        assertThrows(IllegalArgumentException.class,
                () -> new SimulationConfiguration(Map.of(StudentProfile.CGPA, List.of())));
    }

    @Test
    void simulateWithoutProfileOrModelThrows() {
        PlacementSimulationService noProfile = new PlacementSimulationService(predictionService);
        assertThrows(IllegalStateException.class, () -> noProfile.simulate(StudentProfile.CGPA));

        PlacementSimulationService noModel = new PlacementSimulationService(new PlacementPredictionService());
        noModel.setStudentProfile(profile);
        assertThrows(IllegalStateException.class, () -> noModel.simulate(StudentProfile.CGPA));
    }
}
