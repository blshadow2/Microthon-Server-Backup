package com.microthon.global.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/** {@code @Async}와 {@code @Scheduled}를 켭니다. 스레드 수는 application.yml의 spring.task에서 정합니다. */
@Configuration
@EnableAsync
@EnableScheduling
public class AsyncConfig {}
