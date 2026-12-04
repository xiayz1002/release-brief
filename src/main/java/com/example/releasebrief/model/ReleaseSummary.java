package com.example.releasebrief.model;

public record ReleaseSummary(
        long id,
        String repository,
        long externalId,
        String summary,
        String model,
        String createdAt,
        String updatedAt
) {
}
