package edu.ptit.taskmanagement.attachment.infrastructure.repository;

import edu.ptit.taskmanagement.attachment.domain.entity.Attachment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AttachmentRepository extends JpaRepository<Attachment, Long> {
    long countByTaskId(Long taskId);

    @EntityGraph(attributePaths = {"uploadedBy"})
    List<Attachment> findAllByTaskIdOrderByCreatedAtAscIdAsc(Long taskId);

    List<Attachment> findAllByTaskProjectId(Long projectId);

}
