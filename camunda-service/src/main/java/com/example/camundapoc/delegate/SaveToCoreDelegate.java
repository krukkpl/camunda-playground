package com.example.camundapoc.delegate;

import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Component("saveToCoreDelegate")
public class SaveToCoreDelegate implements JavaDelegate {

    private static final Logger log = LoggerFactory.getLogger(SaveToCoreDelegate.class);
    private static final String CORE_SERVICE_URL = "http://localhost:6067/api/save-to-core";

    private final RestTemplate restTemplate;

    public SaveToCoreDelegate() {
        this.restTemplate = new RestTemplate();
    }

    @Override
    public void execute(DelegateExecution execution) throws Exception {
        String correlationId = execution.getProcessInstanceId();
        execution.setVariable("correlationId", correlationId);

        Map<String, Object> payload = new HashMap<>();
        payload.put("correlationId", correlationId);
        payload.put("name", execution.getVariable("name"));
        payload.put("age", execution.getVariable("age"));
        payload.put("country", execution.getVariable("country"));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(payload, headers);

        log.info("Calling CoreService save-to-core for processInstanceId={}", correlationId);
        restTemplate.postForEntity(CORE_SERVICE_URL, request, Map.class);
        log.info("CoreService accepted request, process will wait for completion message");
    }
}
