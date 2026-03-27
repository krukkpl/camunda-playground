package com.example.camundapoc.delegate;

import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component("emailDelegate")
public class EmailDelegate implements JavaDelegate {

    private static final Logger LOG = LoggerFactory.getLogger(EmailDelegate.class);

    private final JavaMailSender mailSender;

    public EmailDelegate(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Override
    public void execute(DelegateExecution execution) {
        String firstName = (String) execution.getVariable("firstName");
        String lastName = (String) execution.getVariable("lastName");
        String email = (String) execution.getVariable("email");

        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(email);
        message.setSubject("Onboarding Approved - Welcome, " + firstName + "!");
        message.setText("Dear " + firstName + " " + lastName + ",\n\n"
                + "Your onboarding application has been approved.\n\n"
                + "Welcome aboard!\n\n"
                + "Best regards,\nOnboarding Team");

        try {
            mailSender.send(message);
            LOG.info("Approval email sent to {} for {} {}", email, firstName, lastName);
        } catch (Exception e) {
            LOG.error("Failed to send email to {}: {}", email, e.getMessage());
            throw e;
        }
    }
}
