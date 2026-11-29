package com.example.gatekeeper.service;

import java.util.List;

// The shape of a version 1 response. Each name here becomes a JSON field name,
// so renaming one changes the API contract that callers depend on.
public record RunbookV1(String id, String title, String owner, List<String> steps) {
}
