package com.example.taskmanager.dto.response;

import com.example.taskmanager.entity.TaskDetail;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TaskDetailResponse {
    private Long id;
    private String detailType;
    private String content;
    private Integer priority;
    private BigDecimal estimatedHours;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static TaskDetailResponse fromEntity(TaskDetail detail) {
        return new TaskDetailResponse(
                detail.getId(),
                detail.getDetailType(),
                detail.getContent(),
                detail.getPriority(),
                detail.getEstimatedHours(),
                detail.getCreatedAt(),
                detail.getUpdatedAt()
        );
    }
}
