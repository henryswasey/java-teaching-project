package com.example.gatekeeper.service;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

// @RestController: this class handles web requests, and what its methods return
// is sent back to the caller (as JSON for our record).
@RestController
// Every endpoint in this class starts with this path. "v1" is the API version.
@RequestMapping("/v1/runbooks")
public class RunbookV1Controller {

    // Sample data held in memory. A real service would use a database.
    private static final Map<String, RunbookV1> RUNBOOKS = Map.of(
            "restart-service", new RunbookV1(
                    "restart-service",
                    "Restart a stuck service",
                    "platform-team",
                    List.of("Check the health endpoint", "Restart the service", "Check health again")));

    // Handles GET /v1/runbooks/{id}. @PathVariable copies {id} from the address.
    @GetMapping("/{id}")
    public RunbookV1 read(@PathVariable String id) {
        RunbookV1 runbook = RUNBOOKS.get(id);
        if (runbook == null) {
            // 404 Not Found: the endpoint exists, but this runbook does not.
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No runbook with id " + id);
        }
        return runbook;
    }
}
