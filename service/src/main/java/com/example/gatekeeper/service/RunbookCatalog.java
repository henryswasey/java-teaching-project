package com.example.gatekeeper.service;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

// One source of data, shared by every API version.
@Component
public class RunbookCatalog {

    // Sample data held in memory. A real service would use a database.
    private static final Map<String, Runbook> RUNBOOKS = Map.of(
            "restart-service", new Runbook(
                    "restart-service",
                    "Restart a stuck service",
                    "platform-team",
                    List.of("Check the health endpoint", "Restart the service", "Check health again")));

    Runbook find(String id) {
        Runbook runbook = RUNBOOKS.get(id);
        if (runbook == null) {
            // 404 Not Found: the endpoint exists, but this runbook does not.
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No runbook with id " + id);
        }
        return runbook;
    }
}
