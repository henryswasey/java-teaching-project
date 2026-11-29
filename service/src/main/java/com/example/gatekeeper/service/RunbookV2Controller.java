package com.example.gatekeeper.service;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Version 2 runs next to version 1, so callers can move when they are ready.
@RestController
@RequestMapping("/v2/runbooks")
public class RunbookV2Controller {

    private final RunbookCatalog catalog;

    RunbookV2Controller(RunbookCatalog catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/{id}")
    public RunbookV2 read(@PathVariable String id) {
        Runbook runbook = catalog.find(id);
        return new RunbookV2(runbook.id(), runbook.title(), runbook.ownerTeam(), runbook.steps());
    }
}
