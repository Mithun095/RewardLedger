package com.rewardledger.wallet;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Loyalty level, decided by all points ever earned. Higher tiers earn points faster. */
public enum Tier {
    BRONZE(0, "1.0"),
    SILVER(1_000, "1.25"),
    GOLD(5_000, "1.5");

    /** Base rate: 1 point for every 10 currency units spent. */
    private static final BigDecimal SPEND_PER_POINT = BigDecimal.TEN;

    private final long minLifetimePoints;
    private final BigDecimal multiplier;

    Tier(long minLifetimePoints, String multiplier) {
        this.minLifetimePoints = minLifetimePoints;
        this.multiplier = new BigDecimal(multiplier);
    }

    public static Tier forLifetimePoints(long lifetimePoints) {
        Tier result = BRONZE;
        for (Tier tier : values()) {
            if (lifetimePoints >= tier.minLifetimePoints) {
                result = tier;
            }
        }
        return result;
    }

    public long pointsFor(BigDecimal amount) {
        return amount.multiply(multiplier).divide(SPEND_PER_POINT, 0, RoundingMode.DOWN).longValueExact();
    }
}
