package com.example.taskmanager.dto.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UpdateTaskDetailRequest {
    private String detailType;
    private String content;
    private Integer priority;
    private BigDecimal estimatedHours;
}
