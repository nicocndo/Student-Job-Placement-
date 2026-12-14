package placement;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.JFormattedTextField;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * System-wise tests from section 3 of the test plan. Each scenario runs through PlacementController
 * (the same entry point the GUI uses) with the real dataset and the real Random Forest.
 *
 * Each test checks what the system does today. Where that differs from the plan's expected
 * result, a "Plan:" comment says so.
 */
class SystemTest {
    /** Trained once on the bundled dataset, as the app does at startup. */
    private static PlacementController app;

    @BeforeAll
    static void trainAtStartup() throws IOException {
        app = new PlacementController();
        app.trainDefaultModel();
    }

    @Nested
    @DisplayName("Requirement 1: Train the Random Forest")
    class TrainTheRandomForest {
        @TempDir
        Path dir;

        @Test
        @DisplayName("Train with valid dataset")
        void trainWithValidDataset() throws IOException {
            PlacementController controller = new PlacementController();

            TrainingResult result = controller.trainDefaultModel();

            assertTrue(controller.isModelReady());
            assertEquals(8000, result.getTrainingSize());
            assertEquals(2000, result.getTestSize());
            // Plan: the model "is saved successfully". The app keeps the trained model in memory
            // and does not save it on its own; saving works when asked, as shown here.
            Path modelFile = dir.resolve("placement.model");
            controller.saveModel(modelFile.toString());
            PlacementController reloaded = new PlacementController();
            reloaded.loadModel(modelFile.toString());
            StudentProfile profile = TestData.profile("39");
            assertEquals(controller.predictPlacement(profile).getProbability(),
                    reloaded.predictPlacement(profile).getProbability(), 1e-9);
        }

        @Test
        @DisplayName("The dataset is empty")
        void datasetIsEmpty() throws IOException {
            Path csv = write("empty.csv", List.of(header()));
            PlacementController controller = new PlacementController();
            Dataset data = controller.loadDataset(csv.toString());

            IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> controller.trainModel(data));

            assertEquals(0, data.size());
            // Plan: the error says "no records found".
            assertEquals("Not enough valid records to train a model.", error.getMessage());
            assertFalse(controller.isModelReady());
        }

        @Test
        @DisplayName("Dataset missing predictor values")
        void datasetMissingPredictorValues() throws IOException {
            List<String> rows = firstRows(40);
            rows.add("9001,,1,2,1,80,4.2,Yes,Yes,70,75,Placed"); // CGPA is missing
            PlacementController controller = new PlacementController();

            Dataset data = controller.loadDataset(write("missing.csv", rows).toString());
            controller.trainModel(data);

            // Plan: the missing CGPA is replaced with the training-data median and reported.
            // The system skips the row instead, then trains on the remaining valid rows.
            assertEquals(40, data.size());
            assertTrue(controller.isModelReady());
        }

        @Test
        @DisplayName("Dataset contains invalid placement labels")
        void datasetContainsInvalidPlacementLabels() throws IOException {
            List<String> rows = firstRows(40);
            rows.add("9002,8.0,1,2,1,80,4.2,Yes,Yes,70,75,Maybe"); // not Placed / NotPlaced
            PlacementController controller = new PlacementController();

            Dataset data = controller.loadDataset(write("labels.csv", rows).toString());
            controller.trainModel(data);

            assertEquals(40, data.size()); // the invalid row is ignored and not trained on
            assertTrue(controller.isModelReady());
        }

        @Test
        @DisplayName("Dataset contains missing required columns like CGPA")
        void datasetMissingRequiredColumns() throws IOException {
            List<String> rows = new ArrayList<>();
            for (String line : firstRows(10)) {
                rows.add(line.replaceFirst("^([^,]*),[^,]*,", "$1,")); // drop the CGPA column
            }
            PlacementController controller = new PlacementController();

            IOException error = assertThrows(IOException.class, () -> controller.loadDataset(write("nocgpa.csv", rows).toString()));

            assertEquals("CSV is missing required column: CGPA", error.getMessage());
        }

