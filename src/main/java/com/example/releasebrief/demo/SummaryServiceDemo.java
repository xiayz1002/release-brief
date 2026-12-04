package com.example.releasebrief.demo;

import com.example.releasebrief.model.ReleaseSummary;
import com.example.releasebrief.ReleaseBriefApplication;
import com.example.releasebrief.service.SummaryService;

import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Optional;

public class SummaryServiceDemo {

    public static void main(String[] args)
            throws SQLException, IOException, InterruptedException {
        if (args.length != 2 && args.length != 3) {
            throw new IllegalArgumentException(
                    "程序参数：仓库名 externalId [generate|query]，默认 generate"
            );
        }

        String repository = args[0];
        long externalId = Long.parseLong(args[1]);
        String action = args.length == 3 ? args[2] : "generate";

        if (!action.equals("generate") && !action.equals("query")) {
            throw new IllegalArgumentException("操作只能是 generate 或 query");
        }

        // 启动 Spring 来装配 Service 和 DataSource，不启动 Web 服务器。
        // 仓库名等业务参数已自行读取，不作为 Spring 配置参数传入。
        try (ConfigurableApplicationContext context =
                     new SpringApplicationBuilder(ReleaseBriefApplication.class)
                             .web(WebApplicationType.NONE)
                             .run()) {

            SummaryService summaryService = context.getBean(SummaryService.class);
            ReleaseSummary result;

            if (action.equals("generate")) {
                result = summaryService.generateAndSaveSummary(
                        repository, externalId
                );
                System.out.println("真实模型摘要已保存，本次写入不会回滚。");
            } else {
                Optional<ReleaseSummary> saved =
                        summaryService.findSummary(repository, externalId);
                if (saved.isEmpty()) {
                    System.out.println("当前版本尚无已保存摘要。");
                    return;
                }
                result = saved.get();
                System.out.println("已读取数据库中的摘要，本次未调用模型。");
            }

            System.out.println("摘要 id：" + result.id());
            System.out.println("仓库：" + result.repository());
            System.out.println("externalId：" + result.externalId());
            System.out.println("模型：" + result.model());
            System.out.println("创建时间：" + result.createdAt());
            System.out.println("更新时间：" + result.updatedAt());
            System.out.println("中文摘要：");
            System.out.println(result.summary());
        }
    }
}
