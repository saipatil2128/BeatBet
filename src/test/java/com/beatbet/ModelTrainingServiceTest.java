package com.beatbet;

import com.beatbet.config.BeatBetProperties;
import com.beatbet.ml.WekaModelEngine;
import com.beatbet.model.SpotifySongRecord;
import com.beatbet.model.TrainingResult;
import com.beatbet.service.ModelTrainingService;
import com.beatbet.util.CsvDataLoader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for ModelTrainingService.
 * Tests the training pipeline orchestration logic.
 */
@ExtendWith(MockitoExtension.class)
class ModelTrainingServiceTest {

    @Mock
    private CsvDataLoader csvDataLoader;

    @Mock
    private WekaModelEngine wekaModelEngine;

    @Mock
    private BeatBetProperties properties;

    @InjectMocks
    private ModelTrainingService modelTrainingService;

    private List<SpotifySongRecord> sampleRecords;

    @BeforeEach
    void setUp() {
        // Create sample training records
        sampleRecords = Arrays.asList(
                SpotifySongRecord.builder()
                        .trackName("Shape of You")
                        .artistName("Ed Sheeran")
                        .tempo(96.0).energy(0.641).danceability(0.748)
                        .valence(0.931).popularity(95)
                        .build(),
                SpotifySongRecord.builder()
                        .trackName("Blinding Lights")
                        .artistName("The Weeknd")
                        .tempo(171.0).energy(0.730).danceability(0.514)
                        .valence(0.334).popularity(92)
                        .build(),
                SpotifySongRecord.builder()
                        .trackName("Flop Song")
                        .artistName("Unknown")
                        .tempo(60.0).energy(0.15).danceability(0.20)
                        .valence(0.10).popularity(10)
                        .build()
        );

        // Set up property mocks
        BeatBetProperties.Dataset datasetProps = new BeatBetProperties.Dataset();
        BeatBetProperties.Model modelProps = new BeatBetProperties.Model();

        when(properties.getDataset()).thenReturn(datasetProps);
        when(properties.getModel()).thenReturn(modelProps);
    }

    @Test
    @DisplayName("Train model should load dataset, train, and save successfully")
    void trainModel_shouldSucceed() throws Exception {
        // Arrange
        when(csvDataLoader.loadFromClasspath(any())).thenReturn(sampleRecords);
        weka.classifiers.Evaluation mockEval = mock(weka.classifiers.Evaluation.class);
        when(mockEval.correlationCoefficient()).thenReturn(0.85);
        when(mockEval.meanAbsoluteError()).thenReturn(8.5);
        when(mockEval.rootMeanSquaredError()).thenReturn(10.2);
        when(wekaModelEngine.trainModel(any())).thenReturn(mockEval);
        doNothing().when(wekaModelEngine).saveModel(any());

        // Act
        TrainingResult result = modelTrainingService.trainModel();

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getStatus()).contains("successfully");
        assertThat(result.getInstancesLoaded()).isEqualTo(3);
        assertThat(result.getCorrelationCoefficient()).isEqualTo(0.85);

        // Verify interactions
        verify(csvDataLoader, times(1)).loadFromClasspath(any());
        verify(wekaModelEngine, times(1)).trainModel(sampleRecords);
        verify(wekaModelEngine, times(1)).saveModel(any());
    }

    @Test
    @DisplayName("Train model should include training time in result")
    void trainModel_shouldIncludeTrainingTime() throws Exception {
        // Arrange
        when(csvDataLoader.loadFromClasspath(any())).thenReturn(sampleRecords);
        weka.classifiers.Evaluation mockEval = mock(weka.classifiers.Evaluation.class);
        when(mockEval.correlationCoefficient()).thenReturn(0.80);
        when(mockEval.meanAbsoluteError()).thenReturn(9.0);
        when(mockEval.rootMeanSquaredError()).thenReturn(11.0);
        when(wekaModelEngine.trainModel(any())).thenReturn(mockEval);
        doNothing().when(wekaModelEngine).saveModel(any());

        // Act
        TrainingResult result = modelTrainingService.trainModel();

        // Assert
        assertThat(result.getTrainingTimeMs()).isGreaterThanOrEqualTo(0);
    }
}
