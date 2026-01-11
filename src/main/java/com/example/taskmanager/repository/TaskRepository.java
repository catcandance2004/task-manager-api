package com.example.taskmanager.repository;

import com.example.taskmanager.entity.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {
    // JpaRepository provides built-in methods:
    // - findAll()
    // - findById(Long id)
    // - save(Task task)
    // - deleteById(Long id)
    // - delete(Task task)
}