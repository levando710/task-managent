package edu.ptit.taskmanagement.attachment.application.service;

import edu.ptit.taskmanagement.attachment.api.dto.AttachmentResponse;
import edu.ptit.taskmanagement.attachment.application.mapper.AttachmentResponseMapper;
import edu.ptit.taskmanagement.attachment.application.storage.AttachmentDownload;
import edu.ptit.taskmanagement.attachment.application.storage.ObjectStorage;
import edu.ptit.taskmanagement.attachment.domain.entity.Attachment;
import edu.ptit.taskmanagement.attachment.infrastructure.repository.AttachmentRepository;
import edu.ptit.taskmanagement.common.exception.NotFoundException;
import edu.ptit.taskmanagement.common.exception.UnprocessableEntityException;
import edu.ptit.taskmanagement.member.application.service.ProjectPermissionService;
import edu.ptit.taskmanagement.member.domain.entity.ProjectMember;
import edu.ptit.taskmanagement.member.domain.enums.ProjectRole;
import edu.ptit.taskmanagement.project.application.port.ProjectAttachmentCleanup;
import edu.ptit.taskmanagement.task.application.port.TaskAttachmentCleanup;
import edu.ptit.taskmanagement.task.domain.entity.Task;
import edu.ptit.taskmanagement.task.infrastructure.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class AttachmentService implements TaskAttachmentCleanup, ProjectAttachmentCleanup {
    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;
    private static final long MAX_FILES_PER_TASK = 5;
    private static final Set<ProjectRole> WRITE_ROLES = Set.of(ProjectRole.OWNER, ProjectRole.EDITOR);
    private static final Map<String, String> ALLOWED_TYPES = Map.of(
            "jpg", "image/jpeg",
            "jpeg", "image/jpeg",
            "png", "image/png",
            "pdf", "application/pdf",
            "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    );

    private final AttachmentRepository attachmentRepository;
    private final TaskRepository taskRepository;
    private final ProjectPermissionService projectPermissionService;
    private final AttachmentResponseMapper responseMapper;
    private final ObjectStorage objectStorage;

    public AttachmentService(
            AttachmentRepository attachmentRepository,
            TaskRepository taskRepository,
            ProjectPermissionService projectPermissionService,
            AttachmentResponseMapper responseMapper,
            ObjectStorage objectStorage
    ) {
        this.attachmentRepository = attachmentRepository;
        this.taskRepository = taskRepository;
        this.projectPermissionService = projectPermissionService;
        this.responseMapper = responseMapper;
        this.objectStorage = objectStorage;
    }

    @Transactional
    public AttachmentResponse upload(Long taskId, Long userId, MultipartFile file) {
        Task task = requireTaskForUpdate(taskId);
        ProjectMember member = projectPermissionService.requireRole(
                task.getProject().getId(), userId, WRITE_ROLES
        );
        validateCapacity(taskId);
        String filename = normalizeFilename(file.getOriginalFilename());
        String contentType = validateFile(filename, file);
        String objectKey = "tasks/%d/%s-%s".formatted(taskId, UUID.randomUUID(), filename);

        try {
            objectStorage.store(objectKey, file.getInputStream(), file.getSize(), contentType);
            Attachment attachment = attachmentRepository.saveAndFlush(new Attachment(
                    task, member.getUser(), objectKey, filename, contentType, file.getSize()
            ));
            return responseMapper.toResponse(attachment);
        } catch (IOException exception) {
            throw invalid("ATTACHMENT_READ_FAILED", "The uploaded file could not be read");
        } catch (RuntimeException exception) {
            safelyDelete(objectKey);
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public List<AttachmentResponse> findAll(Long taskId, Long userId) {
        Task task = requireTask(taskId);
        projectPermissionService.requireMember(task.getProject().getId(), userId);
        return attachmentRepository.findAllByTaskIdOrderByCreatedAtAscIdAsc(taskId).stream()
                .map(responseMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AttachmentDownload download(Long attachmentId, Long userId) {
        Attachment attachment = requireAttachment(attachmentId);
        Task task = attachment.getTask();
        projectPermissionService.requireMember(task.getProject().getId(), userId);
        byte[] content = objectStorage.load(attachment.getObjectKey()).content();
        return new AttachmentDownload(
                attachment.getOriginalFilename(), attachment.getContentType(), content
        );
    }

    @Transactional
    public void delete(Long attachmentId, Long userId) {
        Attachment attachment = requireAttachment(attachmentId);
        Task task = attachment.getTask();
        projectPermissionService.requireRole(task.getProject().getId(), userId, WRITE_ROLES);
        objectStorage.delete(attachment.getObjectKey());
        attachmentRepository.delete(attachment);
    }

    @Override
    @Transactional
    public void deleteAllForTask(Long taskId) {
        List<Attachment> attachments = attachmentRepository.findAllByTaskIdOrderByCreatedAtAscIdAsc(taskId);
        attachments.forEach(attachment -> objectStorage.delete(attachment.getObjectKey()));
        attachmentRepository.deleteAll(attachments);
    }

    @Override
    @Transactional
    public void deleteAllForProject(Long projectId) {
        List<Attachment> attachments = attachmentRepository.findAllByTaskProjectId(projectId);
        attachments.forEach(attachment -> objectStorage.delete(attachment.getObjectKey()));
        attachmentRepository.deleteAll(attachments);
    }

    private Task requireTask(Long taskId) {
        return taskRepository.findById(taskId)
                .orElseThrow(() -> new NotFoundException("TASK_NOT_FOUND", "Task not found"));
    }

    private Task requireTaskForUpdate(Long taskId) {
        return taskRepository.findByIdForUpdate(taskId)
                .orElseThrow(() -> new NotFoundException("TASK_NOT_FOUND", "Task not found"));
    }

    private Attachment requireAttachment(Long attachmentId) {
        return attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new NotFoundException("ATTACHMENT_NOT_FOUND", "Attachment not found"));
    }

    private void validateCapacity(Long taskId) {
        if (attachmentRepository.countByTaskId(taskId) >= MAX_FILES_PER_TASK) {
            throw invalid("ATTACHMENT_LIMIT_REACHED", "A task can have at most 5 attachments");
        }
    }

    private String validateFile(String filename, MultipartFile file) {
        if (file.isEmpty() || file.getSize() > MAX_FILE_SIZE) {
            throw invalid("ATTACHMENT_SIZE_INVALID", "Attachment must be between 1 byte and 10 MB");
        }
        String extension = extensionOf(filename);
        String expectedType = ALLOWED_TYPES.get(extension);
        if (expectedType == null || !expectedType.equalsIgnoreCase(file.getContentType())) {
            throw invalid("ATTACHMENT_TYPE_INVALID", "Only JPG, PNG, PDF and DOCX files are allowed");
        }
        return expectedType;
    }

    private String normalizeFilename(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            throw invalid("ATTACHMENT_NAME_INVALID", "Attachment filename is required");
        }
        String filename = originalFilename.replace('\\', '/');
        filename = filename.substring(filename.lastIndexOf('/') + 1).trim();
        if (filename.isBlank() || filename.length() > 255 || filename.contains("..")) {
            throw invalid("ATTACHMENT_NAME_INVALID", "Attachment filename is invalid");
        }
        return filename;
    }

    private String extensionOf(String filename) {
        int separator = filename.lastIndexOf('.');
        return separator < 0 ? "" : filename.substring(separator + 1).toLowerCase(Locale.ROOT);
    }

    private UnprocessableEntityException invalid(String code, String message) {
        return new UnprocessableEntityException(code, message, Map.of());
    }

    private void safelyDelete(String objectKey) {
        try {
            objectStorage.delete(objectKey);
        } catch (RuntimeException ignored) {
            // The original failure remains the primary error; object cleanup can be retried operationally.
        }
    }
}
