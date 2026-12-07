package placement;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The predefined values the What-If simulation tries for each attribute. */
public class SimulationConfiguration {
    private final Map<String, List<Object>> simulationRules;

    /** Default values for all 5 attributes. */
    public SimulationConfiguration() {
        this(defaultRules());
    }

    public SimulationConfiguration(Map<String, List<Object>> simulationRules) {
        this.simulationRules = new LinkedHashMap<>();
        for (Map.Entry<String, List<Object>> entry : simulationRules.entrySet()) {
            StudentProfile.featureIndex(entry.getKey()); // throws if unknown
            if (entry.getValue() == null || entry.getValue().isEmpty()) {
                throw new IllegalArgumentException("At least one value is required for " + entry.getKey());
            }
            this.simulationRules.put(entry.getKey(), Collections.unmodifiableList(new ArrayList<>(entry.getValue())));
        }
    }

    private static Map<String, List<Object>> defaultRules() {
        Map<String, List<Object>> rules = new LinkedHashMap<>();
        rules.put(StudentProfile.GPA, List.of(2.6, 2.8, 3.0, 3.2, 3.4, 3.6, 3.8));
        rules.put(StudentProfile.INTERNSHIPS, List.of(0, 1, 2));
        rules.put(StudentProfile.PROJECTS, List.of(0, 1, 2, 3));
        rules.put(StudentProfile.WORKSHOPS, List.of(0, 1, 2, 3));
        rules.put(StudentProfile.SOFT_SKILLS_RATING, List.of(3.0, 3.5, 4.0, 4.5, 5.0));
        rules.put(StudentProfile.EXTRACURRICULAR_ACTIVITIES, List.of(false, true));
        rules.put(StudentProfile.PLACEMENT_TRAINING, List.of(false, true));
        return rules;
    }

    /** Values to try for one attribute. */
    public List<Object> getValue(String attribute) {
        List<Object> values = simulationRules.get(attribute);
        if (values == null) {
            throw new IllegalArgumentException("No simulation values for attribute: " + attribute);
        }
        return values;
    }
}
