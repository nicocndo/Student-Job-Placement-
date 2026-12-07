package placement;

/**
 * Training pipeline: validate -> 80/20 stratified split -> fit scaling on the training set
 * -> train the Random Forest -> evaluate on the test set.
 */
public class ModelTrainingService {
    public static final double TRAIN_RATIO = 0.8;
    public static final long DEFAULT_SEED = 42L;

    private final DataRepository dataRepository;
    private final DataPreprocessor preprocessor;
    private final ModelEvaluator evaluator;
    private RandomForestModel model;

    private int numberOfTrees = RandomForestModel.DEFAULT_NUM_TREES;
    private int maxDepth = RandomForestModel.DEFAULT_MAX_DEPTH;
    private long seed = DEFAULT_SEED;

    public ModelTrainingService() {
        this(new DataRepository(), new DataPreprocessor(), new ModelEvaluator());
    }

    public ModelTrainingService(DataRepository dataRepository, DataPreprocessor preprocessor,
                                ModelEvaluator evaluator) {
        this.dataRepository = dataRepository;
        this.preprocessor = preprocessor;
        this.evaluator = evaluator;
    }

    public void setParameters(int numberOfTrees, int maxDepth, long seed) {
        this.numberOfTrees = numberOfTrees;
        this.maxDepth = maxDepth;
        this.seed = seed;
    }

    public TrainingResult trainModel(Dataset dataset) {
        Dataset validData = preprocessor.validateData(dataset);
        if (validData.size() < 2) {
            throw new IllegalArgumentException("Not enough valid records to train a model.");
        }
        DataPreprocessor.DataSplit split = preprocessor.stratifiedSplit(validData, TRAIN_RATIO, seed);

        // Learn scaling from the training set only, then apply it to both sets
        Dataset train = preprocessor.fitTransform(split.getTrainingSet());
        Dataset test = preprocessor.transform(split.getTestSet());

        model = new RandomForestModel(numberOfTrees, maxDepth, RandomForestModel.DEFAULT_MIN_SAMPLES_SPLIT, seed);
        model.train(train);

        TrainingResult result = evaluator.evaluate(model, test);
        result.setTrainingSize(train.size());
        result.setPreprocessingConfig(preprocessor.getConfiguration());
        return result;
    }

    public DataRepository getDataRepository() { return dataRepository; }
    public DataPreprocessor getPreprocessor() { return preprocessor; }
    public ModelEvaluator getEvaluator() { return evaluator; }
    /** The most recently trained model (null before training). */
    public RandomForestModel getModel() { return model; }
}
