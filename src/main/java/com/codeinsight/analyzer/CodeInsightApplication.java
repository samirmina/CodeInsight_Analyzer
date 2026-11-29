package com.codeinsight.analyzer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class CodeInsightApplication {

    public static void main(String[] args) {
        SpringApplication.run(CodeInsightApplication.class, args);
    }
}
