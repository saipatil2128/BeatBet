package com.beatbet.ml;

import com.beatbet.exception.DatasetLoadException;
import com.beatbet.exception.ModelNotTrainedException;
import com.beatbet.model.SpotifySongRecord;
import com.beatbet.util.DataNormalizer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import weka.classifiers.Evaluation;
import weka.classifiers.functions.LinearRegression;
import weka.core.Attribute;
import weka.core.DenseInstance;
import weka.core.Instance;
import weka.core.Instances;
import weka.core.SerializationHelper;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.DoubleSummaryStatistics;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Core ML engine wrapping Weka's LinearRegression classifier.
 *
 * === ML PIPELINE ===
 * 1. Convert List<SpotifySongRecord> → Weka Instances
 * 2. Normalize features via Min-Max scaling
 * 3. Train LinearRegression on normalized data
 * 4. Evaluate model accuracy (cross-validation)
 * 5. Serialize trained model to disk
 * 6. Deserialize model at runtime for predictions
 *
 * === FEATURES USED ===
 * - tempo       : Track speed in BPM (normalized 0–1)
 * - energy      : Perceptual intensity (already 0–1)
 * - danceability: How suitable for dancing (already 0–1)
 * - valence     : Musical positiveness (already 0–1)
 *
 * === TARGET ===
 * - popularity  : Spotify popularity score (0–100), treated as continuous
 */
@Slf4j
@Component
public class WekaModelEngine {

    // Feature attribute names — must match column order in Weka Instances
    private static final String ATTR_TEMPO         = "tempo";
    private static final String ATTR_ENERGY        = "energy";
    private static final String ATTR_DANCEABILITY  = "danceability";
    private static final String ATTR_VALENCE       = "valence";
    private static final String ATTR_POPULARITY    = "popularity"; // Target (class attribute)

    // Trained model (held in memory after training or loading from disk)
    private LinearRegression trainedModel;

    // Normalization parameters computed from training data
    private Map<String, DataNormalizer.NormParams> normParams = new HashMap<>();

    // Flag indicating whether a model is ready for predictions
    private boolean modelReady = false;

    // =========================================================================
    // PUBLIC API
    // =========================================================================

    /**
     * Trains a LinearRegression model on the provided Spotify song records.
     *
     * @param records   list of training records from CSV
     * @return          Weka Evaluation object with accuracy metrics
     */
    public Evaluation trainModel(List<SpotifySongRecord> records) throws Exception {
        log.info("Starting model training on {} records...", records.size());

        // Step 1: Compute normalization parameters from training data
        computeNormalizationParams(records);

        // Step 2: Convert records to Weka Instances
        Instances trainingData = buildWekaInstances(records, true);

        // Step 3: Configure and train LinearRegression
        //   - Ridge = 1.0e-8 : L2 regularization to prevent overfitting
        //   - eliminateColinearAttributes = true : removes redundant features
        LinearRegression model = new LinearRegression();
        model.setRidge(1.0e-8);
        model.setEliminateColinearAttributes(true);
        model.buildClassifier(trainingData);

        log.info("LinearRegression model trained successfully.");
        log.debug("Model coefficients: {}", model);

        // Step 4: Cross-validation evaluation (10-fold)
        //   This gives a realistic accuracy estimate on unseen data
        Evaluation evaluation = new Evaluation(trainingData);
        evaluation.crossValidateModel(model, trainingData, 10, new Random(42));

        log.info("Cross-validation complete. Correlation: {:.4f}, MAE: {:.4f}, RMSE: {:.4f}",
                evaluation.correlationCoefficient(),
                evaluation.meanAbsoluteError(),
                evaluation.rootMeanSquaredError());

        // Step 5: Store model in memory
        this.trainedModel = model;
        this.modelReady = true;

        return evaluation;
    }

