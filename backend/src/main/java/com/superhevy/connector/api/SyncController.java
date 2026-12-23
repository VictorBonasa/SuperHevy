package com.superhevy.connector.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.superhevy.connector.service.TrainingDataService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/sync")
public class SyncController {
    private final TrainingDataService data;
    public SyncController(TrainingDataService data) { this.data = data; }

    @PutMapping("/snapshot")
    public ResponseEntity<JsonNode> uploadSnapshot(@RequestBody @Valid JsonNode snapshot) {
        return ResponseEntity.ok(data.saveSnapshot(snapshot));
    }

    @GetMapping("/snapshot")
    public JsonNode downloadSnapshot() { return data.readSnapshot(); }
}