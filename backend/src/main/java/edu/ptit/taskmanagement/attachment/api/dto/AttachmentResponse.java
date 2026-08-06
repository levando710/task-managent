package edu.ptit.taskmanagement.attachment.api.dto;

import java.time.Instant;

public record AttachmentResponse(
        Long id,
        Long taskId,
        Long uploadedBy,
        String uploaderEmail,
        String originalFilename,
        String contentType,
        long sizeBytes,
        Instant createdAt
) {
}
