package com.beatbet;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * BeatBet - Music Hit Prediction API
 *
 * Predicts whether a song will be a HIT or FLOP using
 * a Linear Regression model trained on Spotify data via Weka.
 */
@SpringBootApplication
public class BeatBetApplication {

    public static void main(String[] args) {
        SpringApplication.run(BeatBetApplication.class, args);
    }
}
