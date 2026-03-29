package com.example.coreservice.controller;

import com.example.coreservice.service.SaveToCoreService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class SaveToCoreController {

    private final SaveToCoreService saveToCoreService;

    public SaveToCoreController(SaveToCoreService saveToCoreService) {
        this.saveToCoreService = saveToCoreService;
    }

    @PostMapping("/save-to-core")
    public ResponseEntity<Map<String, String>> saveToCore(@RequestBody Map<String, Object> data) {
        String correlationId = (String) data.get("correlationId");
        saveToCoreService.processAsync(correlationId, data);
        return ResponseEntity.accepted().body(Map.of(
                "status", "accepted",
                "correlationId", correlationId
        ));
    }
}
