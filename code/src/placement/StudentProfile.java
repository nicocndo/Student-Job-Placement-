package placement;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One student's data. Records loaded from the CSV also carry the PlacementStatus
 * label; profiles typed into the GUI do not need it.
 */
public class StudentProfile implements Serializable {
    private static final long serialVersionUID = 2L;

    // Attribute names (same as the CSV column names, except GPA - see DataRepository)
    /** GPA on the American 4.0 scale (the CSV's 10-point CGPA is converted on load). */
    public static final String GPA = "GPA";
    public static final String INTERNSHIPS = "Internships";
    public static final String PROJECTS = "Projects";
    public static final String WORKSHOPS = "Workshops/Certifications";
    public static final String SOFT_SKILLS_RATING = "SoftSkillsRating";
    public static final String EXTRACURRICULAR_ACTIVITIES = "ExtracurricularActivities";
    public static final String PLACEMENT_TRAINING = "PlacementTraining";
    public static final String PLACEMENT_STATUS = "PlacementStatus";

    /** The features used by the model, in a fixed order (index 0..6). */
    public static final String[] FEATURE_NAMES = {
            GPA, INTERNSHIPS, PROJECTS, WORKSHOPS, SOFT_SKILLS_RATING,
            EXTRACURRICULAR_ACTIVITIES, PLACEMENT_TRAINING
    };
    public static final int NUM_FEATURES = FEATURE_NAMES.length;

    private String studentId;
    private double gpa;
    private int internships;
    private int projects;
    private int workshops;
    private double softSkillsRating;
    private boolean extracurricularActivities;
    private boolean placementTraining;
    private boolean placed;

    /** Full profile. */
    public StudentProfile(String studentId, double gpa, int internships, int projects, int workshops,
                          double softSkillsRating, boolean extracurricularActivities,
                          boolean placementTraining, boolean placed) {
        this.studentId = studentId;
        this.gpa = gpa;
        this.internships = internships;
        this.projects = projects;
        this.workshops = workshops;
        this.softSkillsRating = softSkillsRating;
        this.extracurricularActivities = extracurricularActivities;
        this.placementTraining = placementTraining;
        this.placed = placed;
    }

    /** Short form used in tests: 0 workshops, no extracurriculars, no placement training. */
    public StudentProfile(String studentId, double gpa, int internships, int projects,
                          double softSkillsRating, boolean placed) {
        this(studentId, gpa, internships, projects, 0, softSkillsRating, false, false, placed);
    }

    /** Short form without an id. */
    public StudentProfile(double gpa, int internships, int projects, double softSkillsRating, boolean placed) {
        this("", gpa, internships, projects, softSkillsRating, placed);
    }

    /** Short form without an id or label. */
    public StudentProfile(double gpa, int internships, int projects, double softSkillsRating) {
        this("", gpa, internships, projects, softSkillsRating, false);
    }

    public String getStudentId() { return studentId; }
    public double getGpa() { return gpa; }
    public int getInternships() { return internships; }
    public int getProjects() { return projects; }
    public int getWorkshops() { return workshops; }
    public double getSoftSkillsRating() { return softSkillsRating; }
    public boolean hasExtracurricularActivities() { return extracurricularActivities; }
    public boolean hasPlacementTraining() { return placementTraining; }
    public boolean isPlaced() { return placed; }

    /** Returns the index (0..6) of a feature name, or throws if unknown. */
    public static int featureIndex(String featureName) {
        for (int i = 0; i < FEATURE_NAMES.length; i++) {
            if (FEATURE_NAMES[i].equals(featureName)) {
                return i;
            }
        }
        throw new IllegalArgumentException("Unknown attribute: " + featureName);
    }

    /** true for the Yes/No attributes (stored as 1 = Yes, 0 = No in feature arrays). */
    public static boolean isYesNoFeature(String featureName) {
        return EXTRACURRICULAR_ACTIVITIES.equals(featureName) || PLACEMENT_TRAINING.equals(featureName);
    }

