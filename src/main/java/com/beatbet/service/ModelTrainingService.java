package com.beatbet.service;

import com.beatbet.config.BeatBetProperties;
import com.beatbet.ml.WekaModelEngine;
import com.beatbet.model.SpotifySongRecord;
import com.beatbet.model.TrainingResult;
import com.beatbet.util.CsvDataLoader;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import weka.classifiers.Evaluation;

import java.util.List;

/**
 * Service responsible for the full model training pipeline:
 *  1. Load Spotify CSV dataset
 *  2. Delegate to WekaModelEngine for training
 *  3. Save trained model to disk
 *  4. Return training statistics
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ModelTrainingService {

    private final CsvDataLoader csvDataLoader;
    private final WekaModelEngine wekaModelEngine;
    private final BeatBetProperties properties;

    /**
     * Executes the complete training pipeline and returns metrics.
     *
     * @return TrainingResult with model accuracy statistics
     */
    public TrainingResult trainModel() {
        long startTime = System.currentTimeMillis();
        log.info("=== BeatBet Model Training Started ===");

        // Step 1: Load dataset from CSV
        String datasetPath = properties.getDataset().getPath();
        log.info("Loading dataset from: {}", datasetPath);
        List<SpotifySongRecord> records = csvDataLoader.loadFromClasspath(datasetPath);
        log.info("Loaded {} valid training records.", records.size());

        // Step 2: Train the model using Weka
        Evaluation evaluation;
        try {
            evaluation = wekaModelEngine.trainModel(records);
        } catch (Exception e) {
            log.error("Model training failed: {}", e.getMessage(), e);
            throw new RuntimeException("Model training failed: " + e.getMessage(), e);
        }

        // Step 3: Save the model to disk
        String modelPath = properties.getModel().getPath();
        try {
            wekaModelEngine.saveModel(modelPath);
            log.info("Model saved to: {}", modelPath);
        } catch (Exception e) {
            log.error("Failed to save model: {}", e.getMessage(), e);
            throw new RuntimeException("Training succeeded but model save failed: " + e.getMessage(), e);
        }

        long elapsedMs = System.currentTimeMillis() - startTime;
        log.info("=== Training Complete in {}ms ===", elapsedMs);

        // Step 4: Build and return training result DTO
        return buildTrainingResult(records.size(), evaluation, modelPath, elapsedMs);
    }

    /**
     * Builds the TrainingResult response DTO from evaluation metrics.
     */
    private TrainingResult buildTrainingResult(
            int instancesLoaded,
            Evaluation evaluation,
            String modelPath,
            long trainingTimeMs) {

        double correlationCoefficient;
        double meanAbsoluteError;
        double rootMeanSquaredError;

        try {
            correlationCoefficient = evaluation.correlationCoefficient();
            meanAbsoluteError      = evaluation.meanAbsoluteError();
            rootMeanSquaredError   = evaluation.rootMeanSquaredError();
        } catch (Exception e) {
            log.warn("Could not extract evaluation metrics: {}", e.getMessage());
            correlationCoefficient = 0.0;
            meanAbsoluteError      = 0.0;
            rootMeanSquaredError   = 0.0;
        }

        return TrainingResult.builder()
                .status("Model trained and saved successfully")
                .instancesLoaded(instancesLoaded)
                .correlationCoefficient(round(correlationCoefficient, 4))
                .meanAbsoluteError(round(meanAbsoluteError, 4))
                .rootMeanSquaredError(round(rootMeanSquaredError, 4))
                .modelSavedAt(modelPath)
                .trainingTimeMs(trainingTimeMs)
                .build();
    }

    private double round(double value, int decimals) {
        double factor = Math.pow(10, decimals);
        return Math.round(value * factor) / factor;
    }
}
