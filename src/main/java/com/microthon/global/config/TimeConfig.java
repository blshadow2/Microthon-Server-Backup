package com.microthon.global.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 지금 시각은 {@code LocalDateTime.now()} 대신 이 Clock으로 구합니다. 테스트에서 시각을 고정할 수 있습니다. */
@Configuration
public class TimeConfig {

  /** 한국 시간. MySQL DATETIME이 초 아래를 반올림해 응답과 DB의 시각이 달라지지 않도록 초 단위로 끊습니다. */
  @Bean
  public Clock clock() {
    return Clock.tickSeconds(ZoneId.of("Asia/Seoul"));
  }
}
