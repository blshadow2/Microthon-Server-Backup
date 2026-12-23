package com.microthon.global.web;

import java.time.Clock;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

/** 마감 판정에 쓰는 시각. 처리가 늦어져도 서버가 요청을 받은 시각으로 판정합니다. */
@Component
@RequiredArgsConstructor
public class RequestTime {

  private final Clock clock;

  /** 요청을 받은 시각. 예약 작업이나 {@code @Async}처럼 요청 밖에서 부르면 지금 시각입니다. */
  public LocalDateTime receivedAt() {
    RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
    if (attributes != null
        && attributes.getAttribute(RequestTimeFilter.ATTRIBUTE, RequestAttributes.SCOPE_REQUEST)
            instanceof LocalDateTime receivedAt) {
      return receivedAt;
    }
    return LocalDateTime.now(clock);
  }
}
