package placement;

import java.util.ArrayList;
import java.util.List;

/**
 * What-If simulation: changes one attribute to each configured value and shows how
 * the placement probability changes. Uses the already-trained model (no retraining)
 * and works on copies, so the original profile never changes.
 */
public class PlacementSimulationService {
    private final PlacementPredictionService predictionService;
    private final SimulationConfiguration configuration;
    private StudentProfile studentProfile;
    private SimulationResult simulationResult;

    public PlacementSimulationService(PlacementPredictionService predictionService) {
        this(predictionService, new SimulationConfiguration());
    }

    public PlacementSimulationService(PlacementPredictionService predictionService,
                                      SimulationConfiguration configuration) {
        this.predictionService = predictionService;
        this.configuration = configuration;
    }

    /** The profile that simulate(attribute) works on. */
    public void setStudentProfile(StudentProfile profile) {
        this.studentProfile = profile;
    }

    /** Tries every configured value of the attribute on a copy of the current profile. */
    public SimulationResult simulate(String attribute) {
        if (studentProfile == null) {
            throw new IllegalStateException("Set a student profile before simulating.");
        }
        double original = predictionService.predictProbability(studentProfile);
        List<SimulationScenario> scenarios = new ArrayList<>();
        for (Object value : configuration.getValue(attribute)) {
            StudentProfile changed = studentProfile.copy();
            changed.setAttribute(attribute, value);
            double probability = predictionService.predictProbability(changed);
            scenarios.add(new SimulationScenario(value, probability, probability - original));
        }
        simulationResult = new SimulationResult(original, scenarios);
        return simulationResult;
    }

    /**
     * Changes several attributes at once for a group of students and returns the
     * AVERAGE change in placement probability.
     *
     * @param attributes      amount to add to each feature, in StudentProfile.FEATURE_NAMES
     *                        order, e.g. {0.2, 1, 0, 0, 0, 0, 0} = GPA +0.2 and one more internship
     * @param studentProfiles the students (they are not modified)
     */
    public double simulateMultiple(double[] attributes, List<StudentProfile> studentProfiles) {
        if (attributes == null || attributes.length != StudentProfile.NUM_FEATURES) {
            throw new IllegalArgumentException("Expected one change per feature (" + StudentProfile.NUM_FEATURES + ").");
        }
        if (studentProfiles == null || studentProfiles.isEmpty()) {
            throw new IllegalArgumentException("At least one student profile is required.");
        }
        double totalChange = 0;
        for (StudentProfile profile : studentProfiles) {
            StudentProfile changed = profile.copy();
            for (int i = 0; i < StudentProfile.NUM_FEATURES; i++) {
                changed.setAttribute(StudentProfile.FEATURE_NAMES[i], profile.getFeature(i) + attributes[i]);
            }
            totalChange += predictionService.predictProbability(changed) - predictionService.predictProbability(profile);
        }
        return totalChange / studentProfiles.size();
    }

    /** The result of the last simulate() call (null before the first call). */
    public SimulationResult getSimulationResult() {
        return simulationResult;
    }

    public SimulationConfiguration getConfiguration() {
        return configuration;
    }
}
