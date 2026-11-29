package com.uniflow.shared.dto;

import java.time.Instant;
import java.util.UUID;

public record SubmissionQueueItem(
        UUID submissionId,
        UUID taskId,
        String taskTitle,
        UUID groupId,
        String groupName,
        String status,
        int versionNo,
        Instant submittedAt
) {
}
