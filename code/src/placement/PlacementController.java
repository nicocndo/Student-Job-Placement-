package placement;

import java.io.IOException;

/** Connects the GUI to the services. The GUI only talks to this class. */
public class PlacementController {
    private final ModelTrainingService trainingService;
    private final PlacementPredictionService predictionService;
    private final RecommendationService recommendationService;
    private final PlacementSimulationService simulationService;

    public PlacementController() {
        this.trainingService = new ModelTrainingService();
        this.predictionService = new PlacementPredictionService();
        this.recommendationService = new RecommendationService();
        this.simulationService = new PlacementSimulationService(predictionService);
    }

    /** Loads the CSV file through the DataRepository. */
    public Dataset loadDataset(String csvPath) throws IOException {
        return trainingService.getDataRepository().loadDataset(csvPath);
    }

    /**
     * Loads the dataset bundled with the app and trains with the default settings
     * (50 trees, depth 8, seed 42). The GUI calls this once at startup.
     */
    public TrainingResult trainDefaultModel() throws IOException {
        Dataset dataset = trainingService.getDataRepository().loadDefaultDataset();
        return trainModel(dataset, RandomForestModel.DEFAULT_NUM_TREES, RandomForestModel.DEFAULT_MAX_DEPTH,
                ModelTrainingService.DEFAULT_SEED);
    }

    /** Trains with the default settings (50 trees, depth 8, seed 42). */
    public TrainingResult trainModel(Dataset dataset) {
        TrainingResult result = trainingService.trainModel(dataset);
        predictionService.setModel(result.getModel(), result.getPreprocessingConfig());
        return result;
    }

    public TrainingResult trainModel(Dataset dataset, int numberOfTrees, int maxDepth, long seed) {
        trainingService.setParameters(numberOfTrees, maxDepth, seed);
        return trainModel(dataset);
    }

    public boolean isModelReady() {
        return predictionService.isReady();
    }

    public PredictionResult predictPlacement(StudentProfile profile) {
        return predictionService.predict(profile);
    }

    public RecommendationResult getRecommendation(StudentProfile profile) {
        return recommendationService.generateRecommendations(profile);
    }

    /** What-If: tries the predefined values of one attribute (the profile is not changed). */
    public SimulationResult simulatePlacement(StudentProfile profile, String attribute) {
        return simulationService.simulate(profile, attribute);
    }

    /** What-If: compares the student's profile with an edited copy (neither is changed). */
    public SimulationResult simulateWhatIf(StudentProfile original, StudentProfile edited) {
        return simulationService.simulateWhatIf(original, edited);
    }

    public void saveModel(String path) throws IOException {
        predictionService.saveModel(path);
    }

    public void loadModel(String path) throws IOException {
        predictionService.loadModel(path);
    }
}
