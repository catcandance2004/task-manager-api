package com.example.taskmanager.controller;

import com.example.taskmanager.dto.request.CreateTaskRequest;
import com.example.taskmanager.dto.request.UpdateTaskRequest;
import com.example.taskmanager.dto.response.ApiResponse;
import com.example.taskmanager.dto.response.TaskResponse;
import com.example.taskmanager.dto.response.TaskWithDetailsResponse;
import com.example.taskmanager.entity.Task;
import com.example.taskmanager.entity.TaskDetail;
import com.example.taskmanager.service.TaskService;
import com.example.taskmanager.service.impl.TaskServiceImpl;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * REST Controller cho Task Management
 * Endpoints chuẩn RESTful
 */
@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
@Slf4j
public class TaskController {

    private final TaskService taskService;

    // CREATE ENDPOINTS

    /**
     * POST /api/tasks
     * Tạo Task mới (simple, không có details)
     */
    @PostMapping
    public ResponseEntity<ApiResponse<TaskResponse>> createTask(
            @RequestBody CreateTaskRequest request) {
        log.info("API: POST /api/tasks - Creating simple task");

        try {
            Task task = taskService.createTask(request);
            TaskResponse response = TaskResponse.fromEntity(task);

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiResponse.success("Task created successfully", response));
        } catch (Exception e) {
            log.error("Error creating task: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Failed to create task: " + e.getMessage()));
        }
    }

    /**
     * POST /api/tasks/with-details
     * Tạo Task WITH TaskDetails (atomic operation)
     */
    @PostMapping("/with-details")
    public ResponseEntity<ApiResponse<TaskWithDetailsResponse>> createTaskWithDetails(
            @RequestBody CreateTaskRequest request) {
        log.info("API: POST /api/tasks/with-details - Creating task with {} details",
                request.getDetails() != null ? request.getDetails().size() : 0);

        try {
            Task task = taskService.createTaskWithDetails(request);
            TaskWithDetailsResponse response = TaskWithDetailsResponse.fromEntity(task);

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiResponse.success("Task with details created successfully", response));
        } catch (Exception e) {
            log.error("Error creating task with details: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Transaction rolled back: " + e.getMessage()));
        }
    }

    /**
     * POST /api/tasks/{taskId}/details
     * Thêm Detail mới vào Task có sẵn
     */
    @PostMapping("/{taskId}/details")
    public ResponseEntity<ApiResponse<TaskResponse>> addDetailToTask(
            @PathVariable Long taskId,
            @RequestBody TaskDetail detail) {
        log.info("API: POST /api/tasks/{}/details", taskId);

        try {
            Task task = taskService.addDetailToTask(taskId, detail);
            TaskResponse response = TaskResponse.fromEntity(task);

            return ResponseEntity.ok(ApiResponse.success("Detail added successfully", response));
        } catch (Exception e) {
            log.error("Error adding detail: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * SCENARIO 2: INSERT Task + UPDATE Existing Details
     * POST /api/tasks/create-and-update-details
     */
    @PostMapping("/create-and-update-details")
    public ResponseEntity<ApiResponse<TaskResponse>> createTaskAndUpdateDetails(
            @RequestBody CreateAndUpdateDetailsRequest request) {
        log.info("API: POST /api/tasks/create-and-update-details");

        try {
            Task newTask = new Task();
            newTask.setTitle(request.getNewTask().getTitle());
            newTask.setDescription(request.getNewTask().getDescription());
            newTask.setStatus(request.getNewTask().getStatus());

            Task task = taskService.createTaskAndUpdateExistingDetails(
                    newTask,
                    request.getDetailIdsToUpdate(),
                    request.getUpdatedContents()
            );

            TaskResponse response = TaskResponse.fromEntity(task);

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiResponse.success(
                            "Task created and " + request.getDetailIdsToUpdate().size() + " details updated",
                            response));
        } catch (Exception e) {
            log.error("Transaction rolled back: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Transaction rolled back: " + e.getMessage()));
        }
    }

    // READ ENDPOINTS

    /**
     * GET /api/tasks/{id}
     * Lấy Task theo ID (không load details)
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<TaskResponse>> getTaskById(@PathVariable Long id) {
        log.info("API: GET /api/tasks/{}", id);

        try {
            Task task = taskService.getTaskById(id);
            TaskResponse response = TaskResponse.fromEntity(task);

            return ResponseEntity.ok(ApiResponse.success("Task retrieved", response));
        } catch (Exception e) {
            log.error("Task not found: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * GET /api/tasks/{id}/with-details
     * Lấy Task WITH Details (eager loading)
     */
    @GetMapping("/{id}/with-details")
    public ResponseEntity<ApiResponse<TaskWithDetailsResponse>> getTaskWithDetails(
            @PathVariable Long id) {
        log.info("API: GET /api/tasks/{}/with-details", id);

        try {
            Task task = taskService.getTaskWithDetails(id);
            TaskWithDetailsResponse response = TaskWithDetailsResponse.fromEntity(task);

            return ResponseEntity.ok(ApiResponse.success("Task with details retrieved", response));
        } catch (Exception e) {
            log.error("Task not found: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * GET /api/tasks
     * Lấy tất cả Tasks (simple list)
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<TaskResponse>>> getAllTasks() {
        log.info("API: GET /api/tasks");

        List<Task> tasks = taskService.getAllTasks();
        List<TaskResponse> responses = tasks.stream()
                .map(TaskResponse::fromEntity)
                .collect(Collectors.toList());

        return ResponseEntity.ok(ApiResponse.success(
                "Retrieved " + responses.size() + " tasks", responses));
    }

    /**
     * GET /api/tasks/all-with-details
     * Lấy tất cả Tasks WITH Details
     */
    @GetMapping("/all-with-details")
    public ResponseEntity<ApiResponse<List<TaskWithDetailsResponse>>> getAllTasksWithDetails() {
        log.info("API: GET /api/tasks/all-with-details");

        List<Task> tasks = taskService.getAllTasksWithDetails();
        List<TaskWithDetailsResponse> responses = tasks.stream()
                .map(TaskWithDetailsResponse::fromEntity)
                .collect(Collectors.toList());

        return ResponseEntity.ok(ApiResponse.success(
                "Retrieved " + responses.size() + " tasks with details", responses));
    }

    /**
     * GET /api/tasks/search?status={status}
     * Lấy Tasks theo status
     */
    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<TaskResponse>>> getTasksByStatus(
            @RequestParam String status) {
        log.info("API: GET /api/tasks/search?status={}", status);

        List<Task> tasks = taskService.getTasksByStatus(status);
        List<TaskResponse> responses = tasks.stream()
                .map(TaskResponse::fromEntity)
                .collect(Collectors.toList());

        return ResponseEntity.ok(ApiResponse.success(
                "Found " + responses.size() + " tasks with status: " + status, responses));
    }

    /**
     * GET /api/tasks/search?keyword={keyword}
     * Tìm kiếm Tasks theo title
     */
    @GetMapping("/search-by-title")
    public ResponseEntity<ApiResponse<List<TaskResponse>>> searchTasksByTitle(
            @RequestParam String keyword) {
        log.info("API: GET /api/tasks/search-by-title?keyword={}", keyword);

        List<Task> tasks = taskService.searchTasksByTitle(keyword);
        List<TaskResponse> responses = tasks.stream()
                .map(TaskResponse::fromEntity)
                .collect(Collectors.toList());

        return ResponseEntity.ok(ApiResponse.success(
                "Found " + responses.size() + " tasks", responses));
    }

    /**
     * GET /api/tasks/{taskId}/details/count
     * Đếm số lượng Details của Task
     */
    @GetMapping("/{taskId}/details/count")
    public ResponseEntity<ApiResponse<Long>> countTaskDetails(@PathVariable Long taskId) {
        log.info("API: GET /api/tasks/{}/details/count", taskId);

        try {
            Long count = taskService.countTaskDetails(taskId);
            return ResponseEntity.ok(ApiResponse.success("Detail count retrieved", count));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error(e.getMessage()));
        }
    }

    // UPDATE ENDPOINTS

    /**
     * PUT /api/tasks/{id}
     * Update Task basic info
     */
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<TaskResponse>> updateTask(
            @PathVariable Long id,
            @RequestBody UpdateTaskRequest request) {
        log.info("API: PUT /api/tasks/{}", id);

        try {
            Task task = taskService.updateTask(id, request);
            TaskResponse response = TaskResponse.fromEntity(task);

            return ResponseEntity.ok(ApiResponse.success("Task updated successfully", response));
        } catch (Exception e) {
            log.error("Error updating task: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * PUT /api/tasks/{id}/update-and-add-detail
     * Update Task AND Add Detail (complex atomic operation)
     */
    @PutMapping("/{id}/update-and-add-detail")
    public ResponseEntity<ApiResponse<TaskResponse>> updateTaskAndAddDetail(
            @PathVariable Long id,
            @RequestBody UpdateWithDetailRequest request) {
        log.info("API: PUT /api/tasks/{}/update-and-add-detail", id);

        try {
            UpdateTaskRequest updateReq = new UpdateTaskRequest(
                    request.getTitle(),
                    request.getDescription(),
                    request.getStatus()
            );

            Task task = taskService.updateTaskAndAddDetail(id, updateReq, request.getDetail());
            TaskResponse response = TaskResponse.fromEntity(task);

            return ResponseEntity.ok(ApiResponse.success(
                    "Task updated and detail added successfully", response));
        } catch (Exception e) {
            log.error("Transaction rolled back: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Transaction rolled back: " + e.getMessage()));
        }
    }

    /**
     * PATCH /api/tasks/{id}/status
     * Update chỉ status của Task
     */
    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<TaskResponse>> updateTaskStatus(
            @PathVariable Long id,
            @RequestBody StatusUpdateRequest request) {
        log.info("API: PATCH /api/tasks/{}/status", id);

        try {
            Task task = taskService.updateTaskStatus(id, request.getStatus());
            TaskResponse response = TaskResponse.fromEntity(task);

            return ResponseEntity.ok(ApiResponse.success("Status updated", response));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * PUT /api/tasks/{taskId}/details/{detailId}
     * Update 1 TaskDetail cụ thể
     */
    @PutMapping("/{taskId}/details/{detailId}")
    public ResponseEntity<ApiResponse<TaskDetail>> updateTaskDetail(
            @PathVariable Long taskId,
            @PathVariable Long detailId,
            @RequestBody TaskDetail updatedDetail) {
        log.info("API: PUT /api/tasks/{}/details/{}", taskId, detailId);

        try {
            TaskDetail detail = taskService.updateTaskDetail(taskId, detailId, updatedDetail);
            return ResponseEntity.ok(ApiResponse.success("Detail updated", detail));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * SCENARIO 4: UPDATE Task + UPDATE Multiple Details
     * PUT /api/tasks/{id}/update-with-details
     */
    @PutMapping("/{id}/update-with-details")
    public ResponseEntity<ApiResponse<TaskResponse>> updateTaskWithDetails(
            @PathVariable Long id,
            @RequestBody UpdateTaskWithDetailsRequest request) {
        log.info("API: PUT /api/tasks/{}/update-with-details", id);

        try {
            Task task = taskService.updateTaskWithDetails(
                    id,
                    request.getTaskUpdate(),
                    request.getDetailUpdates()
            );

            TaskResponse response = TaskResponse.fromEntity(task);

            return ResponseEntity.ok(ApiResponse.success(
                    "Task and " + request.getDetailUpdates().size() + " details updated",
                    response));
        } catch (Exception e) {
            log.error("Transaction rolled back: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Transaction rolled back: " + e.getMessage()));
        }
    }

    /**
     * SCENARIO 5: UPDATE Task + DELETE Completed Details
     * PUT /api/tasks/{id}/complete-and-cleanup
     */
    @PutMapping("/{id}/complete-and-cleanup")
    public ResponseEntity<ApiResponse<TaskResponse>> completeAndCleanup(
            @PathVariable Long id,
            @RequestBody CompleteAndCleanupRequest request) {
        log.info("API: PUT /api/tasks/{}/complete-and-cleanup", id);

        try {
            Task task = taskService.updateTaskAndDeleteCompletedDetails(
                    id,
                    request.getCompletedDetailIds(),
                    request.getProgressMessage()
            );

            TaskResponse response = TaskResponse.fromEntity(task);

            return ResponseEntity.ok(ApiResponse.success(
                    "Task updated and " + request.getCompletedDetailIds().size() + " details deleted",
                    response));
        } catch (Exception e) {
            log.error("Transaction rolled back: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Transaction rolled back: " + e.getMessage()));
        }
    }

    /**
     * POST /api/tasks/{id}/complete
     * Complete một Task (chuyển status = COMPLETED)
     */
    @PostMapping("/{id}/complete")
    public ResponseEntity<ApiResponse<TaskResponse>> completeTask(@PathVariable Long id) {
        log.info("API: POST /api/tasks/{}/complete", id);

        try {
            Task task = taskService.completeTask(id);
            TaskResponse response = TaskResponse.fromEntity(task);

            return ResponseEntity.ok(ApiResponse.success("Task completed", response));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * POST /api/tasks/complete-multiple
     * Complete nhiều Tasks cùng lúc
     */
    @PostMapping("/complete-multiple")
    public ResponseEntity<ApiResponse<String>> completeMultipleTasks(
            @RequestBody CompleteMultipleRequest request) {
        log.info("API: POST /api/tasks/complete-multiple - {} tasks",
                request.getTaskIds().size());

        try {
            taskService.completeMultipleTasks(request.getTaskIds());
            return ResponseEntity.ok(ApiResponse.success(
                    "Completed " + request.getTaskIds().size() + " tasks", null));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error(e.getMessage()));
        }
    }

    // DELETE ENDPOINTS

    /**
     * DELETE /api/tasks/{id}
     * Xóa Task (cascade xóa tất cả details)
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteTask(@PathVariable Long id) {
        log.info("API: DELETE /api/tasks/{}", id);

        try {
            taskService.deleteTask(id);
            return ResponseEntity.ok(ApiResponse.success(
                    "Task and all details deleted successfully", null));
        } catch (Exception e) {
            log.error("Error deleting task: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * DELETE /api/tasks/{taskId}/details/{detailId}
     * Xóa 1 TaskDetail cụ thể
     */
    @DeleteMapping("/{taskId}/details/{detailId}")
    public ResponseEntity<ApiResponse<Void>> deleteTaskDetail(
            @PathVariable Long taskId,
            @PathVariable Long detailId) {
        log.info("API: DELETE /api/tasks/{}/details/{}", taskId, detailId);

        try {
            taskService.deleteTaskDetail(taskId, detailId);
            return ResponseEntity.ok(ApiResponse.success("Detail deleted successfully", null));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * DELETE /api/tasks/{taskId}/details/low-priority?maxPriority={priority}
     * Xóa tất cả details có priority thấp
     */
    @DeleteMapping("/{taskId}/details/low-priority")
    public ResponseEntity<ApiResponse<Void>> deleteLowPriorityDetails(
            @PathVariable Long taskId,
            @RequestParam(defaultValue = "1") Integer maxPriority) {
        log.info("API: DELETE /api/tasks/{}/details/low-priority?maxPriority={}",
                taskId, maxPriority);

        try {
            taskService.deleteLowPriorityDetails(taskId, maxPriority);
            return ResponseEntity.ok(ApiResponse.success(
                    "Low priority details deleted successfully", null));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error(e.getMessage()));
        }
    }

    // REQUEST DTOs (Inner Classes)

    @Data
    static class UpdateWithDetailRequest {
        private String title;
        private String description;
        private String status;
        private TaskDetail detail;
    }

    @Data
    static class StatusUpdateRequest {
        private String status;
    }

    @Data
    static class CompleteMultipleRequest {
        private List<Long> taskIds;
    }

    @Data
    static class CreateAndUpdateDetailsRequest {
        private TaskDto newTask;
        private List<Long> detailIdsToUpdate;
        private List<String> updatedContents;
    }

    @Data
    static class TaskDto {
        private String title;
        private String description;
        private String status;
    }

    @Data
    static class UpdateTaskWithDetailsRequest {
        private UpdateTaskRequest taskUpdate;
        private List<TaskServiceImpl.DetailUpdate> detailUpdates;
    }

    @Data
    static class CompleteAndCleanupRequest {
        private List<Long> completedDetailIds;
        private String progressMessage;
    }
}