package com.example.releasebrief.controller;

import com.example.releasebrief.model.SummaryTask;
import com.example.releasebrief.service.SummaryTaskService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.sql.SQLException;
import java.util.NoSuchElementException;

@RestController
public class SummaryTaskController {

    private static final Logger log =
            LoggerFactory.getLogger(SummaryTaskController.class);

    private final SummaryTaskService summaryTaskService;

    public SummaryTaskController(SummaryTaskService summaryTaskService) {
        this.summaryTaskService = summaryTaskService;
    }

    @PostMapping("/summary-tasks")
    public ResponseEntity<SummaryTask> submitTask(
            @RequestParam(name = "repository") String repository,
            @RequestParam(name = "externalId") long externalId
    ) {
        try {
            SummaryTask task = summaryTaskService.submitTask(repository, externalId);

            // 202 表示请求已接受；Location 提供后续查询地址。
            return ResponseEntity.accepted()
                    .location(URI.create("/summary-tasks/" + task.id()))
                    .body(task);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e);
        } catch (NoSuchElementException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage(), e);
        } catch (SQLException e) {
            log.error("任务提交时数据库操作失败：repository={}，externalId={}",
                    repository, externalId, e);
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "任务数据库操作失败", e
            );
        } catch (IllegalStateException e) {
            log.warn("任务提交暂时无法完成：repository={}，externalId={}",
                    repository, externalId, e);
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE, "任务提交暂时无法完成，请稍后重试", e
            );
        }
    }

    @GetMapping("/summary-tasks/{id}")
    public SummaryTask findTask(@PathVariable(name = "id") long id) {
        try {
            return summaryTaskService.findTask(id)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "未找到该任务"
                    ));
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e);
        } catch (SQLException | IllegalStateException e) {
            log.error("任务查询失败：id={}", id, e);
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "任务查询失败", e
            );
        }
    }
}
