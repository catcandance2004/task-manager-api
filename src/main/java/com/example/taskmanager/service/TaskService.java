package com.example.taskmanager.service;

import com.example.taskmanager.dto.request.CreateTaskRequest;
import com.example.taskmanager.dto.request.UpdateTaskRequest;
import com.example.taskmanager.entity.Task;
import com.example.taskmanager.entity.TaskDetail;
import com.example.taskmanager.service.impl.TaskServiceImpl;

import java.util.List;

/**
 * Service Interface cho Task Management
 * Định nghĩa các operations
 */
public interface TaskService {

    // CREATE OPERATIONS

    /**
     * Tạo Task mới (không có details)
     * @param request - Thông tin task cần tạo
     * @return Task đã được tạo
     */
    Task createTask(CreateTaskRequest request);

    /**
     * Tạo Task mới WITH TaskDetails (atomic operation)
     * @param request - Thông tin task và list of details
     * @return Task đã được tạo kèm details
     */
    Task createTaskWithDetails(CreateTaskRequest request);

    /**
     * Thêm 1 TaskDetail mới vào Task đã tồn tại
     * @param taskId - ID của task
     * @param detail - Detail cần thêm
     * @return Task sau khi thêm detail
     */
    Task addDetailToTask(Long taskId, TaskDetail detail);

    /**
     * SCENARIO 2: INSERT Task + UPDATE Existing Details
     * Tạo task mới và cập nhật các details có sẵn (từ task khác)
     * @param newTask - Task mới cần tạo
     * @param detailIdsToUpdate - List of detail IDs cần update
     * @param updatedContents - List of nội dung mới cho các details
     * @return Task vừa tạo
     */
    Task createTaskAndUpdateExistingDetails(
            Task newTask,
            List<Long> detailIdsToUpdate,
            List<String> updatedContents);

    // READ OPERATIONS

    /**
     * Lấy Task theo ID (không load details)
     * @param id - Task ID
     * @return Task entity
     */
    Task getTaskById(Long id);

    /**
     * Lấy Task theo ID (WITH details - eager loading)
     * @param id - Task ID
     * @return Task entity with details loaded
     */
    Task getTaskWithDetails(Long id);

    /**
     * Lấy tất cả Tasks (không load details)
     * @return List of Tasks
     */
    List<Task> getAllTasks();

    /**
     * Lấy tất cả Tasks (WITH details)
     * @return List of Tasks with details
     */
    List<Task> getAllTasksWithDetails();

    /**
     * Lấy Tasks theo status
     * @param status - PENDING, IN_PROGRESS, COMPLETED
     * @return List of Tasks
     */
    List<Task> getTasksByStatus(String status);

    /**
     * Tìm kiếm Tasks theo title (LIKE search)
     * @param keyword - Từ khóa tìm kiếm
     * @return List of Tasks
     */
    List<Task> searchTasksByTitle(String keyword);

    // UPDATE OPERATIONS

    /**
     * Update thông tin cơ bản của Task (không động details)
     * @param id - Task ID
     * @param request - Thông tin cần update
     * @return Task đã được update
     */
    Task updateTask(Long id, UpdateTaskRequest request);

    /**
     * Update Task và thêm Detail mới (atomic operation)
     * @param id - Task ID
     * @param request - Thông tin task update
     * @param detail - Detail mới cần thêm
     * @return Task đã được update
     */
    Task updateTaskAndAddDetail(Long id, UpdateTaskRequest request, TaskDetail detail);

    /**
     * Update status của Task
     * @param id - Task ID
     * @param newStatus - Status mới
     * @return Task đã được update
     */
    Task updateTaskStatus(Long id, String newStatus);

    /**
     * Update 1 TaskDetail cụ thể
     * @param taskId - Task ID
     * @param detailId - Detail ID
     * @param updatedDetail - Thông tin detail mới
     * @return TaskDetail đã được update
     */
    TaskDetail updateTaskDetail(Long taskId, Long detailId, TaskDetail updatedDetail);

    /**
     * SCENARIO 4: UPDATE Task + UPDATE Multiple Details
     * Update task và update nhiều details cùng lúc
     * @param taskId - Task ID
     * @param taskUpdate - Thông tin task cần update
     * @param detailUpdates - List of detail updates
     * @return Task đã update
     */
    Task updateTaskWithDetails(
            Long taskId,
            UpdateTaskRequest taskUpdate,
            List<TaskServiceImpl.DetailUpdate> detailUpdates);

    /**
     * SCENARIO 5: UPDATE Task + DELETE Completed Details
     * Update task progress và xóa các details đã hoàn thành
     * @param taskId - Task ID
     * @param completedDetailIds - List of detail IDs cần xóa
     * @param progressMessage - Message hiển thị progress
     * @return Task đã update
     */
    Task updateTaskAndDeleteCompletedDetails(
            Long taskId,
            List<Long> completedDetailIds,
            String progressMessage);

    // DELETE OPERATIONS

    /**
     * Xóa Task (cascade xóa tất cả details)
     * @param id - Task ID
     */
    void deleteTask(Long id);

    /**
     * Xóa 1 TaskDetail cụ thể
     * @param taskId - Task ID
     * @param detailId - Detail ID
     */
    void deleteTaskDetail(Long taskId, Long detailId);

    /**
     * Xóa tất cả details có priority thấp của một task
     * @param taskId - Task ID
     * @param maxPriority - Xóa details có priority <= maxPriority
     */
    void deleteLowPriorityDetails(Long taskId, Integer maxPriority);

    // IsCompleted? OPERATIONS - propagation

    /**
     * Complete một Task (chuyển status sang COMPLETED)
     * @param id - Task ID
     * @return Task đã completed
     */
    Task completeTask(Long id);

    /**
     * Complete nhiều Tasks cùng lúc
     * @param taskIds - List of Task IDs
     */
    void completeMultipleTasks(List<Long> taskIds);

    /**
     * Đếm số lượng TaskDetails của một Task
     * @param taskId - Task ID
     * @return Số lượng details
     */
    Long countTaskDetails(Long taskId);
}