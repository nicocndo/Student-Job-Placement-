package placement;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.text.ParseException;
import java.util.concurrent.ExecutionException;

/**
 * Swing GUI. Run this class's main() to start the app.
 * The model trains automatically at startup on the dataset bundled with the app.
 * Features: (1) predict placement, (2) recommendations,
 * (3) What-If: edit the profile and compare, or try predefined values of one attribute.
 */
public class StudentInterface extends JFrame {
    private static final long serialVersionUID = 1L;

    private final PlacementController controller = new PlacementController();
    private StudentProfile currentProfile;

    // Status
    private final JLabel statusLabel = new JLabel("Getting ready: training the model...");

    // Student's profile
    private final ProfileForm profileForm = new ProfileForm();
    private final JButton submitButton = new JButton("Submit Profile");

    // Prediction tab
    private final JLabel predictionLabel = new JLabel("-");
    private final JProgressBar probabilityBar = new JProgressBar(0, 100);

    // Recommendation tab
    private final JTextArea recommendationsArea = new JTextArea(12, 50);

    // What-If tab, part 1: edit my profile
    private final ProfileForm whatIfForm = new ProfileForm();
    private final JButton runWhatIfButton = new JButton("Run What-If");
    private final JLabel originalLabel = new JLabel("-");
    private final JLabel whatIfLabel = new JLabel("-");
    private final JLabel changeLabel = new JLabel(" ");
    private final JProgressBar originalBar = new JProgressBar(0, 100);
    private final JProgressBar whatIfBar = new JProgressBar(0, 100);
    private final DefaultTableModel changesTableModel = readOnlyTable(
            "What changed", "Your value", "What-If value", "Probability with only this change", "Effect");

    // What-If tab, part 2: try predefined values of one attribute
    private final JComboBox<String> attributeCombo = new JComboBox<>(displayNames());
    private final JButton tryValuesButton = new JButton("Try Values");
    private final JLabel tryValuesLabel = new JLabel("Submit your profile, pick an attribute, then click \"Try Values\".");
    private final DefaultTableModel tryValuesTableModel = readOnlyTable("Value", "Predicted", "Probability", "Change vs. Your Profile");

    public StudentInterface() {
        super("Student Placement Prediction");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        JPanel statusRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        statusRow.setBorder(BorderFactory.createEmptyBorder(6, 8, 0, 8));
        statusRow.add(statusLabel);
        add(statusRow, BorderLayout.NORTH);
        add(buildProfilePanel(), BorderLayout.WEST);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("1. Prediction", buildPredictionTab());
        tabs.addTab("2. Recommendations", buildRecommendationTab());
        tabs.addTab("3. What-If", buildWhatIfTab());
        add(tabs, BorderLayout.CENTER);

        submitButton.setEnabled(false);
        runWhatIfButton.setEnabled(false);
        tryValuesButton.setEnabled(false);
        pack();
        setLocationRelativeTo(null);
        trainModelInBackground();
    }

    // ------------------------------------------------------------------ Methods from the class diagram

    /** Validates the profile, then runs recommendations and prediction and starts the What-If from it. */
    public void submitProfile(StudentProfile profile) {
        try {
            profile.validate();
        } catch (IllegalArgumentException e) {
            showError("Please check your profile: " + e.getMessage());
            return;
        }
        currentProfile = profile;
        displayRecommendation(controller.getRecommendation(profile));
        if (controller.isModelReady()) {
            displayPredictionResult(controller.predictPlacement(profile));
        } else {
            predictionLabel.setText("The model is still training...");
        }
        // The What-If starts from the submitted profile; the student then edits this copy
        whatIfForm.fill(profile);
        clearWhatIfResults("Change any values on the left, then click \"Run What-If\".");
        tryValuesTableModel.setRowCount(0);
        tryValuesLabel.setText("Pick an attribute and click \"Try Values\".");
    }

    public void displayPredictionResult(PredictionResult result) {
        int percent = (int) Math.round(result.getProbability() * 100);
        predictionLabel.setText(result.getLabel());
        probabilityBar.setValue(percent);
        probabilityBar.setString("Placement probability: " + percent + "%");
    }

    public void displayRecommendation(RecommendationResult result) {
        StringBuilder text = new StringBuilder();
        if (!result.hasRecommendations()) {
            text.append("Keep up the good work! No improvement recommendations were identified for your profile.");
        } else {
            text.append("Suggested improvements:\n\n");
            for (int i = 0; i < result.getRecommendations().size(); i++) {
                text.append(i + 1).append(". ").append(result.getRecommendations().get(i))
                        .append("\n   (").append(result.getDetails().get(i)).append(")\n\n");
            }
            text.append("Tip: try these changes in the What-If tab to see how much each one helps.");
        }
        recommendationsArea.setText(text.toString());
    }

