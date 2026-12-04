package com.example.releasebrief.model;

public record SummaryTask(
        long id,
        String repository,
        long externalId,
        SummaryTaskStatus status,
        int attemptCount,
        int maxAttempts,
        String nextRunAt,
        String lastError,
        Long summaryId,
        String startedAt,
        String finishedAt,
        String createdAt,
        String updatedAt
) {
}
