package com.example.taskmanager.repository;

import com.example.taskmanager.entity.TaskDetail;
import jakarta.validation.constraints.Past;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/*
 * Repository cho TaskDetail entity
 * */
@Repository
public interface TaskDetailRepository extends JpaRepository<TaskDetail, Long> {
    List<TaskDetail> findByTaskId(Long taskId);
    List<TaskDetail> findByDetailType(String detailType);
    List<TaskDetail> findByTaskIdOrderByPriorityDesc(Long taskId);
    @Query("SELECT COUNT(td) FROM TaskDetail td WHERE td.task.id = :taskId")
    Long countByTaskId(@Param("taskId") Long taskId);
}
