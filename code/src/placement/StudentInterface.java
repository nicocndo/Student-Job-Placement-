package placement;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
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
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.File;
import java.text.ParseException;
import java.util.concurrent.ExecutionException;

/**
 * Swing GUI. Run this class's main() to start the app.
 * Features: (1) train + predict, (2) recommendations, (3) What-If simulation.
 */
public class StudentInterface extends JFrame {
    private static final long serialVersionUID = 1L;
    private static final String DEFAULT_DATA_PATH = "code/data/placementdata.csv";
    private static final long SEED = 42L;

    private final PlacementController controller = new PlacementController();
    private StudentProfile currentProfile;

    // Training
    private final JTextField dataPathField = new JTextField(DEFAULT_DATA_PATH, 28);
    private final JSpinner treesSpinner = new JSpinner(new SpinnerNumberModel(RandomForestModel.DEFAULT_NUM_TREES, 1, 500, 1));
    private final JSpinner depthSpinner = new JSpinner(new SpinnerNumberModel(RandomForestModel.DEFAULT_MAX_DEPTH, 1, 30, 1));
    private final JButton trainButton = new JButton("Train Model");
    private final JLabel modelStatusLabel = new JLabel("No model yet. Click \"Train Model\" (or load a saved model).");
    private final JTextArea trainingSummaryArea = new JTextArea(6, 60);

    // Student profile inputs
    private final JSpinner gpaSpinner = new JSpinner(new SpinnerNumberModel(3.0, 0.0, 4.0, 0.05));
    private final JSpinner internshipsSpinner = new JSpinner(new SpinnerNumberModel(1, 0, 10, 1));
    private final JSpinner projectsSpinner = new JSpinner(new SpinnerNumberModel(2, 0, 10, 1));
    private final JSpinner workshopsSpinner = new JSpinner(new SpinnerNumberModel(1, 0, 10, 1));
    private final JSpinner softSkillsSpinner = new JSpinner(new SpinnerNumberModel(4.0, 0.0, 5.0, 0.1));
    private final JCheckBox extracurricularCheckBox = new JCheckBox("Yes");
    private final JCheckBox interviewPrepCheckBox = new JCheckBox("Yes");

    // Prediction tab
    private final JLabel predictionLabel = new JLabel("-");
    private final JProgressBar probabilityBar = new JProgressBar(0, 100);

    // Recommendation tab
    private final JTextArea recommendationsArea = new JTextArea(12, 50);

    // Simulation tab
    private final JComboBox<String> attributeCombo = new JComboBox<>(displayNames());
    private final JLabel baselineLabel = new JLabel(" ");
    private final DefaultTableModel simulationTableModel = new DefaultTableModel(
            new Object[]{"Value", "Placement Probability", "Change vs. Current"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    public StudentInterface() {
        super("Student Placement Prediction");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        add(buildTrainingPanel(), BorderLayout.NORTH);
        add(buildProfilePanel(), BorderLayout.WEST);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("1. Prediction", buildPredictionTab());
        tabs.addTab("2. Recommendations", buildRecommendationTab());
        tabs.addTab("3. What-If Simulation", buildSimulationTab());
        add(tabs, BorderLayout.CENTER);

        pack();
        setLocationRelativeTo(null);
    }

    // ------------------------------------------------------------------ Methods from the class diagram

    /** Runs prediction, recommendations and the What-If simulation for this profile. */
    public void submitProfile(StudentProfile profile) {
        currentProfile = profile;
        displayRecommendation(controller.getRecommendation(profile));
        if (controller.isModelReady()) {
            displayPredictionResult(controller.predictPlacement(profile));
            runSimulation();
        } else {
            predictionLabel.setText("Train or load a model first");
            baselineLabel.setText("Train or load a model first.");
        }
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
            text.append("Great profile! This student already meets every recommendation target.");
        } else {
            text.append("Suggested improvements:\n\n");
            int i = 1;
            for (String recommendation : result.getRecommendations()) {
                text.append(i++).append(". ").append(recommendation).append("\n\n");
            }
            text.append("Tip: use the What-If Simulation tab to see how each change affects the probability.");
        }
        recommendationsArea.setText(text.toString());
    }

    public void displaySimulationResult(SimulationResult result) {
        String attribute = selectedAttribute();
        baselineLabel.setText(String.format("Current %s = %s, current probability = %.0f%%",
                StudentProfile.displayName(attribute),
                StudentProfile.formatAttributeValue(attribute, currentProfile.getFeature(attribute)),
                result.getOriginalProbability() * 100));
        simulationTableModel.setRowCount(0);
        for (SimulationScenario s : result.getScenario()) {
            simulationTableModel.addRow(new Object[]{
                    StudentProfile.formatAttributeValue(attribute, s.getSimulatedValue()),
                    String.format("%.0f%%", s.getPlacementProbability() * 100),
                    String.format("%+.0f%%", s.getDifference() * 100)
            });
        }
    }

    // ------------------------------------------------------------------ Layout

    private JPanel buildTrainingPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createTitledBorder("Random Forest Model"));

        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton browseButton = new JButton("Browse...");
        JButton saveButton = new JButton("Save Model");
        JButton loadButton = new JButton("Load Model");
        row.add(new JLabel("Dataset CSV:"));
        row.add(dataPathField);
        row.add(browseButton);
        row.add(new JLabel("Trees:"));
        row.add(treesSpinner);
        row.add(new JLabel("Max depth:"));
        row.add(depthSpinner);
        row.add(trainButton);
        row.add(saveButton);
        row.add(loadButton);
        panel.add(row);

