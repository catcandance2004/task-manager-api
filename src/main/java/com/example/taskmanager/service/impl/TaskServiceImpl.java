package com.example.taskmanager.service.impl;

import com.example.taskmanager.dto.request.CreateTaskRequest;
import com.example.taskmanager.dto.request.UpdateTaskRequest;
import com.example.taskmanager.entity.Task;
import com.example.taskmanager.entity.TaskDetail;
import com.example.taskmanager.repository.TaskRepository;
import com.example.taskmanager.repository.TaskDetailRepository;
import com.example.taskmanager.service.TaskService;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@Service
@RequiredArgsConstructor
@Slf4j
public class TaskServiceImpl implements TaskService {

    private final TaskRepository taskRepository;
    private final TaskDetailRepository taskDetailRepository;

    // CREATE OPERATIONS

    /**
     * CREATE - Tạo Task đơn giản
     * <p>
     * TRANSACTION: CẦN @Transactional
     * - Single write operation nhưng nên có để consistent
     * - Nếu save fail → rollback, không có partial data
     * <p>
     * TEST POSTMAN:
     * POST /api/tasks
     * Body: {"title": "Test Task", "description": "Test", "status": "PENDING"}
     * <p>
     * TEST ROLLBACK:
     * Body: {"title": null, "description": "Test"}  → Fail do NOT NULL constraint
     * Verify: SELECT * FROM task WHERE description = 'Test';  → 0 rows
     */
    @Transactional
    @Override
    public Task createTask(CreateTaskRequest request) {
        log.info("[TX] Creating task: {}", request.getTitle());

        Task task = new Task();
        task.setTitle(request.getTitle());
        task.setDescription(request.getDescription());
        task.setStatus(request.getStatus() != null ? request.getStatus() : "PENDING");

        Task savedTask = taskRepository.save(task);
        log.info("Task created with id: {}", savedTask.getId());

        return savedTask;
    }

    /**
     * CREATE - Tạo Task WITH Details (ATOMIC)
     * <p>
     * TRANSACTION: BẮT BUỘC @Transactional
     * - Multiple write operations phải atomic
     * - Nếu bất kỳ detail nào fail → rollback tất cả
     * - Đảm bảo data consistency giữa 2 bảng
     * <p>
     * USE CASE: Lập kế hoạch hoàn chỉnh
     * - Nấu ăn: Task + Recipe steps
     * - Học tập: Task + Study topics
     * - Công việc: Task + Subtasks
     * <p>
     * TEST POSTMAN:
     * POST /api/tasks/with-details
     * Body:
     * {
     * "title": "Nấu cơm tối",
     * "description": "Bữa tối gia đình",
     * "status": "PENDING",
     * "details": [
     * {"detailType": "CHECKLIST", "content": "Mua rau", "priority": 4},
     * {"detailType": "CHECKLIST", "content": "Mua thịt", "priority": 4},
     * {"detailType": "REQUIREMENT", "content": "Nấu cơm", "priority": 3}
     * ]
     * }
     * <p>
     * TEST ROLLBACK:
     * Body với detail có content = null:
     * {
     * "title": "Test Rollback",
     * "details": [
     * {"detailType": "NOTE", "content": "Detail 1", "priority": 1},
     * {"detailType": "NOTE", "content": null, "priority": 2}
     * ]
     * }
     * Expected: 500 Error
     * Verify: SELECT * FROM task WHERE title = 'Test Rollback';  → 0 rows (rolled back!)
     */
    @Transactional
    @Override
    public Task createTaskWithDetails(CreateTaskRequest request) {
        log.info("[TX] Creating task with {} details",
                request.getDetails() != null ? request.getDetails().size() : 0);

        // Step 1: Create Task
        Task task = new Task();
        task.setTitle(request.getTitle());
        task.setDescription(request.getDescription());
        task.setStatus(request.getStatus() != null ? request.getStatus() : "PENDING");

        Task savedTask = taskRepository.save(task);
        log.info("Task created: {}", savedTask.getId());

        // Step 2: Create TaskDetails
        if (request.getDetails() != null && !request.getDetails().isEmpty()) {
            for (var detailReq : request.getDetails()) {
                TaskDetail detail = new TaskDetail();
                detail.setTask(savedTask);
                detail.setDetailType(detailReq.getDetailType());
                detail.setContent(detailReq.getContent());
                detail.setPriority(detailReq.getPriority() != null ? detailReq.getPriority() : 1);
                detail.setEstimatedHours(detailReq.getEstimatedHours());

                taskDetailRepository.save(detail);
                log.info("Detail saved: {}", detail.getId());
            }
        }

        log.info("🎉 Transaction completed - Task + {} details created",
                request.getDetails() != null ? request.getDetails().size() : 0);
        return savedTask;
    }