    /** Shows the original vs. edited probability and the effect of each single change. */
    public void displaySimulationResult(SimulationResult result) {
        showProbability(originalLabel, originalBar, result.getOriginalProbability());
        showProbability(whatIfLabel, whatIfBar, result.getModifiedProbability());
        changesTableModel.setRowCount(0);
        if (result.getScenarios().isEmpty()) {
            changeLabel.setText("No values were changed. Edit the What-If profile first.");
            return;
        }
        changeLabel.setText(String.format("Change: %+.0f percentage points", result.getTotalDifference() * 100));
        for (SimulationScenario s : result.getScenarios()) {
            String attribute = s.getAttribute();
            changesTableModel.addRow(new Object[]{
                    StudentProfile.displayName(attribute),
                    StudentProfile.formatAttributeValue(attribute, currentProfile.getFeature(attribute)),
                    StudentProfile.formatAttributeValue(attribute, s.getSimulatedValue()),
                    String.format("%.0f%%", s.getPlacementProbability() * 100),
                    String.format("%+.0f%%", s.getDifference() * 100)
            });
        }
    }

    // ------------------------------------------------------------------ Layout

    private JPanel buildProfilePanel() {
        submitButton.addActionListener(e -> submitProfile(profileForm.read("GUI")));
        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.CENTER));
        buttonRow.add(submitButton);

        JPanel content = new JPanel(new BorderLayout(5, 10));
        content.add(profileForm.panel(), BorderLayout.NORTH);
        content.add(buttonRow, BorderLayout.CENTER);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBorder(BorderFactory.createTitledBorder("Your Profile"));
        wrapper.add(content, BorderLayout.NORTH);
        return wrapper;
    }

    private JPanel buildPredictionTab() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        predictionLabel.setFont(predictionLabel.getFont().deriveFont(Font.BOLD, 22f));
        probabilityBar.setStringPainted(true);
        probabilityBar.setString("Placement probability");

        panel.add(new JLabel("Enter your profile on the left and click \"Submit Profile\"."));
        panel.add(Box.createVerticalStrut(15));
        panel.add(new JLabel("Prediction:"));
        panel.add(predictionLabel);
        panel.add(Box.createVerticalStrut(10));
        panel.add(probabilityBar);
        panel.add(Box.createVerticalStrut(10));
        panel.add(new JLabel("Probability = the Random Forest trees' average; 50% or more means \"Placed\"."));
        return panel;
    }

    private JPanel buildRecommendationTab() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        recommendationsArea.setEditable(false);
        recommendationsArea.setLineWrap(true);
        recommendationsArea.setWrapStyleWord(true);
        recommendationsArea.setText("Enter your profile on the left and click \"Submit Profile\".");
        panel.add(new JScrollPane(recommendationsArea), BorderLayout.CENTER);
        return panel;
    }

    private JTabbedPane buildWhatIfTab() {
        JTabbedPane whatIfTabs = new JTabbedPane();
        whatIfTabs.addTab("Edit My Profile", buildEditProfilePanel());
        whatIfTabs.addTab("Try Values for One Attribute", buildTryValuesPanel());
        return whatIfTabs;
    }

    private JPanel buildEditProfilePanel() {
        runWhatIfButton.addActionListener(e -> runWhatIf());
        JButton resetButton = new JButton("Reset to My Profile");
        resetButton.addActionListener(e -> {
            if (currentProfile != null) {
                whatIfForm.fill(currentProfile);
                clearWhatIfResults("Reset. Change any values, then click \"Run What-If\".");
            }
        });
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER));
        buttons.add(resetButton);
        buttons.add(runWhatIfButton);
        JPanel formContent = new JPanel(new BorderLayout(5, 10));
        formContent.add(whatIfForm.panel(), BorderLayout.NORTH);
        formContent.add(buttons, BorderLayout.CENTER);
        JPanel left = new JPanel(new BorderLayout());
        left.setBorder(BorderFactory.createTitledBorder("What-If Profile (edit me)"));
        left.add(formContent, BorderLayout.NORTH);

        originalBar.setStringPainted(true);
        whatIfBar.setStringPainted(true);
        Font big = originalLabel.getFont().deriveFont(Font.BOLD, 16f);
        originalLabel.setFont(big);
        whatIfLabel.setFont(big);
        changeLabel.setFont(big);
        JPanel compare = new JPanel(new GridLayout(0, 1, 4, 4));
        compare.add(new JLabel("Your profile:"));
        compare.add(originalLabel);
        compare.add(originalBar);
        compare.add(new JLabel("What-If profile:"));
        compare.add(whatIfLabel);
        compare.add(whatIfBar);
        compare.add(changeLabel);

        JPanel right = new JPanel(new BorderLayout(5, 10));
        right.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 4));
        right.add(compare, BorderLayout.NORTH);
        right.add(new JScrollPane(new JTable(changesTableModel)), BorderLayout.CENTER);
        right.add(new JLabel("<html>Changes can work together, so the total can be bigger than the single effects added up.<br>"
                + "Your own profile is not changed and the model is not retrained.</html>"), BorderLayout.SOUTH);

        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        panel.add(left, BorderLayout.WEST);
        panel.add(right, BorderLayout.CENTER);
        clearWhatIfResults("Submit your profile first; it will be copied here for you to edit.");
        return panel;
    }

    private JPanel buildTryValuesPanel() {
        tryValuesButton.addActionListener(e -> runTryValues());
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controls.add(new JLabel("Attribute:"));
        controls.add(attributeCombo);
        controls.add(tryValuesButton);
        JPanel top = new JPanel(new GridLayout(0, 1));
        top.add(controls);
        top.add(tryValuesLabel);

        JPanel panel = new JPanel(new BorderLayout(5, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        panel.add(top, BorderLayout.NORTH);
        panel.add(new JScrollPane(new JTable(tryValuesTableModel)), BorderLayout.CENTER);
        panel.add(new JLabel("Each row changes only that one attribute on a copy of your profile; the model is not retrained."),
                BorderLayout.SOUTH);
        return panel;
    }

    // ------------------------------------------------------------------ Actions

    /**
     * Trains on the bundled dataset in the background so the window opens right away.
     * The model is still evaluated (ModelEvaluator); the scores are just not shown to the user.
     */
    private void trainModelInBackground() {
        new SwingWorker<TrainingResult, Void>() {
            @Override
            protected TrainingResult doInBackground() throws Exception {
                return controller.trainDefaultModel();
            }

            @Override
            protected void done() {
                try {
                    get(); // throws if training failed
                    statusLabel.setText("Ready. Enter your profile and click \"Submit Profile\".");
                    submitButton.setEnabled(true);
                    runWhatIfButton.setEnabled(true);
                    tryValuesButton.setEnabled(true);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    statusLabel.setText("Could not train the model.");
                    showError("Could not train the model: " + e.getCause().getMessage());
                }
            }
        }.execute();
    }

    private void runWhatIf() {
        if (currentProfile == null) {
            // Nothing submitted yet: use the profile on the left as the starting point
            submitProfile(profileForm.read("GUI"));
            return;
        }
        displaySimulationResult(controller.simulateWhatIf(currentProfile, whatIfForm.read("What-If")));
    }

    private void runTryValues() {
        if (currentProfile == null) {
            submitProfile(profileForm.read("GUI"));
            if (currentProfile == null) {
                return;
            }
        }
        String attribute = StudentProfile.FEATURE_NAMES[attributeCombo.getSelectedIndex()];
        tryValuesTableModel.setRowCount(0);
        try {
            SimulationResult result = controller.simulatePlacement(currentProfile, attribute);
            tryValuesLabel.setText(String.format("Your %s is %s: %.0f%% placement probability.",
                    StudentProfile.displayName(attribute),
                    StudentProfile.formatAttributeValue(attribute, currentProfile.getFeature(attribute)),
                    result.getOriginalProbability() * 100));
            for (SimulationScenario s : result.getScenarios()) {
                tryValuesTableModel.addRow(new Object[]{
                        StudentProfile.formatAttributeValue(attribute, s.getSimulatedValue()),
                        s.getPlacementProbability() >= 0.5 ? "Placed" : "Not Placed",
                        String.format("%.0f%%", s.getPlacementProbability() * 100),
                        String.format("%+.0f%%", s.getDifference() * 100)
                });
            }
        } catch (IllegalStateException e) {
            tryValuesLabel.setText(e.getMessage());
        }
    }

    // ------------------------------------------------------------------ Helpers

    private void clearWhatIfResults(String message) {
        originalLabel.setText(currentProfile == null ? "-" : " ");
        whatIfLabel.setText("-");
        originalBar.setValue(0);
        originalBar.setString(" ");
        whatIfBar.setValue(0);
        whatIfBar.setString(" ");
        changeLabel.setText(message);
        changesTableModel.setRowCount(0);
        if (currentProfile != null && controller.isModelReady()) {
            showProbability(originalLabel, originalBar, controller.predictPlacement(currentProfile).getProbability());
        }
    }

    private static void showProbability(JLabel label, JProgressBar bar, double probability) {
        int percent = (int) Math.round(probability * 100);
        label.setText(String.format("%d%% - %s", percent, probability >= 0.5 ? "Placed" : "Not Placed"));
        bar.setValue(percent);
        bar.setString(percent + "%");
    }

    private static DefaultTableModel readOnlyTable(String... columns) {
        return new DefaultTableModel(columns, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private static String[] displayNames() {
        String[] names = new String[StudentProfile.NUM_FEATURES];
        for (int i = 0; i < names.length; i++) {
            names[i] = StudentProfile.displayName(StudentProfile.FEATURE_NAMES[i]);
        }
        return names;
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // fall back to the default look and feel
        }
        SwingUtilities.invokeLater(() -> new StudentInterface().setVisible(true));
    }

    // ------------------------------------------------------------------ Profile form

    /**
     * The 7 profile inputs, limited to the dataset's ranges.
     * Used twice: for the student's profile and for the What-If copy.
     */
    private static class ProfileForm {
        private final JSpinner gpaSpinner = new JSpinner(new SpinnerNumberModel(3.0, StudentProfile.MIN_GPA, StudentProfile.MAX_GPA, 0.02));
        private final JSpinner internshipsSpinner = new JSpinner(new SpinnerNumberModel(1, 0, StudentProfile.MAX_INTERNSHIPS, 1));
        private final JSpinner projectsSpinner = new JSpinner(new SpinnerNumberModel(2, 0, StudentProfile.MAX_PROJECTS, 1));
        private final JSpinner workshopsSpinner = new JSpinner(new SpinnerNumberModel(1, 0, StudentProfile.MAX_WORKSHOPS, 1));
        private final JSpinner softSkillsSpinner = new JSpinner(new SpinnerNumberModel(4.0, StudentProfile.MIN_SOFT_SKILLS, StudentProfile.MAX_SOFT_SKILLS, 0.1));
        private final JCheckBox extracurricularCheckBox = new JCheckBox("Yes");
        private final JCheckBox interviewPrepCheckBox = new JCheckBox("Yes");

        JPanel panel() {
            JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
            form.add(new JLabel(String.format("GPA (%s-%s):", StudentProfile.formatValue(StudentProfile.MIN_GPA), StudentProfile.formatValue(StudentProfile.MAX_GPA))));
            form.add(gpaSpinner);
            form.add(new JLabel("Internships (0-" + StudentProfile.MAX_INTERNSHIPS + "):"));
            form.add(internshipsSpinner);
            form.add(new JLabel("Projects (0-" + StudentProfile.MAX_PROJECTS + "):"));
            form.add(projectsSpinner);
            form.add(new JLabel("Workshops / Certifications (0-" + StudentProfile.MAX_WORKSHOPS + "):"));
            form.add(workshopsSpinner);
            form.add(new JLabel(String.format("Soft Skills Rating (%s-%s):", StudentProfile.formatValue(StudentProfile.MIN_SOFT_SKILLS), StudentProfile.formatValue(StudentProfile.MAX_SOFT_SKILLS))));
            form.add(softSkillsSpinner);
            form.add(new JLabel("Extracurricular Activities?"));
            form.add(extracurricularCheckBox);
            form.add(new JLabel("Interview Prep?"));
            form.add(interviewPrepCheckBox);
            return form;
        }

        StudentProfile read(String id) {
            JSpinner[] spinners = {gpaSpinner, internshipsSpinner, projectsSpinner, workshopsSpinner, softSkillsSpinner};
            for (JSpinner spinner : spinners) {
                try {
                    spinner.commitEdit(); // use typed text even if the field still has focus
                } catch (ParseException ignored) {
                    // invalid text: the spinner keeps its last valid value
                }
            }
            return new StudentProfile(id,
                    ((Number) gpaSpinner.getValue()).doubleValue(),
                    ((Number) internshipsSpinner.getValue()).intValue(),
                    ((Number) projectsSpinner.getValue()).intValue(),
                    ((Number) workshopsSpinner.getValue()).intValue(),
                    ((Number) softSkillsSpinner.getValue()).doubleValue(),
                    extracurricularCheckBox.isSelected(),
                    interviewPrepCheckBox.isSelected(),
                    false);
        }

        void fill(StudentProfile p) {
            gpaSpinner.setValue(p.getGpa());
            internshipsSpinner.setValue(p.getInternships());
            projectsSpinner.setValue(p.getProjects());
            workshopsSpinner.setValue(p.getWorkshops());
            softSkillsSpinner.setValue(p.getSoftSkillsRating());
            extracurricularCheckBox.setSelected(p.hasExtracurricularActivities());
            interviewPrepCheckBox.setSelected(p.hasPlacementTraining());
        }
    }
}
