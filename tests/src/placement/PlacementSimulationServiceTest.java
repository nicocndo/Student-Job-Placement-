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
        // Fake model: probability = GPA / 4, so results are easy to check
        predictionService = new PlacementPredictionService(new TestData.GpaModel(true));
        service = new PlacementSimulationService(predictionService);
        profile = new StudentProfile(2.8, 1, 2, 4.0);
        service.setStudentProfile(profile);
    }

    @Test
    void simulateCreatesOneScenarioPerValue() {
        PlacementSimulationService custom = new PlacementSimulationService(predictionService,
                new SimulationConfiguration(Map.of(StudentProfile.GPA, List.<Object>of(2.4, 3.2, 3.6))));
        custom.setStudentProfile(profile);

        SimulationResult result = custom.simulate(StudentProfile.GPA);

        assertEquals(0.7, result.getOriginalProbability(), DELTA);
        List<SimulationScenario> scenarios = result.getScenario();
        assertEquals(3, scenarios.size());
        assertEquals(3.2, scenarios.get(1).getSimulatedValue());
        assertEquals(0.8, scenarios.get(1).getPlacementProbability(), DELTA);
        assertEquals(0.1, scenarios.get(1).getDifference(), DELTA);
        assertEquals(-0.1, scenarios.get(0).getDifference(), DELTA);
        assertSame(result, custom.getSimulationResult());
    }

    @Test
    void simulateUsesDefaultValues() {
        SimulationResult result = service.simulate(StudentProfile.GPA);
        assertEquals(7, result.getScenario().size()); // 2.6, 2.8, 3.0, 3.2, 3.4, 3.6, 3.8
    }

    @Test
    void originalProfileIsNotChanged() {
        service.simulate(StudentProfile.GPA);
        service.simulate(StudentProfile.INTERNSHIPS);

        assertEquals(2.8, profile.getGpa(), DELTA);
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
                new SimulationConfiguration(Map.of(StudentProfile.GPA, List.<Object>of(2.64, 3.52))));
        rfService.setStudentProfile(TestData.weakStudent());
        double before = model.predictProbability(TestData.weakStudent().toFeatureArray());

        List<SimulationScenario> scenarios = rfService.simulate(StudentProfile.GPA).getScenario();

        // Raising GPA to a "placed" level should raise the probability
        assertTrue(scenarios.get(1).getPlacementProbability() > scenarios.get(0).getPlacementProbability());
        assertEquals(before, model.predictProbability(TestData.weakStudent().toFeatureArray()), DELTA);
    }

    @Test
    void simulateMultipleReturnsAverageChange() {
        List<StudentProfile> students = List.of(
                new StudentProfile(2.8, 1, 2, 4.0),
                new StudentProfile(2.4, 0, 1, 3.5));

        // GPA +0.2 and +1 internship; GpaModel only looks at GPA -> +0.2 / 4 = +0.05 for everyone
        double change = service.simulateMultiple(new double[]{0.2, 1, 0, 0, 0, 0, 0}, students);

        assertEquals(0.05, change, DELTA);
        assertEquals(2.8, students.get(0).getGpa(), DELTA); // not modified
    }

    @Test
    void simulateMultipleRejectsBadInput() {
        assertThrows(IllegalArgumentException.class,
                () -> service.simulateMultiple(new double[]{0.5}, List.of(profile)));
        assertThrows(IllegalArgumentException.class,
                () -> service.simulateMultiple(new double[7], List.of()));
    }

    @Test
    void simulatesYesNoAttributeWithoutChangingProfile() {
        RandomForestModel model = new RandomForestModel(15, 5, 2, TestData.SEED);
        model.train(TestData.toyDataset());
        PlacementSimulationService rfService = new PlacementSimulationService(new PlacementPredictionService(model));
        StudentProfile student = TestData.weakStudent();
        rfService.setStudentProfile(student);

        List<SimulationScenario> scenarios = rfService.simulate(StudentProfile.PLACEMENT_TRAINING).getScenario();

        assertEquals(2, scenarios.size());
        assertEquals(false, scenarios.get(0).getSimulatedValue());
        assertEquals(true, scenarios.get(1).getSimulatedValue());
        assertFalse(student.hasPlacementTraining());
    }

    @Test
    void configurationGetValueHasValuesForEveryAttribute() {
        SimulationConfiguration config = new SimulationConfiguration();
        for (String attribute : StudentProfile.FEATURE_NAMES) {
            assertFalse(config.getValue(attribute).isEmpty());
        }
        assertEquals(List.of(0, 1, 2), config.getValue(StudentProfile.INTERNSHIPS));
        assertEquals(List.of(0, 1, 2, 3), config.getValue(StudentProfile.WORKSHOPS));
        assertEquals(List.of(false, true), config.getValue(StudentProfile.EXTRACURRICULAR_ACTIVITIES));
    }

    @Test
    void invalidConfigurationThrows() {
        SimulationConfiguration config = new SimulationConfiguration();
        assertThrows(IllegalArgumentException.class, () -> config.getValue("Height"));
        assertThrows(IllegalArgumentException.class,
                () -> new SimulationConfiguration(Map.of(StudentProfile.GPA, List.of())));
    }

    @Test
    void simulateWithoutProfileOrModelThrows() {
        PlacementSimulationService noProfile = new PlacementSimulationService(predictionService);
        assertThrows(IllegalStateException.class, () -> noProfile.simulate(StudentProfile.GPA));

        PlacementSimulationService noModel = new PlacementSimulationService(new PlacementPredictionService());
        noModel.setStudentProfile(profile);
        assertThrows(IllegalStateException.class, () -> noModel.simulate(StudentProfile.GPA));
    }
}
