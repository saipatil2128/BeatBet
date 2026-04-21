package com.beatbet;

import com.beatbet.config.BeatBetProperties;
import com.beatbet.ml.WekaModelEngine;
import com.beatbet.model.PredictionResult;
import com.beatbet.model.SongFeatures;
import com.beatbet.service.PredictionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

/**
 * Unit tests for PredictionService.
 * Tests prediction logic, HIT/FLOP classification, and confidence levels.
 */
@ExtendWith(MockitoExtension.class)
class PredictionServiceTest {

    @Mock
    private WekaModelEngine wekaModelEngine;

    @Mock
    private BeatBetProperties properties;

    @InjectMocks
    private PredictionService predictionService;

    private SongFeatures hitSong;
    private SongFeatures flopSong;
    private SongFeatures borderlineSong;

    @BeforeEach
    void setUp() {
        when(properties.getHitThreshold()).thenReturn(0.6);

        // A clearly popular HIT song (Ed Sheeran - Shape of You vibes)
        hitSong = SongFeatures.builder()
                .tempo(120.0).energy(0.8).danceability(0.75).valence(0.9)
                .build();

        // A clear FLOP
        flopSong = SongFeatures.builder()
                .tempo(60.0).energy(0.1).danceability(0.2).valence(0.1)
                .build();

        // Borderline case
        borderlineSong = SongFeatures.builder()
                .tempo(90.0).energy(0.5).danceability(0.55).valence(0.45)
                .build();
    }

    @Test
    @DisplayName("Should predict HIT when model returns high score")
    void predict_shouldReturnHIT_whenScoreIsHigh() throws Exception {
        // Arrange — model returns 80 (80% popularity → HIT)
        when(wekaModelEngine.predict(anyDouble(), anyDouble(), anyDouble(), anyDouble()))
                .thenReturn(80.0);

        // Act
        PredictionResult result = predictionService.predict(hitSong);

        // Assert
        assertThat(result.getPrediction()).isEqualTo("HIT");
        assertThat(result.getHitProbability()).isEqualTo(0.8);
        assertThat(result.getRawScore()).isEqualTo(80.0);
        assertThat(result.getConfidence()).isEqualTo("HIGH"); // 0.8 vs threshold 0.6 = 0.2 diff > 0.1
    }

    @Test
    @DisplayName("Should predict FLOP when model returns low score")
    void predict_shouldReturnFLOP_whenScoreIsLow() throws Exception {
        // Arrange — model returns 15 (15% popularity → FLOP)
        when(wekaModelEngine.predict(anyDouble(), anyDouble(), anyDouble(), anyDouble()))
                .thenReturn(15.0);

        // Act
        PredictionResult result = predictionService.predict(flopSong);

        // Assert
        assertThat(result.getPrediction()).isEqualTo("FLOP");
        assertThat(result.getHitProbability()).isEqualTo(0.15);
        assertThat(result.getConfidence()).isEqualTo("HIGH"); // 0.15 vs threshold 0.6 = 0.45 diff > 0.25
    }

    @Test
    @DisplayName("Should predict LOW confidence for borderline case")
    void predict_shouldReturnLowConfidence_whenBorderline() throws Exception {
        // Arrange — model returns 62 (just above threshold)
        when(wekaModelEngine.predict(anyDouble(), anyDouble(), anyDouble(), anyDouble()))
                .thenReturn(62.0);

        // Act
        PredictionResult result = predictionService.predict(borderlineSong);

        // Assert
        assertThat(result.getPrediction()).isEqualTo("HIT"); // 0.62 > 0.60
        assertThat(result.getConfidence()).isEqualTo("LOW"); // 0.62 vs 0.60 = 0.02 diff < 0.10
    }

    @Test
    @DisplayName("Should clamp probability to [0, 1] range")
    void predict_shouldClampProbabilityToValidRange() throws Exception {
        // Arrange — model extrapolates beyond 100
        when(wekaModelEngine.predict(anyDouble(), anyDouble(), anyDouble(), anyDouble()))
                .thenReturn(120.0); // Beyond normal range

        // Act
        PredictionResult result = predictionService.predict(hitSong);

        // Assert
        assertThat(result.getHitProbability()).isLessThanOrEqualTo(1.0);
        assertThat(result.getHitProbability()).isGreaterThanOrEqualTo(0.0);
    }

    @Test
    @DisplayName("Should predict MEDIUM confidence for moderately clear case")
    void predict_shouldReturnMediumConfidence_forModerateCase() throws Exception {
        // Arrange — 75% popularity → 0.75 - 0.60 = 0.15 diff → MEDIUM
        when(wekaModelEngine.predict(anyDouble(), anyDouble(), anyDouble(), anyDouble()))
                .thenReturn(75.0);

        // Act
        PredictionResult result = predictionService.predict(hitSong);

        // Assert
        assertThat(result.getPrediction()).isEqualTo("HIT");
        assertThat(result.getConfidence()).isEqualTo("MEDIUM"); // 0.75 - 0.60 = 0.15 → between 0.10 and 0.25
    }

    @Test
    @DisplayName("Result should include raw score field")
    void predict_shouldIncludeRawScore() throws Exception {
        when(wekaModelEngine.predict(anyDouble(), anyDouble(), anyDouble(), anyDouble()))
                .thenReturn(73.5);

        PredictionResult result = predictionService.predict(hitSong);

        assertThat(result.getRawScore()).isEqualTo(73.5);
    }
}
