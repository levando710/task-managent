package edu.ptit.taskmanagement.notification.application.mail;

public interface EmailSender {
    void send(OutboundEmail email);
}
