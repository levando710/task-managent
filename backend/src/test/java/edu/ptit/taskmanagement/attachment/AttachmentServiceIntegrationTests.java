package edu.ptit.taskmanagement.attachment;

import edu.ptit.taskmanagement.attachment.api.dto.AttachmentResponse;
import edu.ptit.taskmanagement.attachment.application.service.AttachmentService;
import edu.ptit.taskmanagement.attachment.application.storage.AttachmentDownload;
import edu.ptit.taskmanagement.attachment.application.storage.ObjectStorage;
import edu.ptit.taskmanagement.attachment.application.storage.StoredObject;
import edu.ptit.taskmanagement.common.exception.ForbiddenException;
import edu.ptit.taskmanagement.common.exception.UnprocessableEntityException;
import edu.ptit.taskmanagement.member.domain.entity.ProjectMember;
import edu.ptit.taskmanagement.member.domain.enums.ProjectRole;
import edu.ptit.taskmanagement.member.infrastructure.repository.ProjectMemberRepository;
import edu.ptit.taskmanagement.project.api.dto.CreateProjectRequest;
import edu.ptit.taskmanagement.project.api.dto.ProjectResponse;
import edu.ptit.taskmanagement.project.application.service.ProjectService;
import edu.ptit.taskmanagement.task.api.dto.CreateTaskRequest;
import edu.ptit.taskmanagement.task.api.dto.TaskResponse;
import edu.ptit.taskmanagement.task.application.service.TaskService;
import edu.ptit.taskmanagement.task.domain.enums.TaskPriority;
import edu.ptit.taskmanagement.user.domain.entity.User;
import edu.ptit.taskmanagement.user.infrastructure.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest
@Transactional
class AttachmentServiceIntegrationTests {
    @Autowired
    private AttachmentService attachmentService;

    @Autowired
    private TaskService taskService;

    @Autowired
    private ProjectService projectService;

    @Autowired
    private ProjectMemberRepository projectMemberRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private ObjectStorage objectStorage;

    @Test
    void editorCanUploadListDownloadAndDeleteAttachment() throws Exception {
        User owner = createUser("attachment-owner@example.com");
        User editor = createUser("attachment-editor@example.com");
        ProjectResponse project = createProject(owner);
        addMember(project.id(), owner.getId(), editor, ProjectRole.EDITOR);
        TaskResponse task = createTask(project.id(), owner.getId());
        MockMultipartFile file = pdf("brief.pdf", "project brief");

        AttachmentResponse uploaded = attachmentService.upload(task.id(), editor.getId(), file);
        when(objectStorage.load(anyString())).thenReturn(new StoredObject(file.getBytes()));
        AttachmentDownload download = attachmentService.download(uploaded.id(), owner.getId());

        assertThat(attachmentService.findAll(task.id(), owner.getId())).containsExactly(uploaded);
        assertThat(download.filename()).isEqualTo("brief.pdf");
        assertThat(download.content()).isEqualTo(file.getBytes());

        attachmentService.delete(uploaded.id(), editor.getId());
        assertThat(attachmentService.findAll(task.id(), owner.getId())).isEmpty();
        verify(objectStorage).delete(anyString());
    }

    @Test
    void viewerCannotUploadAndUnsupportedFilesAreRejectedBeforeStorage() {
        User owner = createUser("attachment-rule-owner@example.com");
        User viewer = createUser("attachment-rule-viewer@example.com");
        ProjectResponse project = createProject(owner);
        addMember(project.id(), owner.getId(), viewer, ProjectRole.VIEWER);
        TaskResponse task = createTask(project.id(), owner.getId());

        assertThatThrownBy(() -> attachmentService.upload(task.id(), viewer.getId(), pdf("read.pdf", "x")))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> attachmentService.upload(
                task.id(), owner.getId(),
                new MockMultipartFile("file", "script.exe", "application/octet-stream", new byte[]{1})
        )).isInstanceOf(UnprocessableEntityException.class)
                .hasMessageContaining("Only JPG, PNG, PDF and DOCX");
    }

    @Test
    void sixthAttachmentIsRejectedAndDeletingTaskRemovesStoredObjects() {
        User owner = createUser("attachment-limit-owner@example.com");
        ProjectResponse project = createProject(owner);
        TaskResponse task = createTask(project.id(), owner.getId());
        for (int index = 1; index <= 5; index++) {
            attachmentService.upload(task.id(), owner.getId(), pdf("file-%d.pdf".formatted(index), "x"));
        }

        assertThatThrownBy(() -> attachmentService.upload(task.id(), owner.getId(), pdf("six.pdf", "x")))
                .isInstanceOf(UnprocessableEntityException.class)
                .hasMessageContaining("at most 5");

        taskService.delete(task.id(), owner.getId());
        verify(objectStorage, org.mockito.Mockito.times(5)).delete(anyString());
    }

    private MockMultipartFile pdf(String filename, String content) {
        return new MockMultipartFile(
                "file", filename, "application/pdf", content.getBytes(StandardCharsets.UTF_8)
        );
    }

    private ProjectResponse createProject(User owner) {
        return projectService.create(owner.getId(), new CreateProjectRequest("Attachment project", null));
    }

    private TaskResponse createTask(Long projectId, Long userId) {
        return taskService.create(
                projectId, userId,
                new CreateTaskRequest("Attachment task", null, TaskPriority.MEDIUM)
        );
    }

    private void addMember(Long projectId, Long ownerId, User user, ProjectRole role) {
        ProjectMember owner = projectMemberRepository.findByProjectIdAndUserId(projectId, ownerId).orElseThrow();
        projectMemberRepository.save(new ProjectMember(owner.getProject(), user, role));
    }

    private User createUser(String email) {
        return userRepository.save(new User(email, passwordEncoder.encode("password123")));
    }
}
