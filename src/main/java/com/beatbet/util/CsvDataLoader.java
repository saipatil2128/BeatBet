package com.beatbet.util;

import com.beatbet.exception.DatasetLoadException;
import com.beatbet.model.SpotifySongRecord;
import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvValidationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Utility component responsible for loading and parsing the Spotify CSV dataset.
 *
 * Expected CSV columns (in any order, header row required):
 *   track_name, artist_name, tempo, energy, danceability, valence,
 *   loudness, speechiness, popularity
 *
 * Rows with missing or invalid values are skipped with a warning log.
 */
@Slf4j
@Component
public class CsvDataLoader {

    // Expected header names (lowercase, trimmed)
    private static final String COL_TRACK_NAME    = "track_name";
    private static final String COL_ARTIST_NAME   = "artist_name";
    private static final String COL_TEMPO         = "tempo";
    private static final String COL_ENERGY        = "energy";
    private static final String COL_DANCEABILITY  = "danceability";
    private static final String COL_VALENCE       = "valence";
    private static final String COL_LOUDNESS      = "loudness";
    private static final String COL_SPEECHINESS   = "speechiness";
    private static final String COL_POPULARITY    = "popularity";

    /**
     * Loads the Spotify CSV from the classpath resources directory.
     *
     * @param resourcePath relative path under src/main/resources (e.g. "data/spotify.csv")
     * @return List of parsed SpotifySongRecord objects (invalid rows skipped)
     */
    public List<SpotifySongRecord> loadFromClasspath(String resourcePath) {
        log.info("Loading Spotify dataset from classpath: {}", resourcePath);

        try {
            ClassPathResource resource = new ClassPathResource(resourcePath);
            if (!resource.exists()) {
                throw new DatasetLoadException(
                        "Dataset not found at classpath: " + resourcePath +
                        ". Please place spotify.csv in src/main/resources/data/"
                );
            }

            try (CSVReader reader = new CSVReader(
                    new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {

                // Read header row and build column index map
                String[] header = reader.readNext();
                if (header == null) {
                    throw new DatasetLoadException("CSV file is empty or has no header row.");
                }

                // Normalize header names: trim + lowercase
                List<String> headers = Arrays.stream(header)
                        .map(h -> h.trim().toLowerCase())
                        .collect(Collectors.toList());

                log.debug("CSV headers detected: {}", headers);
                validateRequiredColumns(headers);

                // Map column names to their indices
                int idxTrackName   = getIndex(headers, COL_TRACK_NAME, -1);
                int idxArtistName  = getIndex(headers, COL_ARTIST_NAME, -1);
                int idxTempo       = getIndex(headers, COL_TEMPO, -1);
                int idxEnergy      = getIndex(headers, COL_ENERGY, -1);
                int idxDanceability = getIndex(headers, COL_DANCEABILITY, -1);
                int idxValence     = getIndex(headers, COL_VALENCE, -1);
                int idxLoudness    = getIndex(headers, COL_LOUDNESS, -1);
                int idxSpeechiness = getIndex(headers, COL_SPEECHINESS, -1);
                int idxPopularity  = getIndex(headers, COL_POPULARITY, -1);

                // Parse data rows using streams
                List<SpotifySongRecord> records = new ArrayList<>();
                String[] line;
                int rowNum = 1; // Start at 1 (row 0 = header)
                int skipped = 0;

                while ((line = reader.readNext()) != null) {
                    rowNum++;
                    final String[] currentLine = line;
                    final int currentRow = rowNum;

                    Optional<SpotifySongRecord> record = parseRow(
                            currentLine, currentRow,
                            idxTrackName, idxArtistName,
                            idxTempo, idxEnergy, idxDanceability,
                            idxValence, idxLoudness, idxSpeechiness,
                            idxPopularity
                    );

                    if (record.isPresent()) {
                        records.add(record.get());
                    } else {
                        skipped++;
                    }
                }

                log.info("Dataset loaded: {} valid records, {} rows skipped.", records.size(), skipped);

                if (records.isEmpty()) {
                    throw new DatasetLoadException("No valid records found in dataset after parsing.");
                }

                return records;
            }

        } catch (IOException | CsvValidationException e) {
            throw new DatasetLoadException("Failed to read CSV dataset: " + e.getMessage(), e);
        }
    }

    /**
     * Parses a single CSV row into a SpotifySongRecord.
     * Returns Optional.empty() if any required field is invalid.
     */
    private Optional<SpotifySongRecord> parseRow(
            String[] line, int rowNum,
            int idxTrackName, int idxArtistName,
            int idxTempo, int idxEnergy, int idxDanceability,
            int idxValence, int idxLoudness, int idxSpeechiness,
            int idxPopularity) {
        try {
            SpotifySongRecord.SpotifySongRecordBuilder builder = SpotifySongRecord.builder();

            // Optional string fields
            if (idxTrackName >= 0 && idxTrackName < line.length)
                builder.trackName(line[idxTrackName].trim());
            if (idxArtistName >= 0 && idxArtistName < line.length)
                builder.artistName(line[idxArtistName].trim());

            // Required numeric fields
            builder.tempo(parseDouble(line, idxTempo, "tempo"));
            builder.energy(parseDouble(line, idxEnergy, "energy"));
            builder.danceability(parseDouble(line, idxDanceability, "danceability"));
            builder.valence(parseDouble(line, idxValence, "valence"));
            builder.popularity(parseInt(line, idxPopularity, "popularity"));

            // Optional numeric fields
            if (idxLoudness >= 0 && idxLoudness < line.length)
                builder.loudness(parseDoubleOrNull(line[idxLoudness]));
            if (idxSpeechiness >= 0 && idxSpeechiness < line.length)
                builder.speechiness(parseDoubleOrNull(line[idxSpeechiness]));

            return Optional.of(builder.build());

        } catch (Exception e) {
            log.warn("Skipping row {}: {}", rowNum, e.getMessage());
            return Optional.empty();
        }
    }

    private double parseDouble(String[] line, int idx, String fieldName) {
        if (idx < 0 || idx >= line.length || line[idx].trim().isEmpty()) {
            throw new IllegalArgumentException("Missing required field: " + fieldName);
        }
        return Double.parseDouble(line[idx].trim());
    }

    private int parseInt(String[] line, int idx, String fieldName) {
        if (idx < 0 || idx >= line.length || line[idx].trim().isEmpty()) {
            throw new IllegalArgumentException("Missing required field: " + fieldName);
        }
        // Support float popularity values like "73.0" by parsing as double then casting
        return (int) Double.parseDouble(line[idx].trim());
    }

    private Double parseDoubleOrNull(String value) {
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private int getIndex(List<String> headers, String colName, int defaultValue) {
        int idx = headers.indexOf(colName);
        return idx >= 0 ? idx : defaultValue;
    }

    /**
     * Validates that all required columns are present in the CSV header.
     */
    private void validateRequiredColumns(List<String> headers) {
        List<String> required = List.of(
                COL_TEMPO, COL_ENERGY, COL_DANCEABILITY, COL_VALENCE, COL_POPULARITY
        );

        List<String> missing = required.stream()
                .filter(col -> !headers.contains(col))
                .collect(Collectors.toList());

        if (!missing.isEmpty()) {
            throw new DatasetLoadException(
                    "CSV is missing required columns: " + missing +
                    ". Available columns: " + headers
            );
        }
    }
}
