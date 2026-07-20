package com.example.camundapoc.controller;

import org.camunda.bpm.engine.RuntimeService;
import org.camunda.bpm.engine.TaskService;
import org.camunda.bpm.engine.task.Task;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/simple")
public class SimpleOnboardingController {

    private final RuntimeService runtimeService;
    private final TaskService taskService;

    public SimpleOnboardingController(RuntimeService runtimeService, TaskService taskService) {
        this.runtimeService = runtimeService;
        this.taskService = taskService;
    }

    @PostMapping("/applications")
    public ResponseEntity<Map<String, Object>> submitApplication(@RequestBody Map<String, Object> application) {
        Map<String, Object> variables = new HashMap<>();
        variables.put("name", application.get("name"));
        variables.put("age", application.get("age"));
        variables.put("country", application.get("country"));

        Object rawFamilyMembers = application.get("familyMembers");
        List<Map<String, Object>> familyMembers = new ArrayList<>();
        if (rawFamilyMembers != null) {
            if (!(rawFamilyMembers instanceof List<?> rawList)) {
                return ResponseEntity.badRequest().body(Map.<String, Object>of(
                        "error", "familyMembers must be an array of objects with a name"
                ));
            }

            for (int i = 0; i < rawList.size(); i++) {
                Object rawMember = rawList.get(i);
                if (!(rawMember instanceof Map<?, ?> memberMap)) {
                    return ResponseEntity.badRequest().body(Map.<String, Object>of(
                            "error", "Each family member must be an object with a name"
                    ));
                }

                Object rawName = memberMap.get("name");
                if (!(rawName instanceof String name) || name.isBlank()) {
                    return ResponseEntity.badRequest().body(Map.<String, Object>of(
                            "error", "Each family member must have a non-empty name"
                    ));
                }

                Map<String, Object> familyMember = new HashMap<>();
                familyMember.put("id", "family-member-" + (i + 1));
                familyMember.put("name", name.trim());
                familyMembers.add(familyMember);
            }
        }
        variables.put("familyMembers", familyMembers);

        var processInstance = runtimeService.startProcessInstanceByKey("simple-onboarding", variables);

        Map<String, Object> response = new HashMap<>();
        response.put("processInstanceId", processInstance.getId());
        response.put("message", "Application submitted");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/tasks")
    public ResponseEntity<List<Map<String, Object>>> getTasks() {
        List<Task> tasks = taskService.createTaskQuery()
                .processDefinitionKey("simple-onboarding")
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
            @RequestBody Map<String, Object> variables) {

        Task task = taskService.createTaskQuery().taskId(taskId).singleResult();
        if (task == null) {
            return ResponseEntity.notFound().build();
        }

        if ("UserTask_ReviewFamilyMember".equals(task.getTaskDefinitionKey())) {
            Object action = variables.get("action");
            if (!"approve".equals(action) && !"reject".equals(action)) {
                return ResponseEntity.badRequest().body(Map.of(
                        "message", "Family member review action must be approve or reject"
                ));
            }
        }

        taskService.complete(taskId, variables);

        Map<String, String> response = new HashMap<>();
        response.put("message", "Task completed");
        return ResponseEntity.ok(response);
    }
}
