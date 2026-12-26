
package org.example.krikbuzzlive.prediction;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * The contract: { cycleNumber, innings, over, bucket }.
 * bucket is "0-5", "6-10" or "11+".
 */
public record PredictionRequest(
        @NotNull Integer cycleNumber,
        @NotNull Integer innings,
        @NotNull Integer over,
        @NotBlank String bucket
) {}
