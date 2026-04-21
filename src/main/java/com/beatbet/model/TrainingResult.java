package com.beatbet.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Result returned from the model training endpoint.
 * Includes training stats and model accuracy metrics.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Result of model training operation")
public class TrainingResult {

    @JsonProperty("status")
    @Schema(description = "Training status message", example = "Model trained successfully")
    private String status;

    @JsonProperty("instancesLoaded")
    @Schema(description = "Number of training instances loaded from CSV", example = "1000")
    private int instancesLoaded;

    @JsonProperty("correlationCoefficient")
    @Schema(description = "Correlation coefficient (R²) of the trained model", example = "0.847")
    private Double correlationCoefficient;

    @JsonProperty("meanAbsoluteError")
    @Schema(description = "Mean Absolute Error of the model", example = "8.23")
    private Double meanAbsoluteError;

    @JsonProperty("rootMeanSquaredError")
    @Schema(description = "Root Mean Squared Error of the model", example = "10.45")
    private Double rootMeanSquaredError;

    @JsonProperty("modelSavedAt")
    @Schema(description = "File path where model was saved", example = "models/model.model")
    private String modelSavedAt;

    @JsonProperty("trainingTimeMs")
    @Schema(description = "Time taken to train the model in milliseconds", example = "1250")
    private long trainingTimeMs;
}
