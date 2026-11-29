package com.uniflow.backend.group.api;

import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.group.application.TaskService;
import com.uniflow.shared.dto.TaskCommentRequest;
import com.uniflow.shared.dto.TaskCommentResponse;
import com.uniflow.shared.dto.TaskProgressRequest;
import com.uniflow.shared.dto.TaskRequest;
import com.uniflow.shared.dto.TaskResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping("/groups/{groupId}/tasks")
    public List<TaskResponse> listTasks(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID groupId
    ) {
        return taskService.listTasks(principal, groupId);
    }

    @PostMapping("/groups/{groupId}/tasks")
    public TaskResponse createTask(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID groupId,
            @Valid @RequestBody TaskRequest request
    ) {
        return taskService.createTask(principal, groupId, request);
    }

    @GetMapping("/tasks/{taskId}")
    public TaskResponse getTask(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID taskId
    ) {
        return taskService.getTask(principal, taskId);
    }

    @PutMapping("/tasks/{taskId}")
    public TaskResponse updateTask(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID taskId,
            @Valid @RequestBody TaskRequest request
    ) {
        return taskService.updateTask(principal, taskId, request);
    }

    @PatchMapping("/tasks/{taskId}/progress")
    public TaskResponse updateProgress(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID taskId,
            @Valid @RequestBody TaskProgressRequest request
    ) {
        return taskService.updateProgress(principal, taskId, request);
    }

    @DeleteMapping("/tasks/{taskId}")
    public ResponseEntity<Void> deleteTask(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID taskId
    ) {
        taskService.deleteTask(principal, taskId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/tasks/{taskId}/comments")
    public List<TaskCommentResponse> listComments(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID taskId
    ) {
        return taskService.listComments(principal, taskId);
    }

    @PostMapping("/tasks/{taskId}/comments")
    public TaskCommentResponse addComment(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID taskId,
            @Valid @RequestBody TaskCommentRequest request
    ) {
        return taskService.addComment(principal, taskId, request);
    }
}
