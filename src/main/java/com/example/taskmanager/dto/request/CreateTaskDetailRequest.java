package com.example.taskmanager.dto.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;

/**
 * DTO cho việc tạo TaskDetail
 */
@Data
@NoArgsConstructor
@AllArgsConstructor

public class CreateTaskDetailRequest {
    private String detailType; // REQUIREMENT, NOTE, CHECKLIST, ATTACHMENT
    private String content;
    private Integer priority; // 1-4
    private BigDecimal estimatedHours;
}
