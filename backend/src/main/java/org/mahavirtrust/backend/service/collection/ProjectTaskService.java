package org.mahavirtrust.backend.service.collection;

import org.mahavirtrust.backend.entity.*;
import org.mahavirtrust.backend.repository.*;
import org.mahavirtrust.backend.service.AuditLogService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Year;
import java.util.Set;
import java.util.UUID;

@Service
public class ProjectTaskService {

    private static final Set<String> VALID_PRIORITIES = Set.of("LOW", "MEDIUM", "HIGH", "URGENT");
    private static final Set<String> STAFF_ALLOWED_STATUSES = Set.of("IN_PROGRESS", "BLOCKED", "SUBMITTED_FOR_REVIEW");
    private static final Set<String> ADMIN_ALLOWED_STATUSES = Set.of(
            "NOT_STARTED", "IN_PROGRESS", "BLOCKED", "SUBMITTED_FOR_REVIEW", "COMPLETED", "CANCELLED"
    );

    private final ProjectTaskRepository taskRepository;
    private final TaskActivityHistoryRepository historyRepository;
    private final CollectionProjectRepository projectRepository;
    private final StaffProfileRepository staffRepository;
    private final ProjectAssignmentRepository assignmentRepository;
    private final WorkforceNotificationService notificationService;
    private final AuditLogService auditLogService;

    public ProjectTaskService(
            ProjectTaskRepository taskRepository,
            TaskActivityHistoryRepository historyRepository,
            CollectionProjectRepository projectRepository,
            StaffProfileRepository staffRepository,
            ProjectAssignmentRepository assignmentRepository,
            WorkforceNotificationService notificationService,
            AuditLogService auditLogService) {
        this.taskRepository = taskRepository;
        this.historyRepository = historyRepository;
        this.projectRepository = projectRepository;
        this.staffRepository = staffRepository;
        this.assignmentRepository = assignmentRepository;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public ProjectTask createTask(
            Long projectId,
            Long staffId,
            String title,
            String description,
            String priority,
            LocalDate startDate,
            LocalDate dueDate,
            String actorUsername,
            String ipAddress) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Task title is required.");
        }
        CollectionProject project = projectRepository.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project not found."));
        if ("CLOSED".equals(project.getStatus()) || "ARCHIVED".equals(project.getStatus())) {
            throw new IllegalStateException("Cannot create tasks on a " + project.getStatus() + " project.");
        }
        StaffProfile staff = staffRepository.findById(staffId)
                .orElseThrow(() -> new IllegalArgumentException("Staff profile not found."));
        if (!"ACTIVE".equals(staff.getStatus())) {
            throw new IllegalStateException("Cannot assign tasks to inactive/suspended staff.");
        }
        boolean assigned = assignmentRepository.findByProject_IdAndStaff_Id(projectId, staffId)
                .map(ProjectAssignment::isActive)
                .orElse(false);
        if (!assigned) {
            throw new IllegalStateException("Staff must be actively assigned to the project before task assignment.");
        }

        String normPriority = priority != null ? priority.trim().toUpperCase() : "MEDIUM";
        if (!VALID_PRIORITIES.contains(normPriority)) {
            throw new IllegalArgumentException("Invalid task priority: " + priority);
        }

        ProjectTask task = new ProjectTask();
        task.setTaskReference("MECT-TSK-" + Year.now().getValue() + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        task.setProject(project);
        task.setAssignedStaff(staff);
        task.setTitle(title.trim());
        task.setDescription(description != null ? description.trim() : null);
        task.setPriority(normPriority);
        task.setStartDate(startDate != null ? startDate : LocalDate.now());
        task.setDueDate(dueDate);
        task.setStatus("NOT_STARTED");
        task.setAssignedBy(actorUsername);
        ProjectTask saved = taskRepository.save(task);

        recordHistory(saved, null, "NOT_STARTED", actorUsername, "Assigned task to " + staff.getStaffCode());
        auditLogService.record(actorUsername, "TASK_CREATED", "PROJECT_TASK",
                saved.getTaskReference(), ipAddress, project.getProjectCode() + " -> " + staff.getStaffCode());
        notificationService.notifyUser(
                staff.getAdminUser().getUsername(),
                staff.getAdminUser().getRole().name(),
                "TASK_ASSIGNED",
                "New Task: " + saved.getTitle(),
                "Assigned on " + project.getName() + " (" + saved.getTaskReference() + ")" + (dueDate != null ? " — Due " + dueDate : ""),
                "PROJECT_TASK",
                saved.getTaskReference()
        );
        return saved;
    }

