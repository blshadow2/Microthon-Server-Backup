package com.microthon.global.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.microthon.global.config.TimeConfig;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

class RequestTimeTest {

  private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
  // 한국 시간 2027-01-05 08:59:59
  private static final Clock BEFORE_DEADLINE =
      Clock.fixed(Instant.parse("2027-01-04T23:59:59Z"), SEOUL);
  private static final Clock AFTER_DEADLINE =
      Clock.fixed(Instant.parse("2027-01-05T00:00:03Z"), SEOUL);

  @AfterEach
  void tearDown() {
    RequestContextHolder.resetRequestAttributes();
  }

  @Test
  @DisplayName("처리가 늦어져도 요청을 받은 시각을 돌려준다")
  void returnsReceivedTime() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest();
    new RequestTimeFilter(BEFORE_DEADLINE)
        .doFilter(request, new MockHttpServletResponse(), (req, res) -> {});
    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

    assertThat(new RequestTime(AFTER_DEADLINE).receivedAt())
        .isEqualTo(LocalDateTime.of(2027, 1, 5, 8, 59, 59));
  }

  @Test
  @DisplayName("요청 밖에서는 지금 시각을 돌려준다")
  void returnsNowOutsideRequest() {
    assertThat(new RequestTime(AFTER_DEADLINE).receivedAt())
        .isEqualTo(LocalDateTime.of(2027, 1, 5, 9, 0, 3));
  }

  @Test
  @DisplayName("서버 시각은 한국 시간이고 초 단위이다")
  void clockTicksSecondsInSeoul() {
    Clock clock = new TimeConfig().clock();

    assertThat(clock.getZone()).isEqualTo(SEOUL);
    assertThat(clock.instant().getNano()).isZero();
  }
}
