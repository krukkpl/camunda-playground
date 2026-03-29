package com.example.camundapoc.controller;

import org.camunda.bpm.engine.HistoryService;
import org.camunda.bpm.engine.RuntimeService;
import org.camunda.bpm.engine.TaskService;
import org.camunda.bpm.engine.history.HistoricProcessInstance;
import org.camunda.bpm.engine.history.HistoricVariableInstance;
import org.camunda.bpm.engine.task.Task;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class OnboardingController {

    private final RuntimeService runtimeService;
    private final TaskService taskService;
    private final HistoryService historyService;

    public OnboardingController(RuntimeService runtimeService, TaskService taskService, HistoryService historyService) {
        this.runtimeService = runtimeService;
        this.taskService = taskService;
        this.historyService = historyService;
    }

    @PostMapping("/sessions")
    public ResponseEntity<Map<String, Object>> startSession(@RequestBody Map<String, String> body) {
        String sessionId = body.get("sessionId");

        var existing = runtimeService.createProcessInstanceQuery()
                .processInstanceBusinessKey(sessionId)
                .singleResult();
        if (existing != null) {
            Map<String, Object> response = new HashMap<>();
            response.put("processInstanceId", existing.getId());
            response.put("message", "Session already exists");
            return ResponseEntity.ok(response);
        }

        var processInstance = runtimeService.startProcessInstanceByKey("customer-onboarding", sessionId);

        Map<String, Object> response = new HashMap<>();
        response.put("processInstanceId", processInstance.getId());
        response.put("message", "Session started");
        return ResponseEntity.ok(response);
    }

    @PostMapping("/applications")
    public ResponseEntity<Map<String, Object>> submitApplication(@RequestBody Map<String, Object> application) {
        String sessionId = (String) application.get("sessionId");

        Task task = taskService.createTaskQuery()
                .processInstanceBusinessKey(sessionId)
                .taskDefinitionKey("FillApplicationTask")
                .singleResult();

        if (task == null) {
            Map<String, Object> response = new HashMap<>();
            response.put("error", "No active application session found");
            return ResponseEntity.badRequest().body(response);
        }

        Map<String, Object> variables = new HashMap<>();
        variables.put("firstName", application.get("firstName"));
        variables.put("lastName", application.get("lastName"));
        variables.put("age", application.get("age"));
        variables.put("email", application.get("email"));
        variables.put("country", application.get("country"));
        taskService.complete(task.getId(), variables);

        Map<String, Object> response = new HashMap<>();
        response.put("processInstanceId", task.getProcessInstanceId());
        response.put("message", "Application submitted successfully");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/tasks")
    public ResponseEntity<List<Map<String, Object>>> getTasks() {
        List<Task> tasks = taskService.createTaskQuery()
                .processDefinitionKey("customer-onboarding")
                .list();

        List<Map<String, Object>> result = tasks.stream().map(task -> {
            Map<String, Object> taskMap = new HashMap<>();
            taskMap.put("id", task.getId());
            taskMap.put("name", task.getName());
            taskMap.put("taskDefinitionKey", task.getTaskDefinitionKey());
            taskMap.put("created", task.getCreateTime());
            taskMap.put("processInstanceId", task.getProcessInstanceId());
            taskMap.put("variables", taskService.getVariables(task.getId()));
            return taskMap;
        }).collect(Collectors.toList());

        return ResponseEntity.ok(result);
    }

    @GetMapping("/tasks/{taskId}")
    public ResponseEntity<Map<String, Object>> getTask(@PathVariable String taskId) {
        Task task = taskService.createTaskQuery().taskId(taskId).singleResult();
        if (task == null) {
            return ResponseEntity.notFound().build();
        }

        Map<String, Object> taskMap = new HashMap<>();
        taskMap.put("id", task.getId());
        taskMap.put("name", task.getName());
        taskMap.put("taskDefinitionKey", task.getTaskDefinitionKey());
        taskMap.put("created", task.getCreateTime());
        taskMap.put("processInstanceId", task.getProcessInstanceId());
        taskMap.put("variables", taskService.getVariables(taskId));
        return ResponseEntity.ok(taskMap);
    }

    @PostMapping("/tasks/{taskId}/complete")
    public ResponseEntity<Map<String, String>> completeTask(
            @PathVariable String taskId,
            @RequestBody Map<String, Object> decision) {

        Task task = taskService.createTaskQuery().taskId(taskId).singleResult();
        if (task == null) {
            return ResponseEntity.notFound().build();
        }

        taskService.complete(taskId, decision);

        Map<String, String> response = new HashMap<>();
        response.put("message", "Task completed");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/history")
    public ResponseEntity<List<Map<String, Object>>> getHistory() {
        List<HistoricProcessInstance> instances = historyService.createHistoricProcessInstanceQuery()
                .processDefinitionKey("customer-onboarding")
                .finished()
                .orderByProcessInstanceEndTime().desc()
                .list();

        List<Map<String, Object>> result = instances.stream().map(instance -> {
            Map<String, Object> entry = new HashMap<>();
            entry.put("processInstanceId", instance.getId());
            entry.put("startTime", instance.getStartTime());
            entry.put("endTime", instance.getEndTime());

            Map<String, Object> variables = new HashMap<>();
            historyService.createHistoricVariableInstanceQuery()
                    .processInstanceId(instance.getId())
                    .list()
                    .forEach(v -> {
                        // Exclude binary variables from the list response
                        if (!"reportPdf".equals(v.getName())) {
                            variables.put(v.getName(), v.getValue());
                        } else {
                            variables.put("hasReport", true);
                        }
                    });
            entry.put("variables", variables);

            return entry;
        }).collect(Collectors.toList());

        return ResponseEntity.ok(result);
    }

    @GetMapping("/history/{processInstanceId}/report")
    public ResponseEntity<byte[]> downloadReport(@PathVariable String processInstanceId) {
        HistoricVariableInstance reportVar = historyService.createHistoricVariableInstanceQuery()
                .processInstanceId(processInstanceId)
                .variableName("reportPdf")
                .singleResult();

        if (reportVar == null || reportVar.getValue() == null) {
            return ResponseEntity.notFound().build();
        }

        byte[] pdfBytes = (byte[]) reportVar.getValue();

        // Get customer name for filename
        String firstName = "";
        String lastName = "";
        HistoricVariableInstance fnVar = historyService.createHistoricVariableInstanceQuery()
                .processInstanceId(processInstanceId).variableName("firstName").singleResult();
        HistoricVariableInstance lnVar = historyService.createHistoricVariableInstanceQuery()
                .processInstanceId(processInstanceId).variableName("lastName").singleResult();
        if (fnVar != null) firstName = (String) fnVar.getValue();
        if (lnVar != null) lastName = (String) lnVar.getValue();

        String filename = "onboarding-report-" + firstName + "-" + lastName + ".pdf";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }
}
