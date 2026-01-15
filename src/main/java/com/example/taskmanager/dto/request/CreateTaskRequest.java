package com.example.taskmanager.dto.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.util.List;

/**
 * DTO cho việc tạo Task mới
 */
@Data
@NoArgsConstructor
@AllArgsConstructor

public class CreateTaskRequest {
    private String title;
    private String description;
    private String status;
    private List<CreateTaskDetailRequest> details;
}
