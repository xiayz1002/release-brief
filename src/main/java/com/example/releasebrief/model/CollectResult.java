package com.example.releasebrief.model;

public record CollectResult(
        String repository,
        int fetched,
        int inserted,
        int skipped
) {
}
