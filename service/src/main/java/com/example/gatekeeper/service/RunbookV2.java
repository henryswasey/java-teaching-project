package com.example.gatekeeper.service;

import java.util.List;

// The shape of a version 2 response.
// BREAKING CHANGE from v1: "owner" is renamed to "ownerTeam".
public record RunbookV2(String id, String title, String ownerTeam, List<String> steps) {
}
