package com.beatbet.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Result of a song hit prediction.
 * Contains the raw hit probability score and the final HIT/FLOP label.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Result of the song hit prediction")
public class PredictionResult {

    @JsonProperty("hitProbability")
    @Schema(description = "Predicted hit probability (0.0 to 1.0)", example = "0.73")
    private Double hitProbability;

    @JsonProperty("prediction")
    @Schema(description = "Final prediction label: HIT or FLOP", example = "HIT")
    private String prediction;

    @JsonProperty("rawScore")
    @Schema(description = "Raw model output (popularity score 0-100)", example = "73.4")
    private Double rawScore;

    @JsonProperty("confidence")
    @Schema(description = "Confidence level: HIGH, MEDIUM, or LOW", example = "HIGH")
    private String confidence;
}