        JPanel statusRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        statusRow.add(modelStatusLabel);
        panel.add(statusRow);

        trainingSummaryArea.setEditable(false);
        trainingSummaryArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        panel.add(new JScrollPane(trainingSummaryArea));

        browseButton.addActionListener(e -> browseForDataset());
        trainButton.addActionListener(e -> trainModel());
        saveButton.addActionListener(e -> saveModel());
        loadButton.addActionListener(e -> loadModel());
        return panel;
    }

    private JPanel buildProfilePanel() {
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("GPA (0-4.0):"));
        form.add(gpaSpinner);
        form.add(new JLabel("Internships:"));
        form.add(internshipsSpinner);
        form.add(new JLabel("Projects:"));
        form.add(projectsSpinner);
        form.add(new JLabel("Workshops / Certifications:"));
        form.add(workshopsSpinner);
        form.add(new JLabel("Soft Skills Rating (0-5):"));
        form.add(softSkillsSpinner);
        form.add(new JLabel("Extracurricular Activities?"));
        form.add(extracurricularCheckBox);
        form.add(new JLabel("Interview Prep?"));
        form.add(interviewPrepCheckBox);

        JButton submitButton = new JButton("Submit Profile");
        submitButton.addActionListener(e -> submitProfile(readProfile()));
        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.CENTER));
        buttonRow.add(submitButton);

        JPanel content = new JPanel(new BorderLayout(5, 10));
        content.add(form, BorderLayout.NORTH);
        content.add(buttonRow, BorderLayout.CENTER);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBorder(BorderFactory.createTitledBorder("Student Profile"));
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

        panel.add(new JLabel("Enter a profile on the left and click \"Submit Profile\"."));
        panel.add(Box.createVerticalStrut(15));
        panel.add(new JLabel("Prediction:"));
        panel.add(predictionLabel);
        panel.add(Box.createVerticalStrut(10));
        panel.add(probabilityBar);
        panel.add(Box.createVerticalStrut(10));
        panel.add(new JLabel("Probability = share of the Random Forest's trees that vote \"Placed\"."));
        return panel;
    }

    private JPanel buildRecommendationTab() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        recommendationsArea.setEditable(false);
        recommendationsArea.setLineWrap(true);
        recommendationsArea.setWrapStyleWord(true);
        recommendationsArea.setText("Enter a profile on the left and click \"Submit Profile\".");
        panel.add(new JScrollPane(recommendationsArea), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildSimulationTab() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JButton simulateButton = new JButton("Run Simulation");
        simulateButton.addActionListener(e -> {
            currentProfile = readProfile();
            if (requireModel()) {
                runSimulation();
            }
        });

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controls.add(new JLabel("Attribute to change:"));
        controls.add(attributeCombo);
        controls.add(simulateButton);
        top.add(controls);
        JPanel info = new JPanel(new FlowLayout(FlowLayout.LEFT));
        info.add(baselineLabel);
        top.add(info);

        panel.add(top, BorderLayout.NORTH);
        panel.add(new JScrollPane(new JTable(simulationTableModel)), BorderLayout.CENTER);
        panel.add(new JLabel("The original profile is not changed and the model is not retrained."),
                BorderLayout.SOUTH);
        return panel;
    }

    // ------------------------------------------------------------------ Actions

    private void runSimulation() {
        displaySimulationResult(controller.simulatePlacement(currentProfile, selectedAttribute()));
    }

    /** The internal attribute name for the dropdown choice (the dropdown shows display names). */
    private String selectedAttribute() {
        return StudentProfile.FEATURE_NAMES[attributeCombo.getSelectedIndex()];
    }

    private static String[] displayNames() {
        String[] names = new String[StudentProfile.NUM_FEATURES];
        for (int i = 0; i < names.length; i++) {
            names[i] = StudentProfile.displayName(StudentProfile.FEATURE_NAMES[i]);
        }
        return names;
    }

    private void browseForDataset() {
        JFileChooser chooser = new JFileChooser(new File("."));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            dataPathField.setText(chooser.getSelectedFile().getPath());
        }
    }

    private void trainModel() {
        String path = dataPathField.getText().trim();
        int numTrees = (Integer) treesSpinner.getValue();
        int maxDepth = (Integer) depthSpinner.getValue();

        trainButton.setEnabled(false);
        modelStatusLabel.setText("Training... please wait.");

        // Train in the background so the window does not freeze
        new SwingWorker<TrainingResult, Void>() {
            @Override
            protected TrainingResult doInBackground() throws Exception {
                Dataset dataset = controller.loadDataset(path);
                return controller.trainModel(dataset, numTrees, maxDepth, SEED);
            }

            @Override
            protected void done() {
                trainButton.setEnabled(true);
                try {
                    TrainingResult result = get();
                    modelStatusLabel.setText(String.format("Model trained (%d trees). Test accuracy: %.1f%%",
                            numTrees, result.getAccuracy() * 100));
                    trainingSummaryArea.setText(result.getSummary());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    modelStatusLabel.setText("Training failed.");
                    showError("Training failed: " + e.getCause().getMessage());
                }
            }
        }.execute();
    }

    private void saveModel() {
        if (!requireModel()) {
            return;
        }
        JFileChooser chooser = new JFileChooser(new File("."));
        chooser.setSelectedFile(new File(ModelRepository.DEFAULT_MODEL_PATH));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                controller.saveModel(chooser.getSelectedFile().getPath());
                modelStatusLabel.setText("Model saved to " + chooser.getSelectedFile().getName());
            } catch (Exception e) {
                showError("Could not save model: " + e.getMessage());
            }
        }
    }

    private void loadModel() {
        JFileChooser chooser = new JFileChooser(new File("."));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                controller.loadModel(chooser.getSelectedFile().getPath());
                modelStatusLabel.setText("Model loaded from " + chooser.getSelectedFile().getName());
                trainingSummaryArea.setText("(Loaded model - evaluation metrics are shown only after training.)");
            } catch (Exception e) {
                showError("Could not load model: " + e.getMessage());
            }
        }
    }

    // ------------------------------------------------------------------ Helpers

    private StudentProfile readProfile() {
        JSpinner[] spinners = {gpaSpinner, internshipsSpinner, projectsSpinner, workshopsSpinner, softSkillsSpinner};
        for (JSpinner spinner : spinners) {
            try {
                spinner.commitEdit(); // use typed text even if the field still has focus
            } catch (ParseException ignored) {
                // invalid text: the spinner keeps its last valid value
            }
        }
        return new StudentProfile("GUI",
                ((Number) gpaSpinner.getValue()).doubleValue(),
                ((Number) internshipsSpinner.getValue()).intValue(),
                ((Number) projectsSpinner.getValue()).intValue(),
                ((Number) workshopsSpinner.getValue()).intValue(),
                ((Number) softSkillsSpinner.getValue()).doubleValue(),
                extracurricularCheckBox.isSelected(),
                interviewPrepCheckBox.isSelected(),
                false);
    }

    private boolean requireModel() {
        if (!controller.isModelReady()) {
            showError("Please train or load a model first.");
            return false;
        }
        return true;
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
}
