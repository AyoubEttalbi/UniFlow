package com.uniflow.backend.group;

import com.uniflow.backend.group.domain.RiskPredictor;
import com.uniflow.backend.group.domain.TaskAnalysisInput;
import com.uniflow.backend.group.domain.TaskStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class RiskPredictorTest {

    private static final Instant NOW = Instant.parse("2026-11-29T12:00:00Z");

    @Test
    void completedGroupIsOnTrack() {
        RiskPredictor.Result result = new RiskPredictor().predict(
                UUID.randomUUID(),
                List.of(task(TaskStatus.APPROVED, new BigDecimal("8"), NOW)),
                NOW, NOW.plus(10, ChronoUnit.DAYS), NOW.minus(3, ChronoUnit.DAYS), NOW);

        assertThat(result.status()).isEqualTo("ON_TRACK");
        assertThat(result.projectedFinish()).isEqualTo(NOW);
        assertThat(result.daysLate()).isZero();
    }

    @Test
    void velocityProducesLateProjection() {
        RiskPredictor.Result result = new RiskPredictor().predict(
                UUID.randomUUID(),
                List.of(
                        task(TaskStatus.APPROVED, new BigDecimal("8"), NOW.minus(1, ChronoUnit.DAYS)),
                        task(TaskStatus.IN_PROGRESS, new BigDecimal("20"), null)),
                NOW, NOW.plus(10, ChronoUnit.DAYS), NOW.minus(20, ChronoUnit.DAYS),
                NOW.minus(1, ChronoUnit.DAYS));

        assertThat(result.velocityHoursPerDay()).isEqualByComparingTo("1.1429");
        assertThat(result.remainingEffortHours()).isEqualByComparingTo("20");
        assertThat(result.status()).isEqualTo("BEHIND");
        assertThat(result.daysLate()).isEqualTo(8);
        assertThat(result.projectedFinish()).isAfter(result.deadline());
    }

    @Test
    void riskClassificationBoundariesAreStable() {
        RiskPredictor predictor = new RiskPredictor();

        List<TaskAnalysisInput> tasks = List.of(
                task(TaskStatus.APPROVED, new BigDecimal("10"), NOW.minus(1, ChronoUnit.DAYS)),
                task(TaskStatus.IN_PROGRESS, new BigDecimal("20"), null));
        RiskPredictor.Result onTrack = predictor.predict(
                UUID.randomUUID(), tasks,
                NOW, NOW.plus(14, ChronoUnit.DAYS), NOW.minus(20, ChronoUnit.DAYS), NOW);
        RiskPredictor.Result atRisk = predictor.predict(
                UUID.randomUUID(), tasks,
                NOW, NOW.plus(11, ChronoUnit.DAYS), NOW.minus(20, ChronoUnit.DAYS), NOW);
        RiskPredictor.Result behind = predictor.predict(
                UUID.randomUUID(), tasks,
                NOW, NOW.plus(10, ChronoUnit.DAYS), NOW.minus(20, ChronoUnit.DAYS), NOW);

        assertThat(onTrack.status()).isEqualTo("ON_TRACK");
        assertThat(atRisk.status()).isEqualTo("AT_RISK");
        assertThat(behind.status()).isEqualTo("BEHIND");
    }

    @Test
    void zeroVelocityUsesOverdueAndNewGroupFallback() {
        RiskPredictor predictor = new RiskPredictor();
        TaskAnalysisInput overdue = new TaskAnalysisInput(UUID.randomUUID(), null, TaskStatus.IN_PROGRESS,
                BigDecimal.ONE, BigDecimal.ONE, NOW.minus(1, ChronoUnit.DAYS), null, null, false);

        RiskPredictor.Result behind = predictor.predict(
                UUID.randomUUID(), List.of(overdue), NOW, NOW.plus(20, ChronoUnit.DAYS),
                NOW.minus(20, ChronoUnit.DAYS), NOW.minus(1, ChronoUnit.DAYS));
        RiskPredictor.Result fresh = predictor.predict(
                UUID.randomUUID(), List.of(task(TaskStatus.IN_PROGRESS, BigDecimal.ONE, null)),
                NOW, NOW.plus(20, ChronoUnit.DAYS), NOW.minus(2, ChronoUnit.DAYS), NOW.minus(1, ChronoUnit.DAYS));

        assertThat(behind.status()).isEqualTo("BEHIND");
        assertThat(behind.projectedFinish()).isNull();
        assertThat(fresh.status()).isEqualTo("ON_TRACK");
    }

    @Test
    void zeroVelocityFallsBackToAtRiskForOldGroupWithNoRecentActivity() {
        RiskPredictor.Result result = new RiskPredictor().predict(
                UUID.randomUUID(),
                List.of(task(TaskStatus.IN_PROGRESS, BigDecimal.ONE, null)),
                NOW, NOW.plus(20, ChronoUnit.DAYS), NOW.minus(30, ChronoUnit.DAYS),
                NOW.minus(10, ChronoUnit.DAYS));

        assertThat(result.status()).isEqualTo("AT_RISK");
        assertThat(result.projectedFinish()).isNull();
    }

    @Test
    void nullDeadlineStillProducesAProjection() {
        RiskPredictor.Result result = new RiskPredictor().predict(
                UUID.randomUUID(),
                List.of(
                        task(TaskStatus.APPROVED, BigDecimal.TEN, NOW.minus(1, ChronoUnit.DAYS)),
                        task(TaskStatus.IN_PROGRESS, BigDecimal.TEN, null)),
                NOW, null, NOW.minus(20, ChronoUnit.DAYS), NOW);

        assertThat(result.status()).isEqualTo("ON_TRACK");
        assertThat(result.deadline()).isNull();
        assertThat(result.projectedFinish()).isAfter(NOW);
    }

    private TaskAnalysisInput task(TaskStatus status, BigDecimal hours, Instant approvedAt) {
        return new TaskAnalysisInput(UUID.randomUUID(), null, status, hours, BigDecimal.ONE,
                NOW.plus(20, ChronoUnit.DAYS), approvedAt, null, false);
    }
}
