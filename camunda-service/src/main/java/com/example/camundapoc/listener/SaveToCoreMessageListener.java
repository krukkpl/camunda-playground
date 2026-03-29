package com.example.camundapoc.listener;

import org.camunda.bpm.engine.RuntimeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

@Component
public class SaveToCoreMessageListener {

    private static final Logger log = LoggerFactory.getLogger(SaveToCoreMessageListener.class);

    private final RuntimeService runtimeService;

    public SaveToCoreMessageListener(RuntimeService runtimeService) {
        this.runtimeService = runtimeService;
    }

    @JmsListener(destination = "save-to-core-completed")
    public void onSaveToCoreCompleted(String correlationId) {
        log.info("Received save-to-core completion for correlationId={}", correlationId);

        runtimeService.createMessageCorrelation("SaveToCoreCompleted")
                .processInstanceId(correlationId)
                .correlate();

        log.info("Message correlated to process instance {}", correlationId);
    }
}