        private Path write(String name, List<String> lines) throws IOException {
            return Files.write(dir.resolve(name), lines, StandardCharsets.UTF_8);
        }
    }

    @Nested
    @DisplayName("Requirement 2: Make a placement prediction")
    class MakeAPlacementPrediction {
        @Test
        @DisplayName("Predict using a valid student profile")
        void predictWithValidProfile() {
            PredictionResult result = app.predictPlacement(TestData.profile("39"));

            assertTrue(result.getPredictedClass() == PlacementModel.PLACED || result.getPredictedClass() == PlacementModel.NOT_PLACED);
            assertTrue(result.getProbability() >= 0 && result.getProbability() <= 1);
            assertEquals(result.getProbability() >= 0.5 ? "Placed" : "Not Placed", result.getLabel());
        }

        @Test
        @DisplayName("Missing student information (student profile invalid)")
        void missingStudentInformation() {
            // The GUI form always has a value in every field, so a missing value can only
            // come from code. It is rejected with an error.
            StudentProfile profile = TestData.profile("39");

            IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                    () -> profile.setAttribute(StudentProfile.INTERNSHIPS, null));

            // Plan: the message says which information is missing. It does not name the attribute.
            assertEquals("Value must be a number or Yes/No, got: null", error.getMessage());
        }

        @Test
        @DisplayName("Invalid attribute type")
        void invalidAttributeType() {
            // Same set-up as the GUI's Internships field (ProfileForm): a number spinner whose typed
            // text is committed when the profile is read.
            JSpinner internships = new JSpinner(new SpinnerNumberModel(1, 0, StudentProfile.MAX_INTERNSHIPS, 1));
            JFormattedTextField field = ((JSpinner.DefaultEditor) internships.getEditor()).getTextField();
            field.setText("two");

            assertThrows(ParseException.class, internships::commitEdit); // the text is rejected...
            // Plan: an error message is displayed. The form shows no message; the field keeps its
            // last valid number, so the text never reaches the model.
            assertEquals(1, internships.getValue());
        }

        @Test
        @DisplayName("Trained model unavailable")
        void trainedModelUnavailable() {
            PlacementController noModel = new PlacementController(); // never trained or loaded

            ModelNotFoundException error = assertThrows(ModelNotFoundException.class,
                    () -> noModel.predictPlacement(TestData.profile("39")));

            assertEquals("No trained model is available, so the prediction cannot be performed.", error.getMessage());
        }

        @Test
        @DisplayName("Mixed extreme values")
        void mixedExtremeValues() {
            // Highest GPA and projects, lowest internships, workshops and soft skills
            StudentProfile mixed = new StudentProfile("mixed", StudentProfile.MAX_GPA, 0, StudentProfile.MAX_PROJECTS, 0,
                    StudentProfile.MIN_SOFT_SKILLS, true, false, false);

            PredictionResult result = assertDoesNotThrow(() -> app.predictPlacement(mixed));

            assertTrue(result.getProbability() >= 0 && result.getProbability() <= 1);
        }
    }

    @Nested
    @DisplayName("Requirement 3: Personalized improvement recommendations")
    class PersonalizedImprovementRecommendations {
        @Test
        @DisplayName("Student has limited internship experience")
        void limitedInternshipExperience() {
            RecommendationResult result = app.getRecommendation(TestData.profile("2")); // internships 0

            assertTrue(result.getRecommendations().contains("Gain internship experience"));
        }

        @Test
        @DisplayName("Student has multiple areas to improve on")
        void multipleAreasToImprove() {
            // ID 23: GPA 3.08, internships 0, projects 1, workshops 0, soft skills 3.4, no extracurriculars
            RecommendationResult result = app.getRecommendation(TestData.profile("23"));

            assertEquals(List.of("Raise your GPA", "Gain internship experience", "Complete more projects",
                    "Attend workshops or earn certifications", "Improve your soft skills",
                    "Join extracurricular activities"), result.getRecommendations());
            assertEquals(result.getRecommendations().size(), result.getDetails().size()); // one detail line each
        }

        @Test
        @DisplayName("Student meets all recommendation criteria")
        void meetsAllCriteria() {
            RecommendationResult result = app.getRecommendation(TestData.profile("39"));

            assertFalse(result.hasRecommendations());
            // With no recommendations, the GUI shows: "Keep up the good work! No improvement
            // recommendations were identified for your profile."
        }

        @Test
        @DisplayName("Verify recommendations threshold boundaries")
        void thresholdBoundaries() {
            StudentProfile boundary = new StudentProfile("boundary", 3.4, 2, 2, 1, 4.0, true, true, false);

            List<String> recommendations = app.getRecommendation(boundary).getRecommendations();

            assertFalse(recommendations.contains("Complete more projects")); // the rule is Projects < 2, not <= 2
            // Plan: no other rule is triggered. The app's default rules are workshops < 2 and
            // soft skills < 4.5 (the plan's are workshops < 1 and soft skills < 4.0), so these two fire.
            assertEquals(List.of("Attend workshops or earn certifications", "Improve your soft skills"), recommendations);
        }
    }

    /**
     * Plan: the What-If scenarios try predefined internship values {0, 1, 2}. That mode was
     * removed; the student now edits a copy of their profile. These tests cover the same
     * checks for the edit-your-profile What-If.
     */
    @Nested
    @DisplayName("Requirement 4: Perform What-If placement simulation")
    class WhatIfPlacementSimulation {
        @Test
        @DisplayName("Verify only the edited attribute changes")
        void onlyEditedAttributeChanges() {
            StudentProfile original = TestData.profile("4"); // internships 1
            StudentProfile edited = original.copy();
            edited.setAttribute(StudentProfile.INTERNSHIPS, 2);

            SimulationResult result = app.simulateWhatIf(original, edited);

            assertEquals(1, result.getScenarios().size()); // nothing else changed, so one scenario
            SimulationScenario scenario = result.getScenarios().get(0);
            assertEquals(StudentProfile.INTERNSHIPS, scenario.getAttribute());
            assertEquals(2.0, ((Number) scenario.getSimulatedValue()).doubleValue());
            // A copy with only internships changed gives the scenario's probability
            StudentProfile onlyInternships = original.copy();
            onlyInternships.setAttribute(StudentProfile.INTERNSHIPS, 2);
            assertEquals(app.predictPlacement(onlyInternships).getProbability(), scenario.getPlacementProbability(), 1e-9);
        }

        @Test
        @DisplayName("Verify original profile is preserved")
        void originalProfileIsPreserved() {
            StudentProfile original = TestData.profile("4");
            StudentProfile savedCopy = original.copy(); // saved before the simulation runs
            StudentProfile edited = original.copy();
            edited.setAttribute(StudentProfile.INTERNSHIPS, 2);
            edited.setAttribute(StudentProfile.PROJECTS, 3);

            app.simulateWhatIf(original, edited);

            assertEquals(savedCopy.toAttributeMap(), original.toAttributeMap());
            assertEquals(1, original.getInternships());
        }

        @Test
        @DisplayName("Run the What-If placement simulation using a valid profile")
        void runWithValidProfile() {
            StudentProfile original = TestData.profile("4");
            StudentProfile edited = original.copy();
            edited.setAttribute(StudentProfile.INTERNSHIPS, 2);
            edited.setAttribute(StudentProfile.PROJECTS, 3);
            double before = app.predictPlacement(original).getProbability();

            SimulationResult result = app.simulateWhatIf(original, edited);

            assertEquals(before, result.getOriginalProbability(), 1e-9);
            assertEquals(app.predictPlacement(edited).getProbability(), result.getModifiedProbability(), 1e-9);
            assertEquals(2, result.getScenarios().size());
            for (SimulationScenario s : result.getScenarios()) {
                assertEquals(s.getPlacementProbability() - result.getOriginalProbability(), s.getDifference(), 1e-9);
            }
            // The existing model is used, not retrained: the same profile still gets the same probability
            assertEquals(before, app.predictPlacement(original).getProbability(), 1e-9);
        }

        @Test
        @DisplayName("Invalid edited value")
        void invalidEditedValue() {
            StudentProfile original = TestData.profile("4");
            StudentProfile edited = original.copy();
            edited.setAttribute(StudentProfile.INTERNSHIPS, -1);

            assertThrows(IllegalArgumentException.class, () -> app.simulateWhatIf(original, edited));
        }

        @Test
        @DisplayName("No changes made")
        void noChangesMade() {
            StudentProfile original = TestData.profile("4");

            SimulationResult result = app.simulateWhatIf(original, original.copy());

            assertTrue(result.getScenarios().isEmpty());
            assertEquals(0.0, result.getTotalDifference(), 1e-9);
        }
    }

    // ------------------------------------------------------------------ Helpers

    private static String header() throws IOException {
        return bundledLines(0).get(0);
    }

    /** The header plus the first n student rows of the bundled dataset. */
    private static List<String> firstRows(int n) throws IOException {
        return bundledLines(n);
    }

    private static List<String> bundledLines(int rows) throws IOException {
        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                DataRepository.class.getResourceAsStream("/placementdata.csv"), StandardCharsets.UTF_8))) {
            for (int i = 0; i <= rows; i++) {
                lines.add(reader.readLine());
            }
        }
        return lines;
    }
}
