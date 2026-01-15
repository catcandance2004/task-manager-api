package com.example.taskmanager.dto.response;

import com.example.taskmanager.entity.Task;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TaskWithDetailsResponse {
    private Long id;
    private String title;
    private String description;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<TaskDetailResponse> details;

    public static TaskWithDetailsResponse fromEntity(Task task) {
        List<TaskDetailResponse> detailResponses = task.getDetails().stream()
                .map(TaskDetailResponse::fromEntity)
                .collect(Collectors.toList());

        return new TaskWithDetailsResponse(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getStatus(),
                task.getCreatedAt(),
                task.getUpdatedAt(),
                detailResponses
        );
    }
}
