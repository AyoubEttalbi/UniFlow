package com.uniflow.backend.activity.application;

import com.uniflow.backend.academic.application.ModuleInfo;
import com.uniflow.backend.activity.domain.Activity;
import com.uniflow.backend.activity.domain.ActivityAttachment;
import com.uniflow.backend.activity.domain.ActivityCompletion;
import com.uniflow.backend.activity.domain.CompletionStatus;
import com.uniflow.shared.dto.ActivityResponse;
import com.uniflow.shared.dto.AttachmentResponse;
import com.uniflow.shared.dto.CalendarEvent;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class ActivityMapper {

    public ActivityResponse toResponse(
            Activity activity,
            ModuleInfo module,
            ActivityCompletion completion,
            List<ActivityAttachment> attachments
    ) {
        String completionStatus = null;
        BigDecimal remainingHours = null;
        if (completion != null) {
            completionStatus = completion.getStatus().name();
            remainingHours = effectiveRemaining(activity, completion);
        }

        List<AttachmentResponse> attachmentResponses = attachments == null
                ? List.of()
                : attachments.stream().map(this::toAttachmentResponse).toList();

        return new ActivityResponse(
                activity.getId(),
                activity.getSchoolId(),
                activity.getModuleId(),
                module == null ? null : module.code(),
                module == null ? null : module.name(),
                activity.getType().name(),
                activity.getTitle(),
                activity.getDescription(),
                activity.getStartsAt(),
                activity.getDueAt(),
                activity.getEstimatedHours(),
                activity.getWeight(),
                activity.getManualPriority() == null ? null : activity.getManualPriority().intValue(),
                activity.getStatus().name(),
                activity.isAllowStudentGroups(),
                activity.getMaxGroupSize() == null ? null : activity.getMaxGroupSize().intValue(),
                activity.getCreatedBy(),
                activity.getCreatedAt(),
                activity.getUpdatedAt(),
                completionStatus,
                remainingHours,
                attachmentResponses
        );
    }

    public AttachmentResponse toAttachmentResponse(ActivityAttachment attachment) {
        return new AttachmentResponse(
                attachment.getId(),
                attachment.getFileName(),
                attachment.getContentType(),
                attachment.getSizeBytes(),
                attachment.getChecksumSha256(),
                attachment.getCreatedAt(),
                "/api/v1/activities/" + attachment.getActivityId() + "/attachments/" + attachment.getId()
        );
    }

    public CalendarEvent toCalendarEvent(Activity activity, ModuleInfo module, ActivityCompletion completion) {
        return new CalendarEvent(
                activity.getId(),
                activity.getTitle(),
                activity.getType().name(),
                module == null ? null : module.code(),
                module == null ? null : module.name(),
                activity.getStartsAt(),
                activity.getDueAt(),
                activity.getStatus().name(),
                completion == null ? null : completion.getStatus().name(),
                completion == null ? activity.getEstimatedHours() : effectiveRemaining(activity, completion)
        );
    }

    private BigDecimal effectiveRemaining(Activity activity, ActivityCompletion completion) {
        if (completion.getStatus() == CompletionStatus.COMPLETED) {
            return BigDecimal.ZERO.setScale(2);
        }
        return completion.getRemainingHours() == null
                ? activity.getEstimatedHours()
                : completion.getRemainingHours();
    }
}
