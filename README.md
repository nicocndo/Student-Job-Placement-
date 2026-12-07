# Student-Job-Placement-
A student job placement prediction system using Random Forest machine learning to predict placement probability, provide personalized improvement recommendations, and simulate how changes to a student's profile affect their placement chances.

CSCI 370 class project: plain Java 25, Swing GUI, JUnit 5 tests. No frameworks.

## Project layout

```
code/src/placement/   application code (package `placement`)
code/data/            placementdata.csv (Kaggle dataset, 10,000 students)
tests/src/placement/  JUnit 5 tests (same package as the classes they test)
pom.xml               Maven build file (only used to compile and to download JUnit)
```

The model uses 7 features to predict PlacementStatus (Placed / NotPlaced):
GPA, Internships, Projects, Workshops/Certifications, SoftSkillsRating,
ExtracurricularActivities (Yes/No) and PlacementTraining (Yes/No, shown in the app as
"Interview Prep"). Yes/No values are stored as 1/0. The CSV's other columns
(AptitudeTestScore, SSC_Marks, HSC_Marks) are ignored.

GPA uses the American 4.0 scale. The Kaggle CSV stores an Indian 10-point CGPA, which
`DataRepository` converts while loading (GPA = CGPA × 0.4, e.g. 8.0 → 3.2). The CSV file
itself is unchanged. The dataset's GPAs range from 2.6 to 3.64, so the model treats any GPA
below 2.6 like 2.6 and any GPA above 3.64 like 3.64.

## Requirements

- JDK 25 or newer (the Maven build targets Java 25)
- IntelliJ IDEA (Community is fine). It has Maven built in, so nothing else needs to be installed.

## Open in IntelliJ

1. **File > Open**, select the project folder (the one containing `pom.xml`), and choose
   **Open as Project**. If asked, trust the project.
2. Wait for IntelliJ to finish importing Maven (it downloads JUnit the first time).
   `code/src` shows up as a blue source folder and `tests/src` as a green test folder.
3. If IntelliJ asks for an SDK: **File > Project Structure > Project > SDK**, pick or download JDK 25+.

## Run the app

Open `code/src/placement/StudentInterface.java` and click the green ▶ next to `main`.

In the window:
1. **Train Model**: trains the Random Forest on `code/data/placementdata.csv`
   (80/20 stratified split, seed 42) and shows accuracy, precision, recall, F1 and the confusion matrix.
   Takes about a second. You can also **Save Model** / **Load Model** (saves `<name>` and
   `<name>.config`, the scaling settings; keep both files together).
2. Enter a student profile on the left and click **Submit Profile**.
3. Look at the tabs:
   - **Prediction**: Placed / Not Placed and the placement probability.
   - **Recommendations**: rule-based improvement tips.
   - **What-If Simulation**: pick an attribute, see the probability for each predefined value.
     Change the attribute and click **Run Simulation** to try another one.
     The original profile is not changed and the model is not retrained.

The app looks for the dataset relative to the project folder (IntelliJ's default working
directory). If you get "file not found", use **Browse...** to select the CSV.

## Run the tests

- In IntelliJ: right-click the `tests/src` folder > **Run 'All Tests'**.
- Or open the **Maven** tool window > Lifecycle > **test**.
- Command line (if Maven is installed): `mvn test`

The tests use a 20-record toy dataset (`tests/src/placement/TestData.java`) with a fixed
seed, so results are the same on every run.

## Main classes

The code follows the structural UML class diagram. `DecisionTree` and `BootstrapSampler`
are extra helper classes used inside `RandomForestModel`.

| Class | Role |
|---|---|
| `StudentInterface` | Swing GUI (has `main`): `submitProfile`, `displayPredictionResult`, `displayRecommendation`, `displaySimulationResult` |
| `PlacementController` | Connects the GUI to the services: `trainModel`, `predictPlacement`, `getRecommendation`, `simulatePlacement` |
| `DataRepository` | Loads the CSV, serves training data (`getTrainingDataset`, `get...TrainingData`) |
| `DataPreprocessor` | `validateData`, `stratifiedSplit` (80/20, seeded), `fit` / `transform` / `fitTransform` / `transformWithPipeline` (min-max scaling) |
| `ModelTrainingService` | Validate → split → scale → train → evaluate |
| `PlacementModel` / `RandomForestModel` | Interface and implementation: bootstrap samples, random feature subsets, majority vote |
| `DecisionTree` | Gini impurity, `findBestSplit`, `buildTree`, `predict` |
| `BootstrapSampler` | Sampling with replacement (seeded) |
| `ModelEvaluator` | Confusion matrix, accuracy, precision, recall, F1 |
| `PlacementPredictionService` | Scales the input and predicts placement + probability |
| `RecommendationService` / `RecommendationRule` | Rule-based recommendations (attribute, operator, threshold, suggestion) |
| `PlacementSimulationService` / `SimulationConfiguration` | What-If simulation (`simulate`, `simulateMultiple`) |
| `ModelRepository` | Save / load a trained model and its `PreprocessingConfig` |
| `Dataset`, `PreprocessingConfig`, `Scaler`, `Encoder` | Supporting types used in the diagram's signatures |
| `StudentProfile`, `PredictionResult`, `RecommendationResult`, `SimulationResult`, `SimulationScenario`, `TrainingResult` | Data classes |