    /** Name shown to the user, e.g. "Interview Prep" for PlacementTraining. */
    public static String displayName(String featureName) {
        switch (featureName) {
            case WORKSHOPS: return "Workshops / Certifications";
            case SOFT_SKILLS_RATING: return "Soft Skills Rating";
            case EXTRACURRICULAR_ACTIVITIES: return "Extracurricular Activities";
            case PLACEMENT_TRAINING: return "Interview Prep";
            default: return featureName;
        }
    }

    public double getFeature(int index) {
        switch (index) {
            case 0: return gpa;
            case 1: return internships;
            case 2: return projects;
            case 3: return workshops;
            case 4: return softSkillsRating;
            case 5: return extracurricularActivities ? 1 : 0;
            case 6: return placementTraining ? 1 : 0;
            default: throw new IllegalArgumentException("Feature index out of range: " + index);
        }
    }

    public double getFeature(String featureName) {
        return getFeature(featureIndex(featureName));
    }

    /** The feature values in FEATURE_NAMES order (what the model uses). */
    public double[] toFeatureArray() {
        double[] features = new double[NUM_FEATURES];
        for (int i = 0; i < NUM_FEATURES; i++) {
            features[i] = getFeature(i);
        }
        return features;
    }

    /** Attribute name -> value, e.g. {"GPA": 3.2, "Internships": 1.0, ...}. Yes/No is 1.0/0.0. */
    public Map<String, Double> toAttributeMap() {
        Map<String, Double> map = new LinkedHashMap<>();
        for (int i = 0; i < NUM_FEATURES; i++) {
            map.put(FEATURE_NAMES[i], getFeature(i));
        }
        return map;
    }

    /**
     * Changes one attribute. The value can be a Number, a Boolean, or a String
     * ("3.5", "Yes", "No", "true", "false").
     * Counts are rounded to whole numbers; for Yes/No attributes any number &gt;= 0.5 means Yes.
     */
    public void setAttribute(String name, Object value) {
        double v = toDouble(value);
        switch (featureIndex(name)) {
            case 0: gpa = v; break;
            case 1: internships = (int) Math.round(v); break;
            case 2: projects = (int) Math.round(v); break;
            case 3: workshops = (int) Math.round(v); break;
            case 4: softSkillsRating = v; break;
            case 5: extracurricularActivities = v >= 0.5; break;
            default: placementTraining = v >= 0.5; break;
        }
    }

    /** Independent copy (changing the copy does not change this profile). */
    public StudentProfile copy() {
        return new StudentProfile(studentId, gpa, internships, projects, workshops, softSkillsRating,
                extracurricularActivities, placementTraining, placed);
    }

    /** Formats 4.0 as "4", 3.20 as "3.2" and 3.28 as "3.28" (used for display). */
    public static String formatValue(double value) {
        if (value == Math.rint(value)) {
            return String.valueOf((long) value);
        }
        String text = String.format("%.2f", value);
        return text.endsWith("0") ? text.substring(0, text.length() - 1) : text;
    }

    /** Like formatValue, but shows Yes/No for the Yes/No attributes. */
    public static String formatAttributeValue(String featureName, Object value) {
        double v = toDouble(value);
        if (isYesNoFeature(featureName)) {
            return v >= 0.5 ? "Yes" : "No";
        }
        return formatValue(v);
    }

    private static double toDouble(Object value) {
        if (value instanceof Boolean) {
            return (Boolean) value ? 1 : 0;
        }
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        if (value instanceof String) {
            String text = ((String) value).trim();
            if (text.equalsIgnoreCase("yes") || text.equalsIgnoreCase("true")) {
                return 1;
            }
            if (text.equalsIgnoreCase("no") || text.equalsIgnoreCase("false")) {
                return 0;
            }
            try {
                return Double.parseDouble(text);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Not a number: " + value);
            }
        }
        throw new IllegalArgumentException("Value must be a number or Yes/No, got: " + value);
    }

    @Override
    public String toString() {
        return String.format("StudentProfile[id=%s, GPA=%s, Internships=%d, Projects=%d, Workshops=%d, "
                        + "SoftSkills=%s, Extracurricular=%s, InterviewPrep=%s, placed=%s]",
                studentId, formatValue(gpa), internships, projects, workshops, formatValue(softSkillsRating),
                extracurricularActivities ? "Yes" : "No", placementTraining ? "Yes" : "No", placed);
    }
}
