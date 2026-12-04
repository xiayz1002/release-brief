package com.example.releasebrief.controller;

import com.example.releasebrief.model.CollectResult;
import com.example.releasebrief.service.ReleaseCollectService;

import com.google.gson.JsonParseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.sql.SQLException;

@RestController
public class ReleaseCollectController {

    private static final Logger log =
            LoggerFactory.getLogger(ReleaseCollectController.class);

    private final ReleaseCollectService releaseCollectService;

    public ReleaseCollectController(
            ReleaseCollectService releaseCollectService
    ) {
        this.releaseCollectService = releaseCollectService;
    }

    @PostMapping("/releases/collect")
    public CollectResult collectReleases(
            @RequestParam(name = "repository") String repository
    ) {
        if (!repository.matches("[A-Za-z0-9-]+/[A-Za-z0-9_.-]+")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "仓库格式不正确，请使用 owner/repo"
            );
        }

        try {
            return releaseCollectService.collectReleases(repository);

        } catch (IOException | JsonParseException e) {
            log.error("获取或解析 GitHub Release 失败", e);

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "获取或解析 GitHub 数据失败",
                    e
            );

        } catch (SQLException e) {
            log.error("Release 入库失败", e);

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Release 入库失败",
                    e
            );

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Release 采集被中断", e);

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "采集被中断",
                    e
            );
        }
    }
}