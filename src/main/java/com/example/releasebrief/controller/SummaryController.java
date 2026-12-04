package com.example.releasebrief.controller;

import com.example.releasebrief.model.ReleaseSummary;
import com.example.releasebrief.service.SummaryService;

import com.google.gson.JsonParseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.sql.SQLException;
import java.util.NoSuchElementException;

@RestController
public class SummaryController {

    private static final Logger log =
            LoggerFactory.getLogger(SummaryController.class);

    private final SummaryService summaryService;

    public SummaryController(SummaryService summaryService) {
        this.summaryService = summaryService;
    }

    @PostMapping("/summaries")
    public ReleaseSummary generateSummary(
            @RequestParam(name = "repository") String repository,
            @RequestParam(name = "externalId") long externalId
    ) {
        try {
            return summaryService.generateAndSaveSummary(repository, externalId);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e);
        } catch (NoSuchElementException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage(), e);
        } catch (IOException | JsonParseException e) {
            log.error("摘要模型调用或响应解析失败：repository={}，externalId={}",
                    repository, externalId, e);
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY, "模型生成摘要失败", e
            );
        } catch (SQLException e) {
            log.error("生成摘要时数据库操作失败：repository={}，externalId={}",
                    repository, externalId, e);
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "摘要数据库操作失败", e
            );
        } catch (IllegalStateException e) {
            log.error("摘要生成配置或状态异常：repository={}，externalId={}",
                    repository, externalId, e);
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "摘要生成条件不满足，请查看服务端日志", e
            );
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("摘要生成被中断：repository={}，externalId={}",
                    repository, externalId, e);
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE, "摘要生成被中断", e
            );
        }
    }

    @GetMapping("/summaries")
    public ReleaseSummary findSummary(
            @RequestParam(name = "repository") String repository,
            @RequestParam(name = "externalId") long externalId
    ) {
        try {
            return summaryService.findSummary(repository, externalId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "该版本尚无已保存摘要"
                    ));
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e);
        } catch (SQLException | IllegalStateException e) {
            log.error("摘要查询失败：repository={}，externalId={}",
                    repository, externalId, e);
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "摘要查询失败", e
            );
        }
    }
}
