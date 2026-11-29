package com.example.gatekeeper.service;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// @RestController: this class handles web requests, and what its methods return
// is sent back to the caller (as JSON for our record).
@RestController
// Every endpoint in this class starts with this path. "v1" is the API version.
@RequestMapping("/v1/runbooks")
public class RunbookV1Controller {

    private final RunbookCatalog catalog;

    RunbookV1Controller(RunbookCatalog catalog) {
        this.catalog = catalog;
    }

    // Handles GET /v1/runbooks/{id}. @PathVariable copies {id} from the address.
    @GetMapping("/{id}")
    public RunbookV1 read(@PathVariable String id) {
        Runbook runbook = catalog.find(id);
        // v1 keeps its original contract: the field is still called "owner".
        return new RunbookV1(runbook.id(), runbook.title(), runbook.ownerTeam(), runbook.steps());
    }
}
