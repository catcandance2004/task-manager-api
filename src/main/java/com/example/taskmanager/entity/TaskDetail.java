package com.example.taskmanager.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "task_details")
@Data
@NoArgsConstructor
@AllArgsConstructor

/*
* Entity đại diện cho bảng TASK_DETAIL (con)
* Contain info chi tiết về 1 Task cụ thể
* */
public class TaskDetail {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /*
    * Quan hệ Many-to-One với Task
    * - fetch: LAZY để tránh N+1 problem
    * - nullable: false vì mỗi TaskDetail phải thuộc về 1 task
    * */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "task_id", nullable = false)
    @JsonIgnore
    private Task task;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    // Trạng thái hoàn thành - REQUIREMENT, NOTE, CHECKLIST, ATTACHMENT
    @Column(nullable = false)
    private String detailType;

    @Column
    private Integer priority = 1; // 1: Low, 2: Medium, 3: High, 4: Critical

    @Column(name = "estimated_hours", precision = 5, scale = 2)
    private BigDecimal estimatedHours;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate(){
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate(){
        updatedAt = LocalDateTime.now();
    }
}
