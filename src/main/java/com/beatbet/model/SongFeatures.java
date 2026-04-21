package com.beatbet.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents the audio features of a song used as input
 * for the hit prediction model.
 *
 * All float features (energy, danceability, valence) are normalized
 * Spotify values in the range [0.0, 1.0].
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Audio features of a song for hit prediction")
public class SongFeatures {

    @NotNull(message = "Tempo is required")
    @DecimalMin(value = "0.0", message = "Tempo must be non-negative")
    @DecimalMax(value = "300.0", message = "Tempo must be <= 300 BPM")
    @Schema(description = "Tempo in BPM (beats per minute)", example = "120.0", minimum = "0", maximum = "300")
    private Double tempo;

    @NotNull(message = "Energy is required")
    @DecimalMin(value = "0.0", message = "Energy must be between 0.0 and 1.0")
    @DecimalMax(value = "1.0", message = "Energy must be between 0.0 and 1.0")
    @Schema(description = "Energy level (0.0 to 1.0)", example = "0.8", minimum = "0", maximum = "1")
    private Double energy;

    @NotNull(message = "Danceability is required")
    @DecimalMin(value = "0.0", message = "Danceability must be between 0.0 and 1.0")
    @DecimalMax(value = "1.0", message = "Danceability must be between 0.0 and 1.0")
    @Schema(description = "Danceability score (0.0 to 1.0)", example = "0.7", minimum = "0", maximum = "1")
    private Double danceability;

    @NotNull(message = "Valence is required")
    @DecimalMin(value = "0.0", message = "Valence must be between 0.0 and 1.0")
    @DecimalMax(value = "1.0", message = "Valence must be between 0.0 and 1.0")
    @Schema(description = "Valence / musical positiveness (0.0 to 1.0)", example = "0.6", minimum = "0", maximum = "1")
    private Double valence;
}
