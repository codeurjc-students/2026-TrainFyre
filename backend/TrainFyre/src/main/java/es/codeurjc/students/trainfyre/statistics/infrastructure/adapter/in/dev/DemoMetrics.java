package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.dev;

import es.codeurjc.students.trainfyre.statistics.domain.Cause;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceMetrics;
import es.codeurjc.students.trainfyre.statistics.domain.LineTarget;
import es.codeurjc.students.trainfyre.statistics.domain.Severity;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;

import java.time.Duration;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Made-up metrics that look like real ones, for the development data only. They are a pure function of the key, so a
 * statistic always gets the same numbers, and they obey every rule of {@link IncidenceMetrics}: the counts add up, the
 * hours and weekdays only count incidences with a duration, and the longest is never longer than the affected time,
 * which is never longer than the total.
 */
final class DemoMetrics {

    private static final double[] SEVERITY_SHARES = {0.03, 0.17, 0.40, 0.22, 0.18};
    private static final double[] CAUSE_SHARES = {0.08, 0.20, 0.04, 0.40, 0.07, 0.04, 0.02, 0.15};
    private static final double[] WEEKDAY_SHARES = {1.2, 1.2, 1.1, 1.2, 1.4, 0.6, 0.5};
    private static final double RUSH_HOUR_WEIGHT = 5;
    private static final double MIDDAY_WEIGHT = 2;
    private static final int QUIET_ONE_IN = 8;
    private static final double MIN_LINE_SHARE = 0.02;
    private static final double LINE_SHARE_RANGE = 0.2;

    private DemoMetrics() {
    }

    static IncidenceMetrics of(StatisticKey key) {
        Random random = new Random((key.target() + "|" + key.granularity() + "|" + key.periodStart()).hashCode());
        int count = incidenceCount(key, random);
        int[] bySeverity = spread(count, SEVERITY_SHARES);
        int lasting = count - bySeverity[Severity.INFORMATIONAL.ordinal()];
        long totalMinutes = lasting == 0 ? 0 : (long) lasting * (15 + random.nextInt(75));
        long affectedMinutes = lasting == 0 ? 0 : Math.max(1, Math.round(totalMinutes * (0.55 + random.nextDouble() * 0.35)));
        long longestMinutes = lasting == 0 ? 0 : Math.min(affectedMinutes, 20L + random.nextInt(220));

        return new IncidenceMetrics(
                count,
                byConstant(Severity.class, bySeverity),
                byConstant(Cause.class, spread(count, CAUSE_SHARES)),
                scatter(lasting, hourWeights(), random),
                scatter(lasting, WEEKDAY_SHARES, random),
                lasting,
                Duration.ofMinutes(totalMinutes),
                Duration.ofMinutes(longestMinutes),
                Duration.ofMinutes(affectedMinutes));
    }

    private static int incidenceCount(StatisticKey key, Random random) {
        int[] range = switch (key.granularity()) {
            case DAY -> new int[]{0, 6};
            case WEEK -> new int[]{3, 30};
            case MONTH -> new int[]{12, 110};
            case YEAR -> new int[]{150, 1200};
        };
        int ofTheMap = range[0] + random.nextInt(range[1] - range[0] + 1);
        double share = key.target() instanceof LineTarget ? MIN_LINE_SHARE + random.nextDouble() * LINE_SHARE_RANGE : 1;
        boolean quiet = random.nextInt(QUIET_ONE_IN) == 0;

        return quiet ? 0 : (int) Math.round(ofTheMap * share);
    }

    /** Splits a total by shares, in whole numbers that add up to it; what rounding leaves goes to the biggest share. */
    private static int[] spread(int total, double[] shares) {
        double sum = Arrays.stream(shares).sum();
        int[] parts = new int[shares.length];
        int biggest = 0;
        int given = 0;

        for (int i = 0; i < shares.length; i++) {
            parts[i] = (int) Math.floor(total * shares[i] / sum);
            given += parts[i];
            if (shares[i] > shares[biggest]) biggest = i;
        }
        parts[biggest] += total - given;

        return parts;
    }

    private static <E extends Enum<E>> Map<E, Integer> byConstant(Class<E> type, int[] counts) {
        Map<E, Integer> result = new EnumMap<>(type);

        for (E constant : type.getEnumConstants()) {
            result.put(constant, counts[constant.ordinal()]);
        }

        return result;
    }

    private static double[] hourWeights() {
        double[] weights = new double[IncidenceMetrics.HOURS_PER_DAY];

        Arrays.fill(weights, 1);
        for (int hour : List.of(7, 8, 9, 17, 18, 19)) weights[hour] = RUSH_HOUR_WEIGHT;
        for (int hour : List.of(12, 13, 14)) weights[hour] = MIDDAY_WEIGHT;

        return weights;
    }

    /** Puts each of {@code total} incidences in a slot chosen by weight. */
    private static List<Integer> scatter(int total, double[] weights, Random random) {
        int[] slots = new int[weights.length];
        double sum = Arrays.stream(weights).sum();

        for (int i = 0; i < total; i++) {
            double point = random.nextDouble() * sum;
            int slot = 0;
            while (slot < weights.length - 1 && point >= weights[slot]) {
                point -= weights[slot++];
            }
            slots[slot]++;
        }

        return Arrays.stream(slots).boxed().toList();
    }
}
