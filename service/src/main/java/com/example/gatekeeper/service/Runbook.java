package com.example.gatekeeper.service;

import java.util.List;

// The service's own view of a runbook. Each API version maps it to its own shape.
public record Runbook(String id, String title, String ownerTeam, List<String> steps) {
}
