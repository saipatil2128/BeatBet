package com.beatbet.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.function.ToDoubleFunction;

/**
 * Utility for feature normalization (Min-Max scaling).
 *
 * Normalization maps each feature value to [0.0, 1.0] using:
 *   normalized = (value - min) / (max - min)
 *
 * This improves Linear Regression performance by preventing features
 * with large ranges (e.g. tempo: 0–250) from dominating over
 * smaller-range features (e.g. energy: 0–1).
 */
@Slf4j
@Component
public class DataNormalizer {

    /**
     * Min-Max normalization of a single value given the observed min/max.
     *
     * @param value raw feature value
     * @param min   minimum observed in training set
     * @param max   maximum observed in training set
     * @return normalized value in [0.0, 1.0]
     */
    public static double minMaxNormalize(double value, double min, double max) {
        if (Math.abs(max - min) < 1e-10) {
            // Avoid division by zero for constant features
            return 0.0;
        }
        return (value - min) / (max - min);
    }

    /**
     * Computes statistics (min, max, mean, stddev) for a feature across a list.
     *
     * @param data    list of objects
     * @param extractor function to extract the double feature value from each object
     * @param <T>    type of list elements
     * @return DoubleSummaryStatistics for the feature
     */
    public static <T> DoubleSummaryStatistics computeStats(List<T> data, ToDoubleFunction<T> extractor) {
        return data.stream()
                .mapToDouble(extractor)
                .summaryStatistics();
    }

    /**
     * Holds min/max normalization parameters for a single feature.
     */
    public static class NormParams {
        public final double min;
        public final double max;

        public NormParams(double min, double max) {
            this.min = min;
            this.max = max;
        }

        public double normalize(double value) {
            return minMaxNormalize(value, min, max);
        }

        @Override
        public String toString() {
            return String.format("NormParams[min=%.3f, max=%.3f]", min, max);
        }
    }
}
