package placement;

import java.io.IOException;

/** Uses a trained model to predict placement for a student. */
public class PlacementPredictionService {
    private final ModelRepository modelRepository;
    private final DataPreprocessor preprocessor;
    private PlacementModel model;

    public PlacementPredictionService() {
        this(new ModelRepository(), new DataPreprocessor());
    }

    public PlacementPredictionService(ModelRepository modelRepository, DataPreprocessor preprocessor) {
        this.modelRepository = modelRepository;
        this.preprocessor = preprocessor;
    }

    /** Service with a model that needs no scaling (convenient for tests). */
    public PlacementPredictionService(PlacementModel model) {
        this();
        this.model = model;
    }

    /** Uses this model; input is scaled with the given settings (null = no scaling). */
    public void setModel(PlacementModel model, PreprocessingConfig config) {
        this.model = model;
        preprocessor.setConfiguration(config);
    }

    public PlacementModel getModel() {
        return model;
    }

    public boolean isReady() {
        return model != null && model.isTrained();
    }

    /**
     * Predicts placement for a valid profile. The model is asked once for the probability;
     * the class is Placed (1) when the probability is at least 0.5.
     *
     * @throws IllegalArgumentException if the profile is missing or out of range
     * @throws ModelNotFoundException   if no trained model is available
     */
    public PredictionResult predict(StudentProfile profile) {
        double probability = predictProbability(profile);
        return new PredictionResult(probability >= 0.5 ? PlacementModel.PLACED : PlacementModel.NOT_PLACED, probability);
    }

    public double predictProbability(StudentProfile profile) {
        return model.predictProbability(toFeatures(profile));
    }

    /** Saves the model and its preprocessing settings. */
    public void saveModel(String path) throws IOException {
        if (!isReady()) {
            throw new ModelNotFoundException("No trained model to save.");
        }
        modelRepository.setModelPath(path);
        modelRepository.saveModel(model);
        modelRepository.saveConfig(preprocessor.getConfiguration());
    }

    /** Loads a model and its preprocessing settings. */
    public void loadModel(String path) throws IOException {
        modelRepository.setModelPath(path);
        PlacementModel loaded = modelRepository.loadModel();
        PreprocessingConfig config = modelRepository.loadPreprocessingConfig();
        setModel(loaded, config);
    }

    private double[] toFeatures(StudentProfile profile) {
        if (profile == null) {
            throw new IllegalArgumentException("Profile must not be null.");
        }
        profile.validate();
        if (!isReady()) {
            throw new ModelNotFoundException("No trained model is available, so the prediction cannot be performed.");
        }
        return preprocessor.transformProfile(profile);
    }
}
