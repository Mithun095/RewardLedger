package com.rewardledger.wallet;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TierTest {

    @ParameterizedTest
    @CsvSource({"0, BRONZE", "999, BRONZE", "1000, SILVER", "4999, SILVER", "5000, GOLD"})
    void tierDependsOnLifetimePoints(long lifetimePoints, Tier expected) {
        assertThat(Tier.forLifetimePoints(lifetimePoints)).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({"BRONZE, 100.00, 10", "SILVER, 100.00, 12", "GOLD, 100.00, 15", "BRONZE, 9.99, 0"})
    void pointsAreRoundedDown(Tier tier, BigDecimal amount, long expected) {
        assertThat(tier.pointsFor(amount)).isEqualTo(expected);
    }
}
