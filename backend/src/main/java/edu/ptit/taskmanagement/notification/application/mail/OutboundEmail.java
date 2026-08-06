package edu.ptit.taskmanagement.notification.application.mail;

public record OutboundEmail(String recipient, String subject, String body) {
}