    /**
     * CREATE - Thêm Detail vào Task có sẵn
     * <p>
     * TRANSACTION: CẦN @Transactional
     * - Read task + Write detail phải atomic
     * - Nếu task not found hoặc detail save fail → rollback
     * <p>
     * USE CASE: Bổ sung việc vào kế hoạch
     * - Thêm bài tập vào gym plan
     * - Thêm món ăn vào thực đơn
     * - Thêm công việc vào sprint
     * <p>
     * TEST POSTMAN:
     * POST /api/tasks/1/details
     * Body:
     * {
     * "detailType": "NOTE",
     * "content": "Nhớ mua dầu ăn thêm",
     * "priority": 2,
     * "estimatedHours": 0.2
     * }
     * <p>
     * TEST NOT FOUND:
     * POST /api/tasks/999/details  → 404 Error
     */
    @Transactional
    @Override
    public Task addDetailToTask(Long taskId, TaskDetail detail) {
        log.info("[TX] Adding detail to task: {}", taskId);

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new RuntimeException("Task not found with id: " + taskId));

        detail.setTask(task);
        TaskDetail savedDetail = taskDetailRepository.save(detail);
        log.info("Detail {} added to task {}", savedDetail.getId(), taskId);

        return task;
    }

    /**
     * SCENARIO 2: INSERT Task + UPDATE Existing Details
     * <p>
     * TRANSACTION: BẮT BUỘC @Transactional
     * - Insert new task + Update existing details from another task
     * - Atomic operation
     * <p>
     * USE CASE: Copy công thức và điều chỉnh
     * - Copy công thức nấu ăn tuần trước, tăng/giảm nguyên liệu
     * - Clone workout plan và adjust sets/reps
     * - Duplicate project template và modify requirements
     * <p>
     * TEST POSTMAN:
     * POST /api/tasks/create-and-update-details
     * Body:
     * {
     * "newTask": {
     * "title": "Nấu phở tuần 2",
     * "description": "Copy từ tuần 1 nhưng tăng nguyên liệu",
     * "status": "PENDING"
     * },
     * "detailIdsToUpdate": [1, 2, 3],
     * "updatedContents": [
     * "Mua 700g xương bò (tăng từ 500g)",
     * "Mua 1.5 kg bánh phở (tăng từ 1 kg)",
     * "Ninh xương 4 tiếng (tăng từ 3 tiếng)"
     * ]
     * }
     * <p>
     * TEST ROLLBACK:
     * Body với content null ở update thứ 2:
     * Expected: New task KHÔNG được tạo, details KHÔNG được update
     * <p>
     * Verify:
     * SELECT * FROM task WHERE title = 'Nấu phở tuần 2';  → 0 rows
     * SELECT content FROM task_detail WHERE id IN (1,2,3);  → Vẫn giữ content cũ
     */
    @Transactional
    public Task createTaskAndUpdateExistingDetails(
            Task newTask,
            List<Long> detailIdsToUpdate,
            List<String> updatedContents) {

        log.info("[TX] SCENARIO 2: INSERT Task + UPDATE {} existing details",
                detailIdsToUpdate.size());

        if (detailIdsToUpdate.size() != updatedContents.size()) {
            throw new IllegalArgumentException("Number of IDs and contents must match");
        }

        // Step 1: INSERT new Task
        Task savedTask = taskRepository.save(newTask);
        log.info("New task created: {}", savedTask.getId());

        // Step 2: UPDATE existing Details from another task
        for (int i = 0; i < detailIdsToUpdate.size(); i++) {
            Long detailId = detailIdsToUpdate.get(i);
            String newContent = updatedContents.get(i);

            TaskDetail detail = taskDetailRepository.findById(detailId)
                    .orElseThrow(() -> new RuntimeException("Detail not found: " + detailId));

            String oldContent = detail.getContent();
            detail.setContent(newContent);
            taskDetailRepository.save(detail);

            log.info("Detail {} updated: {} → {}", detailId,
                    oldContent.substring(0, Math.min(20, oldContent.length())),
                    newContent.substring(0, Math.min(20, newContent.length())));
        }

        log.info("SCENARIO 2 completed - New task created + {} details updated",
                detailIdsToUpdate.size());
        return savedTask;
    }

    // READ OPERATIONS

    /**
     * READ - Get Task by ID (simple)
     * <p>
     * TRANSACTION: KHÔNG CẦN @Transactional
     * - Single read operation
     * - Không access lazy associations
     * - Performance tốt nhất (no transaction overhead)
     * <p>
     * TEST POSTMAN:
     * GET /api/tasks/1
     * Expected: Task info WITHOUT details
     */
    @Override
    public Task getTaskById(Long id) {
        log.info("[TX] Getting task: {}", id);
        return taskRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Task not found with id: " + id));
    }

    /**
     * READ - Get Task WITH Details
     * <p>
     * TRANSACTION: CẦN @Transactional(readOnly = true)
     * - Access lazy-loaded details collection
     * - Không có transaction → LazyInitializationException
     * - readOnly = true → Performance optimization
     * <p>
     * BENEFITS của readOnly:
     * - Skip dirty checking (faster)
     * - Database can optimize read-only queries
     * - Clear intent: This method doesn't modify data
     * <p>
     * TEST POSTMAN:
     * GET /api/tasks/1/with-details
     * Expected: Task info WITH details array
     * <p>
     * TEST WITHOUT @Transactional:
     * Comment annotation → Call API → 500 LazyInitializationException
     */
    @Transactional(readOnly = true)
    @Override
    public Task getTaskWithDetails(Long id) {
        log.info("[READ-ONLY TX] Getting task with details: {}", id);

        Task task = taskRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new RuntimeException("Task not found with id: " + id));

        // Force initialize lazy collection trong transaction context
        int detailCount = task.getDetails().size();
        log.info("Task has {} details", detailCount);

        return task;
    }

    /**
     * READ - Get All Tasks
     * <p>
     * TRANSACTION: KHÔNG CẦN @Transactional
     * - Simple list query
     * - No lazy loading
     * <p>
     * TEST POSTMAN:
     * GET /api/tasks
     */
    @Override
    public List<Task> getAllTasks() {
        log.info("[NO TX] Getting all tasks");
        return taskRepository.findAll();
    }

    /**
     * READ - Get All Tasks WITH Details
     * <p>
     * TRANSACTION: CẦN @Transactional(readOnly = true)
     * - Multiple objects with lazy associations
     * - Use JOIN FETCH để tránh N+1 problem
     * <p>
     * TEST POSTMAN:
     * GET /api/tasks/all-with-details
     */
    @Transactional(readOnly = true)
    @Override
    public List<Task> getAllTasksWithDetails() {
        log.info("[READ-ONLY TX] Getting all tasks with details");
        return taskRepository.findAllWithDetails();
    }

    /**
     * READ - Get by Status
     * <p>
     * TRANSACTION: KHÔNG CẦN
     * <p>
     * TEST POSTMAN:
     * GET /api/tasks/search?status=PENDING
     */
    @Override
    public List<Task> getTasksByStatus(String status) {
        log.info("[NO TX] Getting tasks with status: {}", status);
        return taskRepository.findByStatus(status);
    }

    /**
     * READ - Search by Title
     * <p>
     * TRANSACTION: KHÔNG CẦN
     * <p>
     * TEST POSTMAN:
     * GET /api/tasks/search-by-title?keyword=gym
     */
    @Override
    public List<Task> searchTasksByTitle(String keyword) {
        log.info("[NO TX] Searching tasks: {}", keyword);
        return taskRepository.findByTitleContainingIgnoreCase(keyword);
    }

    // UPDATE OPERATIONS

    /**
     * UPDATE - Update Task basic info
     * <p>
     * TRANSACTION: CẦN @Transactional
     * - Read + Write operations
     * - Nếu update fail → rollback
     * <p>
     * USE CASE: Điều chỉnh thông tin task
     * - Đổi tên task
     * - Update description
     * - Change status
     * <p>
     * TEST POSTMAN:
     * PUT /api/tasks/1
     * Body:
     * {
     * "title": "Nấu cơm tối - Updated",
     * "description": "Thêm món canh",
     * "status": "IN_PROGRESS"
     * }
     * <p>
     * Verify: SELECT title, status FROM task WHERE id = 1;
     */
    @Transactional
    @Override
    public Task updateTask(Long id, UpdateTaskRequest request) {
        log.info("[TX] Updating task: {}", id);

        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Task not found with id: " + id));

        if (request.getTitle() != null) {
            task.setTitle(request.getTitle());
        }
        if (request.getDescription() != null) {
            task.setDescription(request.getDescription());
        }
        if (request.getStatus() != null) {
            task.setStatus(request.getStatus());
        }

        Task updatedTask = taskRepository.save(task);
        log.info("Task updated: {}", updatedTask.getId());

        return updatedTask;
    }

    /**
     * UPDATE Task + INSERT Detail (COMPLEX ATOMIC OPERATION)
     * <p>
     * TRANSACTION: BẮT BUỘC @Transactional
     * - Update task + Insert detail phải atomic
     * - Nếu insert detail fail → rollback update task
     * - Đảm bảo consistency
     * <p>
     * USE CASE: Cập nhật kế hoạch và thêm việc mới
     * - Update gym plan title + Add new exercise
     * - Update cooking plan + Add new ingredient
     * - Update work sprint + Add new subtask
     * <p>
     * TEST POSTMAN:
     * PUT /api/tasks/1/update-and-add-detail
     * Body:
     * {
     * "title": "Nấu cơm tối - Nâng cao",
     * "status": "IN_PROGRESS",
     * "detail": {
     * "detailType": "REQUIREMENT",
     * "content": "Thêm món soup",
     * "priority": 3
     * }
     * }
     * <p>
     * TEST ROLLBACK:
     * Body với detail content = null:
     * {
     * "title": "This will be rolled back",
     * "detail": {"detailType": "NOTE", "content": null}
     * }
     * Expected: 500 Error
     * Verify: SELECT title FROM task WHERE id = 1;
     * Result: Title KHÔNG thay đổi (rolled back!)
     */
    @Transactional
    @Override
    public Task updateTaskAndAddDetail(Long id, UpdateTaskRequest request, TaskDetail detail) {
        log.info("[TX] Updating task {} and adding detail", id);

        // Step 1: Update task
        Task task = updateTask(id, request);
        log.info("Task updated");

        // Step 2: Add new detail
        detail.setTask(task);
        taskDetailRepository.save(detail);
        log.info("Detail added");

        return task;
    }

    /**
     * UPDATE - Update Status only
     * <p>
     * TRANSACTION: CẦN @Transactional
     * <p>
     * TEST POSTMAN:
     * PATCH /api/tasks/1/status
     * Body: {"status": "COMPLETED"}
     */
    @Transactional
    @Override
    public Task updateTaskStatus(Long id, String newStatus) {
        log.info("[TX] Updating status of task {} to: {}", id, newStatus);

        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Task not found with id: " + id));

        task.setStatus(newStatus);
        Task updatedTask = taskRepository.save(task);
        log.info("Status updated");

        return updatedTask;
    }

    /**
     * UPDATE - Update TaskDetail
     * <p>
     * TRANSACTION: CẦN @Transactional
     * <p>
     * TEST POSTMAN:
     * PUT /api/tasks/1/details/5
     * Body:
     * {
     * "detailType": "REQUIREMENT",
     * "content": "Mua thêm gia vị",
     * "priority": 4
     * }
     */
    @Transactional
    @Override
    public TaskDetail updateTaskDetail(Long taskId, Long detailId, TaskDetail updatedDetail) {
        log.info("[TX] Updating detail {} of task {}", detailId, taskId);

        TaskDetail detail = taskDetailRepository.findById(detailId)
                .orElseThrow(() -> new RuntimeException("Detail not found with id: " + detailId));

        if (!detail.getTask().getId().equals(taskId)) {
            throw new RuntimeException("Detail does not belong to task");
        }

        detail.setDetailType(updatedDetail.getDetailType());
        detail.setContent(updatedDetail.getContent());
        detail.setPriority(updatedDetail.getPriority());
        detail.setEstimatedHours(updatedDetail.getEstimatedHours());

        TaskDetail saved = taskDetailRepository.save(detail);
        log.info("Detail updated");

        return saved;
    }

    /**
     * SCENARIO 4: UPDATE Task + UPDATE Multiple Details
     * <p>
     * TRANSACTION: BẮT BUỘC @Transactional
     * - Update task info + Update multiple details cùng lúc
     * - All updates must succeed or all rollback
     * <p>
     * USE CASE: Điều chỉnh kế hoạch và chi tiết
     * - Đổi thời gian đi chợ + tăng số lượng các món mua
     * - Update gym plan title + increase weights/reps
     * - Change project deadline + adjust task estimates
     * <p>
     * TEST POSTMAN:
     * PUT /api/tasks/{taskId}/update-with-details
     * Body:
     * {
     * "taskUpdate": {
     * "title": "Đi chợ - Chiều thứ 7",
     * "description": "Mua nhiều hơn cho bữa tiệc",
     * "status": "IN_PROGRESS"
     * },
     * "detailUpdates": [
     * {
     * "detailId": 5,
     * "content": "Mua 5 kg gạo (tăng từ 2 kg)",
     * "priority": 4
     * },
     * {
     * "detailId": 6,
     * "content": "Mua 2 lít dầu ăn (tăng từ 1 lít)",
     * "priority": 4
     * },
     * {
     * "detailId": 7,
     * "content": "Mua 1 kg thịt (tăng từ 500g)",
     * "priority": 3
     * }
     * ]
     * }
     * <p>
     * TEST ROLLBACK:
     * Body với detail update thứ 2 có content = null:
     * Expected: Task title KHÔNG đổi, tất cả details KHÔNG đổi
     * <p>
     * Verify:
     * SELECT title FROM task WHERE id = ?;  → Vẫn title cũ
     * SELECT content FROM task_detail WHERE id = 5;  → Vẫn content cũ
     */
    @Transactional
    public Task updateTaskWithDetails(
            Long taskId,
            UpdateTaskRequest taskUpdate,
            List<DetailUpdate> detailUpdates) {

        log.info("[TX] SCENARIO 4: UPDATE Task + UPDATE {} details",
                detailUpdates.size());

        // Step 1: UPDATE Task
        Task task = updateTask(taskId, taskUpdate);
        log.info("Task updated: {}", task.getTitle());

        // Step 2: UPDATE multiple Details
        for (DetailUpdate du : detailUpdates) {
            TaskDetail detail = taskDetailRepository.findById(du.getDetailId())
                    .orElseThrow(() -> new RuntimeException("Detail not found: " + du.getDetailId()));

            if (!detail.getTask().getId().equals(taskId)) {
                throw new RuntimeException("Detail does not belong to this task");
            }

            String oldContent = detail.getContent();
            detail.setContent(du.getContent());
            detail.setPriority(du.getPriority());
            detail.setEstimatedHours(du.getEstimatedHours());

            taskDetailRepository.save(detail);
            log.info("Detail {} updated", detail.getId());
        }

        log.info("SCENARIO 4 completed - Task + {} details updated",
                detailUpdates.size());
        return task;
    }

    /**
     * SCENARIO 5: UPDATE Task + DELETE Completed Details
     * <p>
     * TRANSACTION: BẮT BUỘC @Transactional
     * - Update task progress + Delete completed items
     * - Ensure progress % matches remaining items
     * <p>
     * USE CASE: Hoàn thành và dọn dẹp
     * - Dọn nhà: Hoàn thành 2/5 việc → xóa 2 việc đã làm
     * - Checklist: Mark done → remove from list
     * - Sprint: Complete stories → archive them
     * <p>
     * TEST POSTMAN:
     * PUT /api/tasks/{taskId}/complete-and-cleanup
     * Body:
     * {
     * "completedDetailIds": [8, 9],
     * "progressMessage": "40% hoàn thành"
     * }
     * <p>
     * Before: Task có 5 details (ids: 8,9,10,11,12)
     * After: Task updated + chỉ còn 3 details (ids: 10,11,12)
     * <p>
     * TEST ROLLBACK:
     * Body với completedDetailIds chứa ID không tồn tại:
     * {
     * "completedDetailIds": [8, 999],
     * "progressMessage": "Test rollback"
     * }
     * Expected: Task title KHÔNG đổi, detail 8 KHÔNG bị xóa
     * <p>
     * Verify:
     * SELECT COUNT(*) FROM task_detail WHERE task_id = ?;  → Vẫn 5 (không xóa)
     * SELECT title FROM task WHERE id = ?;  → Không có "Test rollback"
     */
    @Transactional
    public Task updateTaskAndDeleteCompletedDetails(
            Long taskId,
            List<Long> completedDetailIds,
            String progressMessage) {

        log.info("[TX] SCENARIO 5: UPDATE Task + DELETE {} completed details",
                completedDetailIds.size());

        // Step 1: Count and calculate progress
        Long totalDetails = taskDetailRepository.countByTaskId(taskId);
        Long remainingDetails = totalDetails - completedDetailIds.size();
        double progressPercent = ((double) completedDetailIds.size() / totalDetails) * 100;

        // Step 2: UPDATE Task with progress
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new RuntimeException("Task not found"));

        String baseTitle = task.getTitle().split(" - ")[0]; // Remove old progress if exists
        task.setTitle(String.format("%s - %s", baseTitle, progressMessage));
        task.setStatus("IN_PROGRESS");

        Task updatedTask = taskRepository.save(task);
        log.info("Task updated with progress: {}", updatedTask.getTitle());

        // Step 3: DELETE completed Details
        for (Long detailId : completedDetailIds) {
            TaskDetail detail = taskDetailRepository.findById(detailId)
                    .orElseThrow(() -> new RuntimeException("Detail not found: " + detailId));

            if (!detail.getTask().getId().equals(taskId)) {
                throw new RuntimeException("Detail does not belong to this task");
            }

            log.info("Deleting completed detail: {}", detail.getContent());
            taskDetailRepository.delete(detail);
        }

        log.info("SCENARIO 5 completed - Task updated + {} details deleted, {} remaining",
                completedDetailIds.size(), remainingDetails);
        return updatedTask;
    }

    // DELETE OPERATIONS

    /**
     * DELETE - Delete Task (CASCADE delete details)
     * <p>
     * TRANSACTION: CẦN @Transactional
     * - Delete task + Cascade delete details
     * - Atomic operation
     * <p>
     * TEST POSTMAN:
     * DELETE /api/tasks/1
     * <p>
     * Verify CASCADE:
     * Before: SELECT COUNT(*) FROM task_detail WHERE task_id = 1;  → N rows
     * After:  SELECT COUNT(*) FROM task_detail WHERE task_id = 1;  → 0 rows
     */
    @Transactional
    @Override
    public void deleteTask(Long id) {
        log.info("[TX] Deleting task: {}", id);

        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Task not found with id: " + id));

        Long detailCount = taskDetailRepository.countByTaskId(id);
        taskRepository.delete(task);

        log.info("Task deleted (cascade deleted {} details)", detailCount);
    }

    /**
     * DELETE - Delete TaskDetail
     * <p>
     * TRANSACTION: CẦN @Transactional
     * <p>
     * TEST POSTMAN:
     * DELETE /api/tasks/1/details/5
     */
    @Transactional
    @Override
    public void deleteTaskDetail(Long taskId, Long detailId) {
        log.info("[TX] Deleting detail {} from task {}", detailId, taskId);

        TaskDetail detail = taskDetailRepository.findById(detailId)
                .orElseThrow(() -> new RuntimeException("Detail not found with id: " + detailId));

        if (!detail.getTask().getId().equals(taskId)) {
            throw new RuntimeException("Detail does not belong to task");
        }

        taskDetailRepository.delete(detail);
        log.info("Detail deleted");
    }

    /**
     * DELETE - Delete low priority details
     * <p>
     * TRANSACTION: CẦN @Transactional
     * - Load task + Remove details + Save
     * - All operations phải atomic
     * <p>
     * USE CASE: Dọn dẹp completed items
     * <p>
     * TEST POSTMAN:
     * DELETE /api/tasks/1/details/low-priority?maxPriority=2
     * <p>
     * Verify: SELECT * FROM task_detail WHERE task_id = 1;
     * Result: Chỉ còn details có priority > 2
     */
    @Transactional
    @Override
    public void deleteLowPriorityDetails(Long taskId, Integer maxPriority) {
        log.info("[TX] Deleting details with priority <= {} from task {}",
                maxPriority, taskId);

        Task task = taskRepository.findByIdWithDetails(taskId)
                .orElseThrow(() -> new RuntimeException("Task not found with id: " + taskId));

        int removedCount = 0;
        task.getDetails().removeIf(detail -> {
            if (detail.getPriority() <= maxPriority) {
                log.info("🗑️ Removing detail {} (priority: {})",
                        detail.getId(), detail.getPriority());
                return true;
            }
            return false;
        });

        taskRepository.save(task);
        log.info("Low priority details deleted");
    }

    // IsCompleted? OPERATIONS - PROPAGATION

    /**
     * BUSINESS - Complete a Task
     * <p>
     * TRANSACTION: CẦN @Transactional (REQUIRED - default)
     * <p>
     * TEST POSTMAN:
     * POST /api/tasks/1/complete
     */
    @Transactional
    @Override
    public Task completeTask(Long id) {
        log.info("[TX] Completing task: {}", id);
        return updateTaskStatus(id, "COMPLETED");
    }

    /**
     * BUSINESS - Complete Multiple Tasks
     * <p>
     * TRANSACTION PROPAGATION:
     * - Outer: @Transactional (REQUIRED)
     * - Inner: completeTaskIndependently() uses REQUIRES_NEW
     * <p>
     * BEHAVIOR:
     * - Mỗi task complete trong separate transaction
     * - Nếu task 3 fail → Task 1, 2, 4, 5 vẫn completed
     * - Independent commits
     * <p>
     * USE CASE: Batch operations cần independent success
     * <p>
     * TEST POSTMAN:
     * POST /api/tasks/complete-multiple
     * Body: {"taskIds": [1, 2, 999, 4, 5]}
     * <p>
     * Expected: Tasks 1, 2, 4, 5 completed; Task 999 skipped (not found)
     * <p>
     * Verify: SELECT id, status FROM task WHERE id IN (1,2,999,4,5);
     * Result: 1,2,4,5 = COMPLETED; 999 không tồn tại
     */
    @Transactional
    @Override
    public void completeMultipleTasks(List<Long> taskIds) {
        log.info("[TX] Batch completing {} tasks", taskIds.size());

        int successCount = 0;
        int failCount = 0;

        for (Long taskId : taskIds) {
            try {
                completeTaskIndependently(taskId);
                successCount++;
            } catch (Exception e) {
                failCount++;
                log.error("Failed to complete task {}: {}", taskId, e.getMessage());
            }
        }

        log.info("Batch completed: {} success, {} failed", successCount, failCount);
    }

    /**
     * Helper với REQUIRES_NEW propagation
     * <p>
     * PROPAGATION: REQUIRES_NEW
     * - Suspend outer transaction
     * - Create new transaction
     * - Commit independently
     * - Resume outer transaction
     * <p>
     * WHY REQUIRES_NEW:
     * - Muốn commit ngay cả khi outer transaction rollback
     * - Independent lifecycle
     * - Logging, auditing scenarios
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void completeTaskIndependently(Long taskId) {
        log.info("[NEW TX] Completing task independently: {}", taskId);
        completeTask(taskId);
    }

    /**
     * COUNT - Count details
     * <p>
     * TRANSACTION: @Transactional(readOnly = true)
     * - Simple read but good practice để consistent
     * <p>
     * TEST POSTMAN:
     * GET /api/tasks/1/details/count
     */
    @Transactional(readOnly = true)
    @Override
    public Long countTaskDetails(Long taskId) {
        log.info("[READ-ONLY TX] Counting details for task: {}", taskId);
        return taskDetailRepository.countByTaskId(taskId);
    }

    // ---------------------------------------
    // Helper class cho Scenario 4
    public static class DetailUpdate {
        private Long detailId;
        private String content;
        private Integer priority;
        private BigDecimal estimatedHours;

        public DetailUpdate() {}

        public DetailUpdate(Long detailId, String content, Integer priority,
                            BigDecimal estimatedHours) {
            this.detailId = detailId;
            this.content = content;
            this.priority = priority;
            this.estimatedHours = estimatedHours;
        }

        // Getters and Setters
        public Long getDetailId() { return detailId; }
        public void setDetailId(Long detailId) { this.detailId = detailId; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public Integer getPriority() { return priority; }
        public void setPriority(Integer priority) { this.priority = priority; }
        public BigDecimal getEstimatedHours() { return estimatedHours; }
        public void setEstimatedHours(BigDecimal estimatedHours) {
            this.estimatedHours = estimatedHours;
        }
    }
}