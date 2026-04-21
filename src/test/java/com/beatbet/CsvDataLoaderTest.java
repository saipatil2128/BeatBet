package com.beatbet;

import com.beatbet.model.SpotifySongRecord;
import com.beatbet.util.CsvDataLoader;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration-style tests for CsvDataLoader against the actual bundled dataset.
 */
class CsvDataLoaderTest {

    private final CsvDataLoader csvDataLoader = new CsvDataLoader();

    @Test
    @DisplayName("Should load records from bundled spotify.csv")
    void loadFromClasspath_shouldLoadRealDataset() {
        // Act
        List<SpotifySongRecord> records = csvDataLoader.loadFromClasspath("data/spotify.csv");

        // Assert
        assertThat(records).isNotNull();
        assertThat(records).isNotEmpty();
        assertThat(records.size()).isGreaterThan(10);
    }

    @Test
    @DisplayName("All loaded records should have non-null required fields")
    void loadFromClasspath_allRecordsShouldHaveRequiredFields() {
        List<SpotifySongRecord> records = csvDataLoader.loadFromClasspath("data/spotify.csv");

        records.forEach(record -> {
            assertThat(record.getTempo()).isNotNull();
            assertThat(record.getEnergy()).isNotNull();
            assertThat(record.getDanceability()).isNotNull();
            assertThat(record.getValence()).isNotNull();
            assertThat(record.getPopularity()).isNotNull();
        });
    }

    @Test
    @DisplayName("Energy and danceability values should be in [0, 1] range")
    void loadFromClasspath_normalizedFeaturesShouldBeInValidRange() {
        List<SpotifySongRecord> records = csvDataLoader.loadFromClasspath("data/spotify.csv");

        records.forEach(record -> {
            assertThat(record.getEnergy()).isBetween(0.0, 1.0);
            assertThat(record.getDanceability()).isBetween(0.0, 1.0);
            assertThat(record.getValence()).isBetween(0.0, 1.0);
        });
    }

    @Test
    @DisplayName("Popularity values should be in [0, 100] range")
    void loadFromClasspath_popularityShouldBeInValidRange() {
        List<SpotifySongRecord> records = csvDataLoader.loadFromClasspath("data/spotify.csv");

        records.forEach(record -> {
            assertThat(record.getPopularity()).isBetween(0, 100);
        });
    }

    @Test
    @DisplayName("Hit probability conversion should return value in [0, 1]")
    void getHitProbability_shouldReturnNormalizedValue() {
        SpotifySongRecord record = SpotifySongRecord.builder()
                .popularity(80)
                .tempo(120.0).energy(0.7).danceability(0.8).valence(0.6)
                .build();

        assertThat(record.getHitProbability()).isEqualTo(0.8);
    }
}
