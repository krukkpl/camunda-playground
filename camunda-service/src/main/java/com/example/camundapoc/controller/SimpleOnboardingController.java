package com.example.camundapoc.controller;

import org.camunda.bpm.engine.RuntimeService;
import org.camunda.bpm.engine.TaskService;
import org.camunda.bpm.engine.task.Task;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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

        taskService.complete(taskId, variables);

        Map<String, String> response = new HashMap<>();
        response.put("message", "Task completed");
        return ResponseEntity.ok(response);
    }
}
