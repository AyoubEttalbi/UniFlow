package com.uniflow.shared.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record StudyDay(
        LocalDate date,
        BigDecimal capacityHours,
        BigDecimal plannedHours,
        List<StudyPlanItem> items
) {
    public StudyDay {
        items = items == null ? List.of() : List.copyOf(items);
    }
}
