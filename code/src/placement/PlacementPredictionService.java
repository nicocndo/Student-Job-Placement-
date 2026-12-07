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

    public PredictionResult predict(StudentProfile profile) {
        double[] features = toFeatures(profile);
        return new PredictionResult(model.predictClass(features), model.predictProbability(features));
    }

    public double predictProbability(StudentProfile profile) {
        return model.predictProbability(toFeatures(profile));
    }

    /** Saves the model and its preprocessing settings. */
    public void saveModel(String path) throws IOException {
        if (!isReady()) {
            throw new IllegalStateException("No trained model to save.");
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
        if (!isReady()) {
            throw new IllegalStateException("No trained model. Train or load a model first.");
        }
        return preprocessor.transformProfile(profile);
    }
}
