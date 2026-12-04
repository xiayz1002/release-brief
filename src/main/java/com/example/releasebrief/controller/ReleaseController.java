package com.example.releasebrief.controller;

import com.example.releasebrief.model.Release;
import com.example.releasebrief.service.ReleaseService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.sql.SQLException;
import java.util.List;

@RestController
public class ReleaseController {

    private static final Logger log =
            LoggerFactory.getLogger(ReleaseController.class);

    private final ReleaseService releaseService;

    public ReleaseController(ReleaseService releaseService) {
        this.releaseService = releaseService;                    //我需要一个 ReleaseService，请在创建我时提供。
    }

    @GetMapping("/releases")
    public List<Release> findReleases(
            @RequestParam(name = "repository") String repository
    ) {
        if (!repository.matches("[A-Za-z0-9-]+/[A-Za-z0-9_.-]+")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "仓库格式不正确，请使用 owner/repo"
            );
        }

        try {
            return releaseService.findStableReleases(repository);

        } catch (SQLException | IllegalStateException e) {
            log.error("查询 Release 失败", e);

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "查询 Release 失败",
                    e
            );
        }
    }
}