package com.beatbet.controller;

import com.beatbet.model.PredictionResult;
import com.beatbet.model.SongFeatures;
import com.beatbet.model.TrainingResult;
import com.beatbet.service.ModelTrainingService;
import com.beatbet.service.PredictionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller exposing BeatBet's ML prediction endpoints.
 *
 * Endpoints:
 *   POST /api/train    - Train the model on the Spotify dataset
 *   POST /api/predict  - Predict HIT or FLOP for a song
 *   GET  /api/health   - Health check / model status
 */
@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "BeatBet API", description = "Music Hit Prediction using Machine Learning")
public class PredictionController {

    private final ModelTrainingService modelTrainingService;
    private final PredictionService predictionService;

    // =========================================================================
    // POST /api/train
    // =========================================================================

    @Operation(
        summary = "Train the ML model",
        description = "Reads the Spotify CSV dataset, trains a Linear Regression model using Weka, " +
                      "saves it to disk, and returns accuracy metrics. " +
                      "Must be called at least once before predictions can be made."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Model trained successfully",
            content = @Content(mediaType = "application/json",
                schema = @Schema(implementation = TrainingResult.class))),
        @ApiResponse(responseCode = "500", description = "Training failed — check dataset or server logs")
    })
    @PostMapping(value = "/train", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<TrainingResult> trainModel() {
        log.info("POST /api/train — starting model training...");
        TrainingResult result = modelTrainingService.trainModel();
        log.info("POST /api/train — training complete: {}", result.getStatus());
        return ResponseEntity.ok(result);
    }

    // =========================================================================
    // POST /api/predict
    // =========================================================================

    @Operation(
        summary = "Predict song hit probability",
        description = "Takes song audio features and returns a HIT/FLOP prediction with probability. " +
                      "Requires a trained model. Call POST /api/train first if not already done."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Prediction successful",
            content = @Content(mediaType = "application/json",
                schema = @Schema(implementation = PredictionResult.class),
                examples = @ExampleObject(
                    name = "HIT example",
                    value = "{\"hitProbability\": 0.73, \"prediction\": \"HIT\", \"rawScore\": 73.0, \"confidence\": \"HIGH\"}"
                ))),
        @ApiResponse(responseCode = "400", description = "Invalid input — check feature value ranges"),
        @ApiResponse(responseCode = "503", description = "Model not trained — call POST /api/train first")
    })
    @PostMapping(value = "/predict",
                 consumes = MediaType.APPLICATION_JSON_VALUE,
                 produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<PredictionResult> predict(@Valid @RequestBody SongFeatures songFeatures) {
        log.info("POST /api/predict — received features: {}", songFeatures);
        PredictionResult result = predictionService.predict(songFeatures);
        log.info("POST /api/predict — result: {} (probability: {})",
                result.getPrediction(), result.getHitProbability());
        return ResponseEntity.ok(result);
    }

    // =========================================================================
    // GET /api/health
    // =========================================================================

    @Operation(
        summary = "Health check",
        description = "Returns the current status of the API and whether the ML model is loaded and ready."
    )
    @GetMapping(value = "/health", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<java.util.Map<String, Object>> health() {
        java.util.Map<String, Object> status = new java.util.LinkedHashMap<>();
        status.put("status", "UP");
        status.put("service", "BeatBet Music Hit Prediction API");
        status.put("version", "1.0.0");
        status.put("modelReady", predictionService != null);
        status.put("timestamp", java.time.LocalDateTime.now().toString());
        return ResponseEntity.ok(status);
    }
}
