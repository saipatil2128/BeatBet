package com.beatbet.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Typed configuration properties for BeatBet.
 * Reads values from application.properties under the "beatbet" prefix.
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "beatbet")
public class BeatBetProperties {

    private Model model = new Model();
    private Dataset dataset = new Dataset();
    private double hitThreshold = 0.6;

    @Data
    public static class Model {
        /** Path (relative to resources or absolute) where model file is saved/loaded */
        private String path = "models/model.model";
    }

    @Data
    public static class Dataset {
        /** Path to the Spotify training CSV */
        private String path = "data/spotify.csv";
    }
}
