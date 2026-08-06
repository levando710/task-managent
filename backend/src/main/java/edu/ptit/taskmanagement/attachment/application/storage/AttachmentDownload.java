package edu.ptit.taskmanagement.attachment.application.storage;

public record AttachmentDownload(String filename, String contentType, byte[] content) {
}
