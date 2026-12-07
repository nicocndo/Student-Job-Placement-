package placement;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class StudentProfileTest {
    private static final double DELTA = 1e-9;

    @Test
    void setAttributeChangesDoubleAttributes() {
        StudentProfile p = new StudentProfile(2.8, 1, 2, 4.0);

        p.setAttribute(StudentProfile.GPA, 3.4);
        p.setAttribute(StudentProfile.SOFT_SKILLS_RATING, "4.6");

        assertEquals(3.4, p.getGpa(), DELTA);
        assertEquals(4.6, p.getSoftSkillsRating(), DELTA);
    }

    @Test
    void setAttributeRoundsIntegerAttributes() {
        StudentProfile p = new StudentProfile(2.8, 1, 2, 4.0);

        p.setAttribute(StudentProfile.INTERNSHIPS, 2);
        p.setAttribute(StudentProfile.PROJECTS, 2.6);

        assertEquals(2, p.getInternships());
        assertEquals(3, p.getProjects());
    }

    @Test
    void setAttributeHandlesWorkshopsAndYesNoAttributes() {
        StudentProfile p = new StudentProfile(2.8, 1, 2, 4.0);

        p.setAttribute(StudentProfile.WORKSHOPS, 3);
        p.setAttribute(StudentProfile.EXTRACURRICULAR_ACTIVITIES, true);
        p.setAttribute(StudentProfile.PLACEMENT_TRAINING, "Yes");

        assertEquals(3, p.getWorkshops());
        assertTrue(p.hasExtracurricularActivities());
        assertTrue(p.hasPlacementTraining());
        assertArrayEquals(new double[]{2.8, 1, 2, 3, 4.0, 1, 1}, p.toFeatureArray(), DELTA);

        p.setAttribute(StudentProfile.PLACEMENT_TRAINING, "No");
        p.setAttribute(StudentProfile.EXTRACURRICULAR_ACTIVITIES, 0);
        assertFalse(p.hasPlacementTraining());
        assertFalse(p.hasExtracurricularActivities());
    }

    @Test
    void displayNamesAndYesNoFormatting() {
        assertEquals("Interview Prep", StudentProfile.displayName(StudentProfile.PLACEMENT_TRAINING));
        assertEquals("Yes", StudentProfile.formatAttributeValue(StudentProfile.EXTRACURRICULAR_ACTIVITIES, 1.0));
        assertEquals("No", StudentProfile.formatAttributeValue(StudentProfile.PLACEMENT_TRAINING, false));
        assertEquals("3.2", StudentProfile.formatAttributeValue(StudentProfile.GPA, 3.2));
    }

    @Test
    void setAttributeRejectsBadInput() {
        StudentProfile p = new StudentProfile(2.8, 1, 2, 4.0);
        assertThrows(IllegalArgumentException.class, () -> p.setAttribute("Height", 1));
        assertThrows(IllegalArgumentException.class, () -> p.setAttribute(StudentProfile.GPA, "abc"));
        assertThrows(IllegalArgumentException.class, () -> p.setAttribute(StudentProfile.GPA, null));
    }

    @Test
    void copyIsIndependent() {
        StudentProfile original = new StudentProfile("S1", 2.8, 1, 2, 4.0, true);
        StudentProfile copy = original.copy();

        copy.setAttribute(StudentProfile.GPA, 3.6);

        assertEquals(2.8, original.getGpa(), DELTA);
        assertEquals("S1", copy.getStudentId());
        assertTrue(copy.isPlaced());
    }

    @Test
    void featureArrayAndMapUseFeatureOrder() {
        StudentProfile p = new StudentProfile(3.25, 1, 2, 4.0);

        assertArrayEquals(new double[]{3.25, 1, 2, 0, 4.0, 0, 0}, p.toFeatureArray(), DELTA);
        Map<String, Double> map = p.toAttributeMap();
        assertEquals(3.25, map.get(StudentProfile.GPA), DELTA);
        assertEquals(7, map.size());
    }

    @Test
    void toStringContainsValues() {
        String text = new StudentProfile("S7", 3.25, 1, 2, 4.0, false).toString();
        assertTrue(text.contains("S7"));
        assertTrue(text.contains("GPA=3.25"));
    }
}
