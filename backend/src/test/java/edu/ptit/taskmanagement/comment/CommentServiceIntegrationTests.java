package edu.ptit.taskmanagement.comment;

import edu.ptit.taskmanagement.comment.api.dto.CommentResponse;
import edu.ptit.taskmanagement.comment.api.dto.CreateCommentRequest;
import edu.ptit.taskmanagement.comment.api.dto.UpdateCommentRequest;
import edu.ptit.taskmanagement.comment.application.service.CommentService;
import edu.ptit.taskmanagement.comment.infrastructure.repository.CommentRepository;
import edu.ptit.taskmanagement.common.exception.ForbiddenException;
import edu.ptit.taskmanagement.common.exception.NotFoundException;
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
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class CommentServiceIntegrationTests {
    @Autowired
    private CommentService commentService;

    @Autowired
    private CommentRepository commentRepository;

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

    @Autowired
    private EntityManager entityManager;

    @Test
    void commentsAreReturnedAsTwoLevelThread() {
        User owner = createUser("comment-owner@example.com");
        User editor = createUser("comment-editor@example.com");
        ProjectResponse project = createProject(owner);
        addMember(project.id(), owner.getId(), editor, ProjectRole.EDITOR);
        TaskResponse task = createTask(project.id(), owner.getId());

        CommentResponse root = commentService.create(
                task.id(),
                owner.getId(),
                new CreateCommentRequest("  Review the acceptance criteria  ")
        );
        commentService.reply(root.id(), editor.getId(), new CreateCommentRequest("Criteria look complete"));

        List<CommentResponse> thread = commentService.findAll(task.id(), editor.getId());

        assertThat(thread).hasSize(1);
        assertThat(thread.get(0).content()).isEqualTo("Review the acceptance criteria");
        assertThat(thread.get(0).replies()).singleElement()
                .satisfies(reply -> {
                    assertThat(reply.content()).isEqualTo("Criteria look complete");
                    assertThat(reply.authorEmail()).isEqualTo(editor.getEmail());
                });
    }

    @Test
    void replyCannotHaveAnotherReply() {
        User owner = createUser("comment-depth@example.com");
        ProjectResponse project = createProject(owner);
        TaskResponse task = createTask(project.id(), owner.getId());
        CommentResponse root = commentService.create(task.id(), owner.getId(), new CreateCommentRequest("Root"));
        CommentResponse reply = commentService.reply(root.id(), owner.getId(), new CreateCommentRequest("Reply"));

        assertThatThrownBy(() -> commentService.reply(
                reply.id(),
                owner.getId(),
                new CreateCommentRequest("Third level")
        )).isInstanceOf(UnprocessableEntityException.class)
                .hasMessageContaining("cannot have another reply");
    }

    @Test
    void authorCanEditAndOwnerSoftDeletePreservesReplies() {
        User owner = createUser("comment-delete-owner@example.com");
        User editor = createUser("comment-delete-editor@example.com");
        ProjectResponse project = createProject(owner);
        addMember(project.id(), owner.getId(), editor, ProjectRole.EDITOR);
        TaskResponse task = createTask(project.id(), owner.getId());
        CommentResponse root = commentService.create(task.id(), editor.getId(), new CreateCommentRequest("Draft"));
        commentService.reply(root.id(), owner.getId(), new CreateCommentRequest("Keep this reply"));

        CommentResponse updated = commentService.update(
                root.id(),
                editor.getId(),
                new UpdateCommentRequest("Updated comment")
        );
        commentService.delete(root.id(), owner.getId());
        List<CommentResponse> thread = commentService.findAll(task.id(), owner.getId());

        assertThat(updated.content()).isEqualTo("Updated comment");
        assertThat(thread.get(0).deleted()).isTrue();
        assertThat(thread.get(0).content()).isNull();
        assertThat(thread.get(0).replies()).singleElement()
                .satisfies(reply -> assertThat(reply.content()).isEqualTo("Keep this reply"));
    }

    @Test
    void commentPermissionsProtectProjectData() {
        User owner = createUser("comment-permission-owner@example.com");
        User author = createUser("comment-permission-author@example.com");
        User otherEditor = createUser("comment-permission-editor@example.com");
        User viewer = createUser("comment-permission-viewer@example.com");
        User outsider = createUser("comment-permission-outsider@example.com");
        ProjectResponse project = createProject(owner);
        addMember(project.id(), owner.getId(), author, ProjectRole.EDITOR);
        addMember(project.id(), owner.getId(), otherEditor, ProjectRole.EDITOR);
        addMember(project.id(), owner.getId(), viewer, ProjectRole.VIEWER);
        TaskResponse task = createTask(project.id(), owner.getId());
        CommentResponse comment = commentService.create(task.id(), author.getId(), new CreateCommentRequest("Protected"));

        assertThatThrownBy(() -> commentService.delete(comment.id(), otherEditor.getId()))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> commentService.create(task.id(), viewer.getId(), new CreateCommentRequest("No write")))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> commentService.findAll(task.id(), outsider.getId()))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void deletingProjectRemovesTaskComments() {
        User owner = createUser("comment-cascade-owner@example.com");
        ProjectResponse project = createProject(owner);
        TaskResponse task = createTask(project.id(), owner.getId());
        CommentResponse comment = commentService.create(task.id(), owner.getId(), new CreateCommentRequest("Temporary"));

        projectService.delete(project.id(), owner.getId());
        entityManager.flush();
        entityManager.clear();

        assertThat(commentRepository.findById(comment.id())).isEmpty();
    }

    private ProjectResponse createProject(User owner) {
        return projectService.create(owner.getId(), new CreateProjectRequest("Comment project", null));
    }

    private TaskResponse createTask(Long projectId, Long userId) {
        return taskService.create(
                projectId,
                userId,
                new CreateTaskRequest("Commented task", null, TaskPriority.MEDIUM)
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
