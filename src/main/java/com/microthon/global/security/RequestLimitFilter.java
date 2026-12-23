package com.microthon.global.security;

import com.microthon.global.error.CommonErrorCode;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicLong;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 최근 1분 동안 보낸 요청이 정한 수를 넘으면 COMMON-429로 막습니다. 막힌 요청은 세지 않습니다.
 *
 * <p>로그인했으면 사용자별로, 아니면 IP별로 셉니다. 횟수는 이 서버의 메모리에만 있으므로 서버를 여러 대로 늘리면 함께 쓰는 저장소로 바꿔야 합니다.
 */
@RequiredArgsConstructor
class RequestLimitFilter extends OncePerRequestFilter {

  private static final long WINDOW_MILLIS = Duration.ofMinutes(1).toMillis();
  private static final String HEALTH_PATH = "/actuator/health";

  private final int limit;
  private final Clock clock;
  private final SecurityErrorHandler errorHandler;

  /** 사용자마다 최근 1분 동안 요청한 시각 */
  private final ConcurrentMap<String, Deque<Long>> requestTimes = new ConcurrentHashMap<>();

  private final AtomicLong nextCleanupAt = new AtomicLong();

  /** 로드밸런서가 자주 부르는 상태 확인은 세지 않습니다. */
  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    return HEALTH_PATH.equals(request.getRequestURI());
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    long now = clock.millis();
    removeOldKeys(now);
    if (tryAcquire(getKey(request), now)) {
      filterChain.doFilter(request, response);
    } else {
      errorHandler.write(response, CommonErrorCode.TOO_MANY_REQUESTS);
    }
  }

  int getKeyCount() {
    return requestTimes.size();
  }

  private boolean tryAcquire(String key, long now) {
    boolean[] acquired = new boolean[1];
    // compute는 같은 키를 한 번에 하나씩 처리하므로 동시에 온 요청도 정확히 셈
    requestTimes.compute(
        key,
        (ignored, previous) -> {
          Deque<Long> times = previous == null ? new ArrayDeque<>() : previous;
          while (!times.isEmpty() && isOld(times.peekFirst(), now)) {
            times.removeFirst();
          }
          if (times.size() < limit) {
            times.addLast(now);
            acquired[0] = true;
          }
          return times;
        });
    return acquired[0];
  }

  /** 다시 오지 않는 사용자의 기록이 쌓이지 않도록 1분에 한 번 지웁니다. */
  private void removeOldKeys(long now) {
    long cleanupAt = nextCleanupAt.get();
    if (now < cleanupAt || !nextCleanupAt.compareAndSet(cleanupAt, now + WINDOW_MILLIS)) {
      return;
    }
    for (String key : requestTimes.keySet()) {
      requestTimes.computeIfPresent(
          key, (ignored, times) -> times.isEmpty() || isOld(times.peekLast(), now) ? null : times);
    }
  }

  private static boolean isOld(long requestedAt, long now) {
    return requestedAt <= now - WINDOW_MILLIS;
  }

  private static String getKey(HttpServletRequest request) {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    return authentication != null && authentication.getPrincipal() instanceof LoginUser loginUser
        ? "user:" + loginUser.userId()
        : "ip:" + request.getRemoteAddr();
  }
}
