package com.example.taskmanager.repository;

import com.example.taskmanager.entity.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

/*
* Repository cho Task entity
* Kế thừa JpaRepository để có sẵn các med CRUD cơ bản
* */
@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {
    List<Task> findByStatus(String status);
    List<Task> findByTitleContainingIgnoreCase(String title);
    @Query("SELECT t FROM Task t LEFT JOIN FETCH t.details WHERE t.id = :id")
    Optional<Task> findByIdWithDetails(@Param("id") Long id);
    @Query("SELECT DISTINCT t FROM Task t LEFT JOIN FETCH t.details")
    List<Task> findAllWithDetails();
}