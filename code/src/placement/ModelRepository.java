package placement;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

/**
 * Saves a trained model and its preprocessing settings, and loads them back
 * (Java serialization). The model goes to modelPath, the settings to modelPath + ".config".
 */
public class ModelRepository {
    public static final String DEFAULT_MODEL_PATH = "placement.model";
    private static final String CONFIG_SUFFIX = ".config";

    private String modelPath;

    public ModelRepository() {
        this(DEFAULT_MODEL_PATH);
    }

    public ModelRepository(String modelPath) {
        this.modelPath = modelPath;
    }

    public String getModelPath() { return modelPath; }
    public void setModelPath(String modelPath) { this.modelPath = modelPath; }

    public void saveModel(PlacementModel model) throws IOException {
        if (model == null || !model.isTrained()) {
            throw new IllegalArgumentException("Only a trained model can be saved.");
        }
        write(model, modelPath);
    }

    public void saveConfig(PreprocessingConfig config) throws IOException {
        write(config == null ? new PreprocessingConfig() : config, modelPath + CONFIG_SUFFIX);
    }

    public PlacementModel loadModel() throws IOException {
        return read(modelPath, PlacementModel.class);
    }

    public PreprocessingConfig loadPreprocessingConfig() throws IOException {
        return read(modelPath + CONFIG_SUFFIX, PreprocessingConfig.class);
    }

    private static void write(Object obj, String path) throws IOException {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(path))) {
            out.writeObject(obj);
        }
    }

    private static <T> T read(String path, Class<T> type) throws IOException {
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(path))) {
            Object obj = in.readObject();
            if (!type.isInstance(obj)) {
                throw new IOException("File " + path + " does not contain a " + type.getSimpleName());
            }
            return type.cast(obj);
        } catch (ClassNotFoundException e) {
            throw new IOException("Could not read " + path + ": " + e.getMessage(), e);
        }
    }
}
