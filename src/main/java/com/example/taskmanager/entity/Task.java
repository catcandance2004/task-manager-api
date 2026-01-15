package com.example.taskmanager.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/*
* Entity đại diện cho bảng TASK (cha)
* 1 Task có thể có nhiều TaskDetail (quan hệ One-to-Many)
* */

@Entity
@Table(name = "tasks")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Task {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // title công việc
    @Column(nullable = false, length = 255)
    private String title;

    // desc
    @Column(columnDefinition = "TEXT")
    private String description;

    // Trạng thái hoàn thành - PENDING, IN_PROGRESS, DONE
    @Column(length = 50)
    private String status = "PENDING";

    // Công việc được tạo lúc
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    // Công việc được cập nhật lúc
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // relationship vơi TaskDetail
    @OneToMany(mappedBy = "task",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY)
    private List<TaskDetail> details = new ArrayList<>();

    /*
    * Helper med to add TaskDetail
    * Đảm bảo sync 2 chiều giữa Task và TaskDetail
    * */
    public void addDetail(TaskDetail detail){
        details.add(detail);
        detail.setTask(this);
    }

    /*
    * Helper med to remove TaskDetail
    * Đảm bảo sync 2 chiều giữa Task và TaskDetail
    * */
    public void removeDetail(TaskDetail detail){
        details.remove(detail);
        detail.setTask(null);
    }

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