package edu.ptit.taskmanagement.comment.application.service;

import edu.ptit.taskmanagement.comment.api.dto.CommentResponse;
import edu.ptit.taskmanagement.comment.api.dto.CreateCommentRequest;
import edu.ptit.taskmanagement.comment.api.dto.UpdateCommentRequest;
import edu.ptit.taskmanagement.comment.application.event.TaskCommentedEvent;
import edu.ptit.taskmanagement.comment.application.mapper.CommentResponseMapper;
import edu.ptit.taskmanagement.comment.domain.entity.Comment;
import edu.ptit.taskmanagement.comment.infrastructure.repository.CommentRepository;
import edu.ptit.taskmanagement.common.exception.ConflictException;
import edu.ptit.taskmanagement.common.exception.ForbiddenException;
import edu.ptit.taskmanagement.common.exception.NotFoundException;
import edu.ptit.taskmanagement.common.exception.UnprocessableEntityException;
import edu.ptit.taskmanagement.member.application.service.ProjectPermissionService;
import edu.ptit.taskmanagement.member.domain.entity.ProjectMember;
import edu.ptit.taskmanagement.member.domain.enums.ProjectRole;
import edu.ptit.taskmanagement.task.domain.entity.Task;
import edu.ptit.taskmanagement.task.infrastructure.repository.TaskRepository;
import edu.ptit.taskmanagement.user.domain.entity.User;
import edu.ptit.taskmanagement.user.infrastructure.repository.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class CommentService {
    private static final Set<ProjectRole> WRITE_ROLES = Set.of(ProjectRole.OWNER, ProjectRole.EDITOR);

    private final CommentRepository commentRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final ProjectPermissionService projectPermissionService;
    private final CommentResponseMapper commentResponseMapper;
    private final ApplicationEventPublisher eventPublisher;

    public CommentService(
            CommentRepository commentRepository,
            TaskRepository taskRepository,
            UserRepository userRepository,
            ProjectPermissionService projectPermissionService,
            CommentResponseMapper commentResponseMapper,
            ApplicationEventPublisher eventPublisher
    ) {
        this.commentRepository = commentRepository;
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.projectPermissionService = projectPermissionService;
        this.commentResponseMapper = commentResponseMapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> findAll(Long taskId, Long userId) {
        Task task = requireTask(taskId);
        ProjectMember member = projectPermissionService.requireMember(task.getProject().getId(), userId);
        List<Comment> comments = commentRepository.findThreadByTaskId(taskId);
        return buildThread(comments, member, userId);
    }

    @Transactional
    public CommentResponse create(Long taskId, Long userId, CreateCommentRequest request) {
        Task task = requireTask(taskId);
        ProjectMember member = projectPermissionService.requireRole(task.getProject().getId(), userId, WRITE_ROLES);
        User author = requireUser(userId);
        Comment comment = commentRepository.save(new Comment(task, author, null, request.content().trim()));
        eventPublisher.publishEvent(new TaskCommentedEvent(taskId, userId, comment.getId()));
        return toResponse(comment, List.of(), member, userId);
    }

    @Transactional
    public CommentResponse reply(Long parentId, Long userId, CreateCommentRequest request) {
        Comment parent = requireComment(parentId);
        ProjectMember member = projectPermissionService.requireRole(
                parent.getTask().getProject().getId(),
                userId,
                WRITE_ROLES
        );
        if (parent.isReply()) {
            throw new UnprocessableEntityException(
                    "COMMENT_MAX_DEPTH_EXCEEDED",
                    "A reply cannot have another reply",
                    Map.of("maxDepth", 2)
            );
        }
        if (parent.isDeleted()) {
            throw new ConflictException("COMMENT_DELETED", "Cannot reply to a deleted comment");
        }
        Comment reply = commentRepository.save(
                new Comment(parent.getTask(), requireUser(userId), parent, request.content().trim())
        );
        eventPublisher.publishEvent(new TaskCommentedEvent(
                parent.getTask().getId(), userId, reply.getId()
        ));
        return toResponse(reply, List.of(), member, userId);
    }

    @Transactional
    public CommentResponse update(Long commentId, Long userId, UpdateCommentRequest request) {
        Comment comment = requireComment(commentId);
        ProjectMember member = projectPermissionService.requireRole(
                comment.getTask().getProject().getId(),
                userId,
                WRITE_ROLES
        );
        requireActive(comment);
        if (!comment.getAuthor().getId().equals(userId)) {
            throw new ForbiddenException("COMMENT_EDIT_FORBIDDEN", "Only the author can edit this comment");
        }
        comment.update(request.content().trim());
        return toResponse(commentRepository.saveAndFlush(comment), List.of(), member, userId);
    }

    @Transactional
    public void delete(Long commentId, Long userId) {
        Comment comment = requireComment(commentId);
        ProjectMember member = projectPermissionService.requireRole(
                comment.getTask().getProject().getId(),
                userId,
                WRITE_ROLES
        );
        requireActive(comment);
        boolean author = comment.getAuthor().getId().equals(userId);
        if (!author && member.getRole() != ProjectRole.OWNER) {
            throw new ForbiddenException(
                    "COMMENT_DELETE_FORBIDDEN",
                    "Only the author or project owner can delete this comment"
            );
        }
        comment.softDelete();
    }

    private List<CommentResponse> buildThread(List<Comment> comments, ProjectMember member, Long userId) {
        Map<Long, List<Comment>> repliesByParent = new LinkedHashMap<>();
        List<Comment> roots = new ArrayList<>();
        for (Comment comment : comments) {
            if (comment.isReply()) {
                repliesByParent.computeIfAbsent(comment.getParentComment().getId(), ignored -> new ArrayList<>())
                        .add(comment);
            } else {
                roots.add(comment);
            }
        }
        return roots.stream()
                .map(root -> {
                    List<CommentResponse> replies = repliesByParent.getOrDefault(root.getId(), List.of()).stream()
                            .map(reply -> toResponse(reply, List.of(), member, userId))
                            .toList();
                    return toResponse(root, replies, member, userId);
                })
                .toList();
    }

    private CommentResponse toResponse(
            Comment comment,
            List<CommentResponse> replies,
            ProjectMember member,
            Long userId
    ) {
        boolean activeAuthor = !comment.isDeleted()
                && comment.getAuthor().getId().equals(userId)
                && WRITE_ROLES.contains(member.getRole());
        boolean canDelete = !comment.isDeleted()
                && (activeAuthor || member.getRole() == ProjectRole.OWNER);
        return commentResponseMapper.toResponse(comment, replies, activeAuthor, canDelete);
    }

    private Task requireTask(Long taskId) {
        return taskRepository.findById(taskId)
                .orElseThrow(() -> new NotFoundException("TASK_NOT_FOUND", "Task not found"));
    }

    private Comment requireComment(Long commentId) {
        return commentRepository.findById(commentId)
                .orElseThrow(() -> new NotFoundException("COMMENT_NOT_FOUND", "Comment not found"));
    }

    private User requireUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("USER_NOT_FOUND", "User not found"));
    }

    private void requireActive(Comment comment) {
        if (comment.isDeleted()) {
            throw new ConflictException("COMMENT_DELETED", "Comment has already been deleted");
        }
    }
}