    /**
     * Serializes the trained model to a file.
     *
     * @param modelFilePath  absolute or relative path where model should be saved
     */
    public void saveModel(String modelFilePath) throws Exception {
        requireTrainedModel();

        // Ensure parent directories exist
        File modelFile = new File(modelFilePath);
        File parentDir = modelFile.getParentFile();
        if (parentDir != null && !parentDir.exists()) {
            boolean created = parentDir.mkdirs();
            log.debug("Created model directories: {} (success={})", parentDir.getAbsolutePath(), created);
        }

        // Weka serializes both the model AND the normalization params together
        SerializationHelper.writeAll(modelFilePath, new Object[]{trainedModel, normParams});

        log.info("Model saved to: {}", modelFile.getAbsolutePath());
    }

    /**
     * Loads a previously saved model from disk.
     * After successful load, the engine is ready for predictions.
     *
     * @param modelFilePath  path to the saved model file
     */
    @SuppressWarnings("unchecked")
    public void loadModel(String modelFilePath) throws Exception {
        File modelFile = new File(modelFilePath);
        if (!modelFile.exists()) {
            throw new ModelNotTrainedException(
                    "No trained model found at: " + modelFile.getAbsolutePath() +
                    ". Please call POST /api/train first."
            );
        }

        log.info("Loading model from: {}", modelFile.getAbsolutePath());

        Object[] loaded = SerializationHelper.readAll(modelFilePath);
        this.trainedModel = (LinearRegression) loaded[0];
        this.normParams   = (Map<String, DataNormalizer.NormParams>) loaded[1];
        this.modelReady   = true;

        log.info("Model loaded successfully. Ready for predictions.");
    }

    /**
     * Runs prediction on a single set of song features.
     *
     * @param tempo         tempo in BPM
     * @param energy        energy level (0–1)
     * @param danceability  danceability (0–1)
     * @param valence       valence (0–1)
     * @return  predicted popularity score (0–100)
     */
    public double predict(double tempo, double energy, double danceability, double valence) throws Exception {
        requireTrainedModel();

        // Build Weka Instances structure (schema only, no training data)
        Instances schema = buildSchemaInstances();

        // Normalize input features using training-time normalization params
        double normTempo        = normalize(ATTR_TEMPO,        tempo);
        double normEnergy       = normalize(ATTR_ENERGY,       energy);
        double normDanceability = normalize(ATTR_DANCEABILITY, danceability);
        double normValence      = normalize(ATTR_VALENCE,      valence);

        log.debug("Normalized features — tempo: {:.3f}, energy: {:.3f}, dance: {:.3f}, valence: {:.3f}",
                normTempo, normEnergy, normDanceability, normValence);

        // Create a Weka Instance with the normalized features
        Instance instance = new DenseInstance(5); // 4 features + 1 class (target)
        instance.setDataset(schema);
        instance.setValue(schema.attribute(ATTR_TEMPO),        normTempo);
        instance.setValue(schema.attribute(ATTR_ENERGY),       normEnergy);
        instance.setValue(schema.attribute(ATTR_DANCEABILITY), normDanceability);
        instance.setValue(schema.attribute(ATTR_VALENCE),      normValence);
        instance.setClassMissing(); // Target is what we want to predict

        // Run prediction — returns a raw score on the normalized popularity scale
        double rawPrediction = trainedModel.classifyInstance(instance);

        // Clamp the result to [0, 100] range (Linear Regression can extrapolate)
        double clampedScore = Math.max(0.0, Math.min(100.0, rawPrediction));

        log.debug("Raw prediction: {:.4f}, Clamped: {:.4f}", rawPrediction, clampedScore);

        return clampedScore;
    }

    /**
     * Returns true if a model is loaded and ready for predictions.
     */
    public boolean isModelReady() {
        return modelReady;
    }

    // =========================================================================
    // PRIVATE HELPERS
    // =========================================================================

