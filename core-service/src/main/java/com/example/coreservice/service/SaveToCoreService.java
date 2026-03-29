package com.example.coreservice.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.concurrent.ThreadLocalRandom;

@Service
public class SaveToCoreService {

    private static final Logger log = LoggerFactory.getLogger(SaveToCoreService.class);

    private final JmsTemplate jmsTemplate;

    public SaveToCoreService(JmsTemplate jmsTemplate) {
        this.jmsTemplate = jmsTemplate;
    }

    @Async
    public void processAsync(String correlationId, Object data) {
        int delaySeconds = ThreadLocalRandom.current().nextInt(5, 31);
        log.info("Processing save-to-core for correlationId={}, will take {}s", correlationId, delaySeconds);

        try {
            Thread.sleep(delaySeconds * 1000L);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Processing interrupted for correlationId={}", correlationId);
            return;
        }

        log.info("Processing complete for correlationId={}, sending message to ActiveMQ", correlationId);
        jmsTemplate.convertAndSend("save-to-core-completed", correlationId);
    }
}
