
package org.example.krikbuzzlive.prediction;

import java.util.List;

/**
 * What should the prediction card show right now?
 */
public record NextOverResponse(
        String matchId,
        int cycleNumber,
        int innings,
        int over,
        boolean open,
        List<String> buckets,
        String myBucket
) {}
