package com.iriszone.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static com.iriszone.service.VerificationFixtures.*;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Computes false-positive / false-negative rate, precision and recall of the ACCEPTANCE POLICY over
 * labelled canned model answers. This evaluates the decision logic only; it says nothing about how often
 * real Gemini is right. For that, run {@link LiveVerificationEvaluation} on real labelled photos.
 */
class VerificationEvaluationTest {

    static final class Metrics {
        int tp, fp, tn, fn;
        void add(boolean expectedValid, boolean accepted) {
            if (expectedValid && accepted) tp++; else if (!expectedValid && accepted) fp++;
            else if (!expectedValid) tn++; else fn++;
        }
        double precision() { return tp + fp == 0 ? 1.0 : (double) tp / (tp + fp); }
        double recall() { return tp + fn == 0 ? 1.0 : (double) tp / (tp + fn); }
        double falsePositiveRate() { return fp + tn == 0 ? 0.0 : (double) fp / (fp + tn); }
        double falseNegativeRate() { return tp + fn == 0 ? 0.0 : (double) fn / (tp + fn); }
        @Override public String toString() {
            return String.format("TP=%d FP=%d TN=%d FN=%d precision=%.2f recall=%.2f FPR=%.2f FNR=%.2f", tp, fp, tn, fn, precision(), recall(), falsePositiveRate(), falseNegativeRate());
        }
    }

    @Test
    void policyOverLabelledFixtures_hasNoFalsePositives() {
        Map<String, Boolean> labelled = new LinkedHashMap<>(); // json -> expected valid
        labelled.put(POTHOLE, true); labelled.put(GARBAGE, true); labelled.put(SEWAGE, true); labelled.put(STREETLIGHT, true);
        labelled.put(SELFIE, false); labelled.put(FOOD, false); labelled.put(PET, false); labelled.put(CLEAN_ROAD, false);
        labelled.put(NORMAL_BUILDING, false); labelled.put(RANDOM_OBJECT, false);
        labelled.put(BLURRY_LOW_CONF, false); labelled.put(BLURRY_POOR_QUALITY, false); labelled.put(NOT_CLEARLY_VISIBLE, false);
        labelled.put(valid("Spaceship", "HIGH", 0.99), false);

        VerificationPolicy policy = VerificationPolicy.defaults();
        Metrics m = new Metrics();
        labelled.forEach((json, expected) -> m.add(expected, policy.evaluate(json, new ObjectMapper()).isValid()));
        System.out.println("Policy evaluation on canned fixtures: " + m);

        assertThat(m.fp).isZero();
        assertThat(m.fn).isZero();
    }
}
