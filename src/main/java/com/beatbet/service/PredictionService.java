package com.beatbet.service;

import com.beatbet.config.BeatBetProperties;
import com.beatbet.exception.ModelNotTrainedException;
import com.beatbet.ml.WekaModelEngine;
import com.beatbet.model.PredictionResult;
import com.beatbet.model.SongFeatures;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;

/**
 * Service responsible for:
 * 1. Loading the trained model on startup (if it exists)
 * 2. Running predictions against incoming SongFeatures requests
 * 3. Applying business logic: probability → HIT/FLOP label
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PredictionService {

    private final WekaModelEngine wekaModelEngine;
    private final BeatBetProperties properties;

    /**
     * Attempt to auto-load any previously saved model on application startup.
     * This allows predictions immediately after a restart without retraining.
     */
    @PostConstruct
    public void init() {
        String modelPath = properties.getModel().getPath();
        try {
            wekaModelEngine.loadModel(modelPath);
            log.info("Existing model auto-loaded from: {}", modelPath);
        } catch (ModelNotTrainedException e) {
            log.info("No pre-trained model found. Train the model first via POST /api/train");
        } catch (Exception e) {
            log.warn("Could not auto-load model ({}). Train via POST /api/train", e.getMessage());
        }
    }

    /**
     * Predicts whether a song will be a HIT or FLOP based on its audio features.
     *
     * Prediction logic:
     * 1. Run Linear Regression → raw popularity score [0–100]
     * 2. Normalize to probability: probability = score / 100.0
     * 3. Apply threshold: probability > hitThreshold → "HIT", else → "FLOP"
     *
     * @param features  song audio features (tempo, energy, danceability, valence)
     * @return PredictionResult with hitProbability, prediction label, and confidence
     */
    public PredictionResult predict(SongFeatures features) {
        log.info("Predicting for features: tempo={}, energy={}, danceability={}, valence={}",
                features.getTempo(), features.getEnergy(),
                features.getDanceability(), features.getValence());

        // Run the ML model prediction
        double rawScore;
        try {
            rawScore = wekaModelEngine.predict(
                    features.getTempo(),
                    features.getEnergy(),
                    features.getDanceability(),
                    features.getValence()
            );
        } catch (Exception e) {
            log.error("Prediction error: {}", e.getMessage(), e);
            throw new RuntimeException("Prediction failed: " + e.getMessage(), e);
        }

        // Convert raw popularity score (0–100) to hit probability (0.0–1.0)
        double hitProbability = rawScore / 100.0;
        hitProbability = Math.max(0.0, Math.min(1.0, hitProbability)); // clamp to [0, 1]

        // Apply hit threshold
        double threshold = properties.getHitThreshold();
        String predictionLabel = hitProbability >= threshold ? "HIT" : "FLOP";

        // Derive confidence level
        String confidence = computeConfidence(hitProbability, threshold);

        log.info("Prediction result: rawScore={:.2f}, hitProbability={:.3f}, label={}, confidence={}",
                rawScore, hitProbability, predictionLabel, confidence);

        return PredictionResult.builder()
                .hitProbability(round(hitProbability, 3))
                .prediction(predictionLabel)
                .rawScore(round(rawScore, 2))
                .confidence(confidence)
                .build();
    }

    /**
     * Computes a confidence level based on how far the probability is from the threshold.
     *
     * HIGH   : probability is far from the threshold (clear HIT or clear FLOP)
     * MEDIUM : moderately confident
     * LOW    : probability is close to the threshold (borderline case)
     */
    private String computeConfidence(double probability, double threshold) {
        double distanceFromThreshold = Math.abs(probability - threshold);

        if (distanceFromThreshold >= 0.25) return "HIGH";
        if (distanceFromThreshold >= 0.10) return "MEDIUM";
        return "LOW";
    }

    private double round(double value, int decimals) {
        double factor = Math.pow(10, decimals);
        return Math.round(value * factor) / factor;
    }
}