    @Transactional
    public ProjectTask updateTaskByStaff(
            Long taskId,
            String newStatus,
            String completionNotes,
            String evidenceDocRef,
            String staffUsername,
            String ipAddress) {
        StaffProfile staff = staffRepository.findByAdminUser_Username(staffUsername)
                .orElseThrow(() -> new AccessDeniedException("Staff profile not found."));
        ProjectTask task = taskRepository.findById(taskId)
                .orElseThrow(() -> new IllegalArgumentException("Task not found."));
        if (!task.getAssignedStaff().getId().equals(staff.getId())) {
            throw new AccessDeniedException("Cannot update a task assigned to another staff member.");
        }
        String normStatus = newStatus != null ? newStatus.trim().toUpperCase() : "";
        if (!STAFF_ALLOWED_STATUSES.contains(normStatus)) {
            throw new AccessDeniedException("Staff can only transition tasks to IN_PROGRESS, BLOCKED, or SUBMITTED_FOR_REVIEW.");
        }
        if ("COMPLETED".equals(task.getStatus()) || "CANCELLED".equals(task.getStatus())) {
            throw new IllegalStateException("Cannot modify a " + task.getStatus() + " task.");
        }
        String prev = task.getStatus();
        task.setStatus(normStatus);
        if (completionNotes != null) task.setCompletionNotes(completionNotes.trim());
        if (evidenceDocRef != null && !evidenceDocRef.isBlank()) task.setEvidenceDocRef(evidenceDocRef.trim());
        ProjectTask saved = taskRepository.save(task);

        recordHistory(saved, prev, normStatus, staffUsername, completionNotes);
        auditLogService.record(staffUsername, "TASK_STAFF_UPDATED", "PROJECT_TASK",
                saved.getTaskReference(), ipAddress, prev + " -> " + normStatus);
        if ("SUBMITTED_FOR_REVIEW".equals(normStatus)) {
            notificationService.notifyFinanceAndAdmins(
                    staffUsername,
                    "TASK_SUBMITTED",
                    "Task Submitted for Review: " + saved.getTaskReference(),
                    staff.getAdminUser().getFullName() + " submitted '" + saved.getTitle() + "' for review.",
                    "PROJECT_TASK",
                    saved.getTaskReference()
            );
        }
        return saved;
    }

    @Transactional
    public ProjectTask reviewOrUpdateTaskByAdmin(
            Long taskId,
            String newStatus,
            String priority,
            LocalDate dueDate,
            String notes,
            String adminUsername,
            String ipAddress) {
        ProjectTask task = taskRepository.findById(taskId)
                .orElseThrow(() -> new IllegalArgumentException("Task not found."));
        String prev = task.getStatus();
        if (newStatus != null && !newStatus.isBlank()) {
            String norm = newStatus.trim().toUpperCase();
            if (!ADMIN_ALLOWED_STATUSES.contains(norm)) {
                throw new IllegalArgumentException("Invalid task status: " + newStatus);
            }
            task.setStatus(norm);
        }
        if (priority != null && !priority.isBlank()) {
            String normP = priority.trim().toUpperCase();
            if (!VALID_PRIORITIES.contains(normP)) {
                throw new IllegalArgumentException("Invalid priority: " + priority);
            }
            task.setPriority(normP);
        }
        if (dueDate != null) {
            task.setDueDate(dueDate);
        }
        ProjectTask saved = taskRepository.save(task);
        recordHistory(saved, prev, saved.getStatus(), adminUsername, notes);
        auditLogService.record(adminUsername, "TASK_ADMIN_UPDATED", "PROJECT_TASK",
                saved.getTaskReference(), ipAddress, prev + " -> " + saved.getStatus());
        notificationService.notifyUser(
                saved.getAssignedStaff().getAdminUser().getUsername(),
                saved.getAssignedStaff().getAdminUser().getRole().name(),
                "TASK_REVIEWED",
                "Task Updated: " + saved.getTaskReference(),
                "Status is now " + saved.getStatus() + (notes != null && !notes.isBlank() ? " — " + notes : ""),
                "PROJECT_TASK",
                saved.getTaskReference()
        );
        return saved;
    }

    private void recordHistory(ProjectTask task, String fromStatus, String toStatus, String actor, String notes) {
        TaskActivityHistory h = new TaskActivityHistory();
        h.setTask(task);
        h.setFromStatus(fromStatus);
        h.setToStatus(toStatus);
        h.setActorUsername(actor);
        h.setNotes(notes);
        historyRepository.save(h);
    }
}
