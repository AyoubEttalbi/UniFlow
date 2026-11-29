package com.uniflow.backend.group;

import com.uniflow.backend.group.domain.GroupHealthAnalyzer;
import com.uniflow.backend.group.domain.TaskAnalysisInput;
import com.uniflow.backend.group.domain.TaskStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class GroupHealthAnalyzerTest {

    private static final Instant NOW = Instant.parse("2026-11-29T12:00:00Z");

    @Test
    void overdueAndBlockedWorkIsAnAlert() {
        UUID groupId = UUID.randomUUID();
        TaskAnalysisInput overdue = task(TaskStatus.IN_PROGRESS, NOW.minus(1, ChronoUnit.DAYS), null, null);
        TaskAnalysisInput blocked = task(TaskStatus.PENDING, NOW.plus(2, ChronoUnit.DAYS), null, UUID.randomUUID());

        GroupHealthAnalyzer.Result result = new GroupHealthAnalyzer().analyze(
                groupId, List.of(overdue, blocked), List.of(), Map.of(), Map.of(),
                new BigDecimal("0.80"), NOW, NOW.plus(10, ChronoUnit.DAYS), 7);

        assertThat(result.severity()).isEqualTo("ALERT");
        assertThat(result.flags()).extracting(GroupHealthAnalyzer.Flag::code)
                .contains("OVERDUE_TASKS", "BLOCKED_TASKS", "TASK_DEADLINE_NEAR");
        assertThat(result.explanation()).contains("1 task is past the deadline");
        assertThat(result.explanation()).contains("1 task is waiting on another task");
    }

    @Test
    void workloadImbalanceAndInactiveMemberAreWatchFlags() {
        UUID groupId = UUID.randomUUID();
        UUID memberA = UUID.randomUUID();
        UUID memberB = UUID.randomUUID();
        TaskAnalysisInput heavy = new TaskAnalysisInput(UUID.randomUUID(), memberA, TaskStatus.IN_PROGRESS,
                new BigDecimal("9"), BigDecimal.ONE, NOW.plus(5, ChronoUnit.DAYS), null, null, false);
        TaskAnalysisInput light = new TaskAnalysisInput(UUID.randomUUID(), memberB, TaskStatus.IN_PROGRESS,
                new BigDecimal("1"), BigDecimal.ONE, NOW.plus(5, ChronoUnit.DAYS), null, null, false);

        GroupHealthAnalyzer.Result result = new GroupHealthAnalyzer().analyze(
                groupId, List.of(heavy, light), List.of(memberA, memberB),
                Map.of(memberA, "Member A", memberB, "Member B"),
                Map.of(memberA, NOW.minus(2, ChronoUnit.DAYS)),
                new BigDecimal("0.50"), NOW, NOW.plus(10, ChronoUnit.DAYS), 7);

        assertThat(result.severity()).isEqualTo("WATCH");
        assertThat(result.flags()).extracting(GroupHealthAnalyzer.Flag::code)
                .contains("INACTIVE_MEMBER", "WORKLOAD_IMBALANCE");
        assertThat(result.explanation()).contains("Member A holds 90%");
    }

    @Test
    void imbalanceBoundaryDoesNotFlagAtFiftyNinePointFivePercent() {
        UUID memberA = UUID.randomUUID();
        UUID memberB = UUID.randomUUID();
        TaskAnalysisInput heavy = new TaskAnalysisInput(UUID.randomUUID(), memberA, TaskStatus.IN_PROGRESS,
                new BigDecimal("59.5"), BigDecimal.ONE, NOW.plus(5, ChronoUnit.DAYS), null, null, false);
        TaskAnalysisInput light = new TaskAnalysisInput(UUID.randomUUID(), memberB, TaskStatus.IN_PROGRESS,
                new BigDecimal("40.5"), BigDecimal.ONE, NOW.plus(5, ChronoUnit.DAYS), null, null, false);

        GroupHealthAnalyzer.Result result = new GroupHealthAnalyzer().analyze(
                UUID.randomUUID(), List.of(heavy, light), List.of(memberA, memberB),
                Map.of(memberA, "Member A", memberB, "Member B"),
                Map.of(memberA, NOW, memberB, NOW), BigDecimal.ONE, NOW, NOW.plus(10, ChronoUnit.DAYS), 7);

        assertThat(result.flags()).extracting(GroupHealthAnalyzer.Flag::code)
                .doesNotContain("WORKLOAD_IMBALANCE");
        assertThat(result.severity()).isEqualTo("OK");
    }

    @Test
    void healthyGroupHasNoFlags() {
        UUID member = UUID.randomUUID();
        GroupHealthAnalyzer.Result result = new GroupHealthAnalyzer().analyze(
                UUID.randomUUID(),
                List.of(task(TaskStatus.APPROVED, NOW.plus(1, ChronoUnit.DAYS), NOW, null)),
                List.of(member), Map.of(member, "Member A"), Map.of(member, NOW),
                BigDecimal.ONE, NOW, NOW.plus(10, ChronoUnit.DAYS), 7);

        assertThat(result.severity()).isEqualTo("OK");
        assertThat(result.flags()).isEmpty();
        assertThat(result.explanation()).isEqualTo("No health issues detected.");
    }

    @Test
    void nearProjectDeadlineWithLowProgressIsAnAlert() {
        GroupHealthAnalyzer.Result result = new GroupHealthAnalyzer().analyze(
                UUID.randomUUID(), List.of(), List.of(), Map.of(), Map.of(),
                new BigDecimal("0.40"), NOW, NOW.plus(2, ChronoUnit.DAYS), 7);

        assertThat(result.severity()).isEqualTo("ALERT");
        assertThat(result.flags()).extracting(GroupHealthAnalyzer.Flag::code).contains("PROJECT_DEADLINE_NEAR");
    }

    private TaskAnalysisInput task(TaskStatus status, Instant dueAt, Instant approvedAt, UUID blockedBy) {
        return new TaskAnalysisInput(UUID.randomUUID(), null, status, BigDecimal.ONE, BigDecimal.ONE,
                dueAt, approvedAt, blockedBy, false);
    }
}
