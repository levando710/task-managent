package edu.ptit.taskmanagement.attachment.application.mapper;

import edu.ptit.taskmanagement.attachment.api.dto.AttachmentResponse;
import edu.ptit.taskmanagement.attachment.domain.entity.Attachment;
import org.springframework.stereotype.Component;

@Component
public class AttachmentResponseMapper {
    public AttachmentResponse toResponse(Attachment attachment) {
        return new AttachmentResponse(
                attachment.getId(),
                attachment.getTask().getId(),
                attachment.getUploadedBy().getId(),
                attachment.getUploadedBy().getEmail(),
                attachment.getOriginalFilename(),
                attachment.getContentType(),
                attachment.getSizeBytes(),
                attachment.getCreatedAt()
        );
    }
}
