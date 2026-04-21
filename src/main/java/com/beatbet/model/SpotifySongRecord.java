package com.beatbet.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Internal representation of a single row from the Spotify CSV dataset.
 * Maps to the CSV columns used for training.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SpotifySongRecord {

    private String trackName;
    private String artistName;
    private Double tempo;
    private Double energy;
    private Double danceability;
    private Double valence;
    private Double loudness;
    private Double speechiness;
    private Integer popularity; // Target variable (0–100)

    /**
     * Converts popularity (0–100) to a normalized hit probability (0.0–1.0).
     */
    public double getHitProbability() {
        return popularity / 100.0;
    }
}
