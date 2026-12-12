package placement;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** UT-01 - StudentProfile::validate(). GPA 2.6 - 3.64 is the plan's CGPA 6.5 - 9.1. */
class StudentProfileTest {

    @Test
    void validProfileAtLowerGpaBoundaryIsAccepted() {
        StudentProfile profile9 = TestData.profile("9"); // GPA 2.6 = CGPA 6.5, the lower boundary
        assertDoesNotThrow(() -> profile9.validate());
    }

    @Test
    void gpaBoundaries() {
        assertDoesNotThrow(() -> withValue(StudentProfile.GPA, 2.6).validate());
        assertDoesNotThrow(() -> withValue(StudentProfile.GPA, 3.64).validate());
        assertThrows(IllegalArgumentException.class, () -> withValue(StudentProfile.GPA, 2.596).validate()); // CGPA 6.49
        assertThrows(IllegalArgumentException.class, () -> withValue(StudentProfile.GPA, 3.644).validate()); // CGPA 9.11
    }

    @Test
    void internshipBoundaries() {
        assertDoesNotThrow(() -> withValue(StudentProfile.INTERNSHIPS, 0).validate());
        assertDoesNotThrow(() -> withValue(StudentProfile.INTERNSHIPS, 2).validate());
        assertThrows(IllegalArgumentException.class, () -> withValue(StudentProfile.INTERNSHIPS, -1).validate());
        assertThrows(IllegalArgumentException.class, () -> withValue(StudentProfile.INTERNSHIPS, 3).validate());
    }

    @Test
    void projectAndWorkshopBoundaries() {
        for (String attribute : new String[]{StudentProfile.PROJECTS, StudentProfile.WORKSHOPS}) {
            assertDoesNotThrow(() -> withValue(attribute, 0).validate());
            assertDoesNotThrow(() -> withValue(attribute, 3).validate());
            assertThrows(IllegalArgumentException.class, () -> withValue(attribute, -1).validate());
            assertThrows(IllegalArgumentException.class, () -> withValue(attribute, 4).validate());
        }
    }

    @Test
    void softSkillsBoundaries() {
        assertDoesNotThrow(() -> withValue(StudentProfile.SOFT_SKILLS_RATING, 3.0).validate());
        assertDoesNotThrow(() -> withValue(StudentProfile.SOFT_SKILLS_RATING, 4.8).validate());
        assertThrows(IllegalArgumentException.class, () -> withValue(StudentProfile.SOFT_SKILLS_RATING, 2.99).validate());
        assertThrows(IllegalArgumentException.class, () -> withValue(StudentProfile.SOFT_SKILLS_RATING, 4.81).validate());
    }

    @Test
    void missingAttributeIsRejected() {
        StudentProfile profile = TestData.profile("9");
        for (String attribute : StudentProfile.FEATURE_NAMES) {
            assertThrows(IllegalArgumentException.class, () -> profile.setAttribute(attribute, null));
        }
    }

    /** Profile ID 9 with one attribute changed (setAttribute itself does not check ranges). */
    private static StudentProfile withValue(String attribute, double value) {
        StudentProfile profile = TestData.profile("9");
        profile.setAttribute(attribute, value);
        return profile;
    }
}
