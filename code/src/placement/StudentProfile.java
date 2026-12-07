package placement;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One student's data. Records loaded from the CSV also carry the PlacementStatus
 * label; profiles typed into the GUI do not need it.
 */
public class StudentProfile implements Serializable {
    private static final long serialVersionUID = 1L;

    // Attribute names (same as the CSV column names)
    /** GPA on the American 4.0 scale (the CSV's 10-point CGPA is converted on load). */
    public static final String GPA = "GPA";
    public static final String INTERNSHIPS = "Internships";
    public static final String PROJECTS = "Projects";
    public static final String APTITUDE_TEST_SCORE = "AptitudeTestScore";
    public static final String SOFT_SKILLS_RATING = "SoftSkillsRating";
    public static final String PLACEMENT_STATUS = "PlacementStatus";

    /** The features used by the model, in a fixed order (index 0..4). */
    public static final String[] FEATURE_NAMES = {
            GPA, INTERNSHIPS, PROJECTS, APTITUDE_TEST_SCORE, SOFT_SKILLS_RATING
    };
    public static final int NUM_FEATURES = FEATURE_NAMES.length;

    private String studentId;
    private double gpa;
    private int internships;
    private int projects;
    private double aptitudeScore;
    private double softSkillsRating;
    private boolean placed;

    /** Profile without an id or label (e.g. entered in the GUI). */
    public StudentProfile(double gpa, int internships, int projects,
                          double aptitudeScore, double softSkillsRating) {
        this("", gpa, internships, projects, aptitudeScore, softSkillsRating, false);
    }

    /** Labeled profile without an id (used in tests). */
    public StudentProfile(double gpa, int internships, int projects,
                          double aptitudeScore, double softSkillsRating, boolean placed) {
        this("", gpa, internships, projects, aptitudeScore, softSkillsRating, placed);
    }

    public StudentProfile(String studentId, double gpa, int internships, int projects,
                          double aptitudeScore, double softSkillsRating, boolean placed) {
        this.studentId = studentId;
        this.gpa = gpa;
        this.internships = internships;
        this.projects = projects;
        this.aptitudeScore = aptitudeScore;
        this.softSkillsRating = softSkillsRating;
        this.placed = placed;
    }

    public String getStudentId() { return studentId; }
    public double getGpa() { return gpa; }
    public int getInternships() { return internships; }
    public int getProjects() { return projects; }
    public double getAptitudeScore() { return aptitudeScore; }
    public double getSoftSkillsRating() { return softSkillsRating; }
    public boolean isPlaced() { return placed; }

    /** Returns the index (0..4) of a feature name, or throws if unknown. */
    public static int featureIndex(String featureName) {
        for (int i = 0; i < FEATURE_NAMES.length; i++) {
            if (FEATURE_NAMES[i].equals(featureName)) {
                return i;
            }
        }
        throw new IllegalArgumentException("Unknown attribute: " + featureName);
    }

    public double getFeature(int index) {
        switch (index) {
            case 0: return gpa;
            case 1: return internships;
            case 2: return projects;
            case 3: return aptitudeScore;
            case 4: return softSkillsRating;
            default: throw new IllegalArgumentException("Feature index out of range: " + index);
        }
    }

    public double getFeature(String featureName) {
        return getFeature(featureIndex(featureName));
    }

    /** The 5 feature values in FEATURE_NAMES order (what the model uses). */
    public double[] toFeatureArray() {
        double[] features = new double[NUM_FEATURES];
        for (int i = 0; i < NUM_FEATURES; i++) {
            features[i] = getFeature(i);
        }
        return features;
    }

    /** Attribute name -> value, e.g. {"GPA": 3.2, "Internships": 1.0, ...}. */
    public Map<String, Double> toAttributeMap() {
        Map<String, Double> map = new LinkedHashMap<>();
        for (int i = 0; i < NUM_FEATURES; i++) {
            map.put(FEATURE_NAMES[i], getFeature(i));
        }
        return map;
    }

    /**
     * Changes one attribute. The value can be any Number or a numeric String.
     * Internships and Projects are rounded to whole numbers.
     */
    public void setAttribute(String name, Object value) {
        double v = toDouble(value);
        switch (featureIndex(name)) {
            case 0: gpa = v; break;
            case 1: internships = (int) Math.round(v); break;
            case 2: projects = (int) Math.round(v); break;
            case 3: aptitudeScore = v; break;
            default: softSkillsRating = v; break;
        }
    }

    /** Independent copy (changing the copy does not change this profile). */
    public StudentProfile copy() {
        return new StudentProfile(studentId, gpa, internships, projects, aptitudeScore, softSkillsRating, placed);
    }

    /** Formats 4.0 as "4", 3.20 as "3.2" and 3.28 as "3.28" (used for display). */
    public static String formatValue(double value) {
        if (value == Math.rint(value)) {
            return String.valueOf((long) value);
        }
        String text = String.format("%.2f", value);
        return text.endsWith("0") ? text.substring(0, text.length() - 1) : text;
    }

    private static double toDouble(Object value) {
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        if (value instanceof String) {
            try {
                return Double.parseDouble(((String) value).trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Not a number: " + value);
            }
        }
        throw new IllegalArgumentException("Value must be a number, got: " + value);
    }

    @Override
    public String toString() {
        return String.format("StudentProfile[id=%s, GPA=%s, Internships=%d, Projects=%d, Aptitude=%s, SoftSkills=%s, placed=%s]",
                studentId, formatValue(gpa), internships, projects, formatValue(aptitudeScore),
                formatValue(softSkillsRating), placed);
    }
}
