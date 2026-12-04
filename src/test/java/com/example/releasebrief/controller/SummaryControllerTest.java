package com.example.releasebrief.controller;

import com.example.releasebrief.model.ReleaseSummary;
import com.example.releasebrief.service.SummaryService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.io.IOException;
import java.sql.SQLException;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SummaryControllerTest {

    private SummaryService summaryService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        summaryService = mock(SummaryService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(
                new SummaryController(summaryService)
        ).build();
    }

    @Test
    void shouldReadSavedSummaryWithoutGenerating() throws Exception {
        when(summaryService.findSummary("demo/repo", 123L))
                .thenReturn(Optional.of(sampleSummary()));

        mockMvc.perform(get("/summaries")
                        .param("repository", "demo/repo")
                        .param("externalId", "123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.repository").value("demo/repo"))
                .andExpect(jsonPath("$.externalId").value(123))
                .andExpect(jsonPath("$.summary").value("模拟摘要"));

        verify(summaryService).findSummary("demo/repo", 123L);
        verifyNoMoreInteractions(summaryService);
    }

    @Test
    void shouldReturn404WhenSummaryIsMissing() throws Exception {
        when(summaryService.findSummary("demo/repo", 123L))
                .thenReturn(Optional.empty());

        mockMvc.perform(get("/summaries")
                        .param("repository", "demo/repo")
                        .param("externalId", "123"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldRejectMissingOrNonNumericExternalId() throws Exception {
        mockMvc.perform(get("/summaries").param("repository", "demo/repo"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/summaries")
                        .param("repository", "demo/repo")
                        .param("externalId", "abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(summaryService);
    }

    @Test
    void shouldGenerateAndReturnSavedSummary() throws Exception {
        when(summaryService.generateAndSaveSummary("demo/repo", 123L))
                .thenReturn(sampleSummary());

        mockMvc.perform(post("/summaries")
                        .param("repository", "demo/repo")
                        .param("externalId", "123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.model").value("mock"))
                .andExpect(jsonPath("$.summary").value("模拟摘要"));

        verify(summaryService).generateAndSaveSummary("demo/repo", 123L);
        verifyNoMoreInteractions(summaryService);
    }

    @Test
    void shouldReturn404WhenReleaseIsMissing() throws Exception {
        when(summaryService.generateAndSaveSummary("demo/repo", 123L))
                .thenThrow(new NoSuchElementException("未找到 Release"));

        mockMvc.perform(post("/summaries")
                        .param("repository", "demo/repo")
                        .param("externalId", "123"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturn502WhenModelCallFails() throws Exception {
        when(summaryService.generateAndSaveSummary("demo/repo", 123L))
                .thenThrow(new IOException("模拟模型服务失败"));

        mockMvc.perform(post("/summaries")
                        .param("repository", "demo/repo")
                        .param("externalId", "123"))
                .andExpect(status().isBadGateway());
    }

    @Test
    void shouldReturn500WhenDatabaseQueryFails() throws Exception {
        when(summaryService.findSummary("demo/repo", 123L))
                .thenThrow(new SQLException("模拟数据库查询失败"));

        mockMvc.perform(get("/summaries")
                        .param("repository", "demo/repo")
                        .param("externalId", "123"))
                .andExpect(status().isInternalServerError());
    }

    private static ReleaseSummary sampleSummary() {
        return new ReleaseSummary(
                5L, "demo/repo", 123L, "模拟摘要", "mock",
                "2026-12-01T10:00:00Z", "2026-12-01T10:00:00Z"
        );
    }
}
