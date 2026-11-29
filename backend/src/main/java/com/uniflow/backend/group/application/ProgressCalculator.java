package com.uniflow.backend.group.application;

import com.uniflow.backend.group.domain.Task;
import com.uniflow.backend.group.domain.TaskStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Component
public class ProgressCalculator {

    public Summary calculate(List<Task> tasks) {
        if (tasks == null || tasks.isEmpty()) {
            return new Summary(zero(), zero(), zero(), zero(), 0);
        }
        BigDecimal totalWeight = tasks.stream()
                .map(Task::getWeight)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (totalWeight.signum() == 0) {
            return new Summary(zero(), zero(), zero(), zero(), tasks.size());
        }

        BigDecimal student = BigDecimal.ZERO;
        BigDecimal submitted = BigDecimal.ZERO;
        BigDecimal approved = BigDecimal.ZERO;
        for (Task task : tasks) {
            BigDecimal weight = task.getWeight();
            BigDecimal factor = completionFactor(task);
            student = student.add(weight.multiply(factor));
            if (task.getStatus() == TaskStatus.SUBMITTED || task.getStatus() == TaskStatus.APPROVED) {
                submitted = submitted.add(weight);
            }
            if (task.getStatus() == TaskStatus.APPROVED) {
                approved = approved.add(weight);
            }
        }

        return new Summary(
                student.divide(totalWeight, 2, RoundingMode.HALF_UP),
                submitted.divide(totalWeight, 2, RoundingMode.HALF_UP),
                approved.divide(totalWeight, 2, RoundingMode.HALF_UP),
                totalWeight.setScale(2, RoundingMode.HALF_UP),
                tasks.size()
        );
    }

    private BigDecimal completionFactor(Task task) {
        if (task.getStatus() == TaskStatus.PENDING) {
            return BigDecimal.ZERO;
        }
        if (task.getStatus() == TaskStatus.IN_PROGRESS) {
            return BigDecimal.valueOf(task.getProgressPercent())
                    .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
        }
        return BigDecimal.ONE;
    }

    private BigDecimal zero() {
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    public record Summary(
            BigDecimal studentProgress,
            BigDecimal submittedProgress,
            BigDecimal approvedProgress,
            BigDecimal totalWeight,
            int taskCount
    ) {
    }
}
