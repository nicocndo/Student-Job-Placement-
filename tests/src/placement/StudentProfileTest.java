package placement;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class StudentProfileTest {
    private static final double DELTA = 1e-9;

    @Test
    void setAttributeChangesDoubleAttributes() {
        StudentProfile p = new StudentProfile(7.0, 1, 2, 70, 4.0);

        p.setAttribute(StudentProfile.CGPA, 8.5);
        p.setAttribute(StudentProfile.APTITUDE_TEST_SCORE, 90);
        p.setAttribute(StudentProfile.SOFT_SKILLS_RATING, "4.6");

        assertEquals(8.5, p.getGpa(), DELTA);
        assertEquals(90, p.getAptitudeScore(), DELTA);
        assertEquals(4.6, p.getSoftSkillsRating(), DELTA);
    }

    @Test
    void setAttributeRoundsIntegerAttributes() {
        StudentProfile p = new StudentProfile(7.0, 1, 2, 70, 4.0);

        p.setAttribute(StudentProfile.INTERNSHIPS, 2);
        p.setAttribute(StudentProfile.PROJECTS, 2.6);

        assertEquals(2, p.getInternships());
        assertEquals(3, p.getProjects());
    }

    @Test
    void setAttributeRejectsBadInput() {
        StudentProfile p = new StudentProfile(7.0, 1, 2, 70, 4.0);
        assertThrows(IllegalArgumentException.class, () -> p.setAttribute("Height", 1));
        assertThrows(IllegalArgumentException.class, () -> p.setAttribute(StudentProfile.CGPA, "abc"));
        assertThrows(IllegalArgumentException.class, () -> p.setAttribute(StudentProfile.CGPA, null));
    }

    @Test
    void copyIsIndependent() {
        StudentProfile original = new StudentProfile("S1", 7.0, 1, 2, 70, 4.0, true);
        StudentProfile copy = original.copy();

        copy.setAttribute(StudentProfile.CGPA, 9.0);

        assertEquals(7.0, original.getGpa(), DELTA);
        assertEquals("S1", copy.getStudentId());
        assertTrue(copy.isPlaced());
    }

    @Test
    void featureArrayAndMapUseFeatureOrder() {
        StudentProfile p = new StudentProfile(7.5, 1, 2, 70, 4.0);

        assertArrayEquals(new double[]{7.5, 1, 2, 70, 4.0}, p.toFeatureArray(), DELTA);
        Map<String, Double> map = p.toAttributeMap();
        assertEquals(7.5, map.get(StudentProfile.CGPA), DELTA);
        assertEquals(5, map.size());
    }

    @Test
    void toStringContainsValues() {
        String text = new StudentProfile("S7", 7.5, 1, 2, 70, 4.0, false).toString();
        assertTrue(text.contains("S7"));
        assertTrue(text.contains("CGPA=7.5"));
    }
}