    /**
     * Converts a list of SpotifySongRecords into Weka Instances for training.
     * Features are normalized using pre-computed normalization params.
     *
     * @param records  list of song records
     * @param forTraining  if true, populates data rows; if false, returns empty schema
     */
    private Instances buildWekaInstances(List<SpotifySongRecord> records, boolean forTraining) {
        ArrayList<Attribute> attributes = buildAttributes();
        Instances instances = new Instances("SpotifyDataset", attributes, records.size());
        instances.setClassIndex(attributes.size() - 1); // popularity is the target

        if (forTraining) {
            // Use streams to add each record as a Weka Instance
            records.stream()
                    .filter(r -> r.getPopularity() != null
                              && r.getTempo() != null
                              && r.getEnergy() != null
                              && r.getDanceability() != null
                              && r.getValence() != null)
                    .forEach(record -> {
                        // Normalize each feature
                        double nTempo        = normalize(ATTR_TEMPO,        record.getTempo());
                        double nEnergy       = normalize(ATTR_ENERGY,       record.getEnergy());
                        double nDanceability = normalize(ATTR_DANCEABILITY, record.getDanceability());
                        double nValence      = normalize(ATTR_VALENCE,      record.getValence());
                        // Normalize popularity (target) to [0, 1] scale
                        double nPopularity   = record.getPopularity() / 100.0;

                        Instance instance = new DenseInstance(1.0,
                                new double[]{nTempo, nEnergy, nDanceability, nValence, nPopularity});
                        instances.add(instance);
                    });

            log.debug("Built Weka Instances: {} rows, {} attributes", instances.numInstances(), instances.numAttributes());
        }

        return instances;
    }

    /**
     * Builds just the schema (attribute definitions) for Weka.
     * Used when creating a prediction instance (no training data).
     */
    private Instances buildSchemaInstances() {
        ArrayList<Attribute> attributes = buildAttributes();
        Instances schema = new Instances("PredictionSchema", attributes, 0);
        schema.setClassIndex(attributes.size() - 1);
        return schema;
    }

    /**
     * Defines the Weka attributes (feature columns) in order.
     * All features + target attribute must be declared here.
     */
    private ArrayList<Attribute> buildAttributes() {
        ArrayList<Attribute> attributes = new ArrayList<>();
        attributes.add(new Attribute(ATTR_TEMPO));
        attributes.add(new Attribute(ATTR_ENERGY));
        attributes.add(new Attribute(ATTR_DANCEABILITY));
        attributes.add(new Attribute(ATTR_VALENCE));
        attributes.add(new Attribute(ATTR_POPULARITY)); // Class (target)
        return attributes;
    }

    /**
     * Computes min-max normalization parameters for each feature
     * from the entire training dataset.
     * Must be called BEFORE buildWekaInstances().
     */
    private void computeNormalizationParams(List<SpotifySongRecord> records) {
        DoubleSummaryStatistics tempoStats = DataNormalizer.computeStats(records, r -> r.getTempo());
        DoubleSummaryStatistics energyStats = DataNormalizer.computeStats(records, r -> r.getEnergy());
        DoubleSummaryStatistics danceStats = DataNormalizer.computeStats(records, r -> r.getDanceability());
        DoubleSummaryStatistics valenceStats = DataNormalizer.computeStats(records, r -> r.getValence());

        normParams.put(ATTR_TEMPO,        new DataNormalizer.NormParams(tempoStats.getMin(), tempoStats.getMax()));
        normParams.put(ATTR_ENERGY,       new DataNormalizer.NormParams(energyStats.getMin(), energyStats.getMax()));
        normParams.put(ATTR_DANCEABILITY, new DataNormalizer.NormParams(danceStats.getMin(), danceStats.getMax()));
        normParams.put(ATTR_VALENCE,      new DataNormalizer.NormParams(valenceStats.getMin(), valenceStats.getMax()));

        log.info("Normalization params computed:");
        normParams.forEach((k, v) -> log.info("  {} → {}", k, v));
    }

    /**
     * Normalizes a single feature value using stored training normalization params.
     */
    private double normalize(String featureName, double value) {
        DataNormalizer.NormParams params = normParams.get(featureName);
        if (params == null) {
            log.warn("No normalization params for feature '{}', using raw value.", featureName);
            return value;
        }
        return params.normalize(value);
    }

    /**
     * Throws ModelNotTrainedException if no model is available.
     */
    private void requireTrainedModel() {
        if (!modelReady || trainedModel == null) {
            throw new ModelNotTrainedException(
                    "Model is not trained or loaded. Call POST /api/train first."
            );
        }
    }
}
