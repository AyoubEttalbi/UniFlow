package com.uniflow.backend.group;

import com.uniflow.backend.group.application.ProgressCalculator;
import com.uniflow.backend.group.domain.Task;
import com.uniflow.backend.group.domain.TaskStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ProgressCalculatorTest {

    private final ProgressCalculator calculator = new ProgressCalculator();

    @Test
    void reproducesTheSixtyFivePercentExample() {
        List<Task> tasks = List.of(
                task("Database design", "20", TaskStatus.COMPLETED, 100),
                task("Backend", "40", TaskStatus.IN_PROGRESS, 50),
                task("Frontend", "25", TaskStatus.COMPLETED, 100),
                task("Testing", "15", TaskStatus.PENDING, 0)
        );

        ProgressCalculator.Summary summary = calculator.calculate(tasks);

        assertThat(summary.studentProgress()).isEqualByComparingTo("0.65");
        assertThat(summary.submittedProgress()).isEqualByComparingTo("0.00");
        assertThat(summary.approvedProgress()).isEqualByComparingTo("0.00");
        assertThat(summary.totalWeight()).isEqualByComparingTo("100.00");
        assertThat(summary.taskCount()).isEqualTo(4);
    }

    @Test
    void reproducesTheEightyPercentProgressExample() {
        List<Task> tasks = List.of(
                task("Done A", "20", TaskStatus.COMPLETED, 100),
                task("Done B", "40", TaskStatus.COMPLETED, 100),
                task("Done C", "20", TaskStatus.COMPLETED, 100),
                task("Open D", "20", TaskStatus.PENDING, 0));

        assertThat(calculator.calculate(tasks).studentProgress()).isEqualByComparingTo("0.80");
    }

    @Test
    void submittedAndApprovedLevelsCountOnlyFinalStates() {
        List<Task> tasks = List.of(
                task("A", "50", TaskStatus.APPROVED, 100),
                task("B", "30", TaskStatus.SUBMITTED, 100),
                task("C", "20", TaskStatus.IN_PROGRESS, 80)
        );

        ProgressCalculator.Summary summary = calculator.calculate(tasks);

        assertThat(summary.studentProgress()).isEqualByComparingTo("0.96");
        assertThat(summary.submittedProgress()).isEqualByComparingTo("0.80");
        assertThat(summary.approvedProgress()).isEqualByComparingTo("0.50");
    }

    @Test
    void zeroTotalWeightReturnsZeroProgress() {
        ProgressCalculator.Summary summary = calculator.calculate(List.of());

        assertThat(summary.studentProgress()).isEqualByComparingTo("0.00");
        assertThat(summary.submittedProgress()).isEqualByComparingTo("0.00");
        assertThat(summary.approvedProgress()).isEqualByComparingTo("0.00");
    }

    private Task task(String title, String weight, TaskStatus status, int progress) {
        Task task = new Task(
                UUID.randomUUID(), title, null, new BigDecimal(weight),
                BigDecimal.ONE, Instant.now(), false, null, UUID.randomUUID());
        task.update(title, null, null, status, progress, new BigDecimal(weight),
                BigDecimal.ONE, null, false, null, Instant.now());
        return task;
    }
}
