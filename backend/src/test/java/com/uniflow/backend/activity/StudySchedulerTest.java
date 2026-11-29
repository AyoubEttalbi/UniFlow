package com.uniflow.backend.activity;

import com.uniflow.backend.activity.application.StudyScheduler;
import com.uniflow.shared.dto.StudyPlanResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class StudySchedulerTest {

    private static final Instant NOW = Instant.parse("2026-11-29T12:00:00Z");

    @Test
    void neverExceedsCapacityAndReportsUnplannedHours() {
        StudyScheduler scheduler = new StudyScheduler();
        List<StudyScheduler.PlanInput> inputs = List.of(
                input("A", "3", "2", 1),
                input("B", "2", "1", 1),
                input("C", "1", "1", 1)
        );
        StudyPlanResponse plan = scheduler.plan(inputs, NOW, LocalDate.of(2026, 11, 29), 2, new BigDecimal("2"));
        assertThat(plan.days()).hasSize(2);
        assertThat(plan.days()).allSatisfy(day -> assertThat(day.plannedHours()).isLessThanOrEqualTo(new BigDecimal("2")));
        assertThat(plan.totalPlannedHours()).isEqualByComparingTo("4");
        assertThat(plan.collisions()).hasSize(1);
        assertThat(plan.collisions().get(0).unplannedHours()).isEqualByComparingTo("2");
    }

    @Test
    void feasiblePlanHasNoCollisionsAndOrdersByPriority() {
        StudyScheduler scheduler = new StudyScheduler();
        StudyPlanResponse plan = scheduler.plan(List.of(
                input("Low", "1", "1", 5),
                input("High", "2", "4", 1)
        ), NOW, LocalDate.of(2026, 11, 29), 2, new BigDecimal("4"));
        assertThat(plan.collisions()).isEmpty();
        assertThat(plan.totalPlannedHours()).isEqualByComparingTo("3");
        assertThat(plan.days().get(0).items().get(0).title()).isEqualTo("High");
    }

    @Test
    void reportsBeyondHorizonAndPastDueSeparately() {
        StudyScheduler scheduler = new StudyScheduler();
        StudyPlanResponse plan = scheduler.plan(List.of(
                new StudyScheduler.PlanInput(UUID.randomUUID(), "CS", "Far", NOW.plusSeconds(30 * 86400),
                        new BigDecimal("5"), BigDecimal.ONE, null, 30),
                new StudyScheduler.PlanInput(UUID.randomUUID(), "CS", "Late", NOW.minusSeconds(86400),
                        new BigDecimal("2"), BigDecimal.ONE, null, 0)
        ), NOW, LocalDate.of(2026, 11, 29), 2, BigDecimal.ONE);
        assertThat(plan.collisions()).extracting(com.uniflow.shared.dto.StudyPlanCollision::reason)
                .containsExactlyInAnyOrder("BEYOND_HORIZON", "PAST_DUE");
        assertThat(plan.totalRequiredHours()).isEqualByComparingTo("5");
    }

    private StudyScheduler.PlanInput input(String title, String hours, String weight, int days) {
        return new StudyScheduler.PlanInput(UUID.randomUUID(), "CS", title,
                NOW.plusSeconds(days * 86400L), new BigDecimal(hours), new BigDecimal(weight), null, days);
    }
}
