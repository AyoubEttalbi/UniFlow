package com.uniflow.backend.exam;

import com.uniflow.backend.exam.domain.ReadinessCalculator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class ReadinessCalculatorTest {

    private final ReadinessCalculator calculator = new ReadinessCalculator();

    @Test
    void zeroInputsReturnZero() {
        assertThat(calculator.calculate(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO)).isEqualByComparingTo("0.00");
    }

    @Test
    void perfectInputsReturnOneHundred() {
        assertThat(calculator.calculate(BigDecimal.valueOf(100), BigDecimal.valueOf(100),
                BigDecimal.valueOf(100), BigDecimal.valueOf(100), BigDecimal.valueOf(100)))
                .isEqualByComparingTo("100.00");
    }

    @Test
    void quizPerformanceUsesThirtyFivePercentWeight() {
        BigDecimal base = calculator.calculate(BigDecimal.valueOf(50), BigDecimal.valueOf(50),
                BigDecimal.valueOf(50), BigDecimal.valueOf(50), BigDecimal.valueOf(50));
        BigDecimal improved = calculator.calculate(BigDecimal.valueOf(70), BigDecimal.valueOf(50),
                BigDecimal.valueOf(50), BigDecimal.valueOf(50), BigDecimal.valueOf(50));

        assertThat(improved.subtract(base)).isEqualByComparingTo("7.00");
    }

    @Test
    void valuesAreClampedToTheZeroOneHundredRange() {
        BigDecimal clamped = calculator.calculate(BigDecimal.valueOf(200), BigDecimal.ZERO,
                BigDecimal.valueOf(-5), BigDecimal.ZERO, BigDecimal.ZERO);

        assertThat(clamped).isEqualByComparingTo("35.00");
    }
}
