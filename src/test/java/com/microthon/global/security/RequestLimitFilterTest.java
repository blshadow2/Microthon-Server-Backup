package com.microthon.global.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import tools.jackson.databind.json.JsonMapper;

class RequestLimitFilterTest {

  private volatile Instant now = Instant.parse("2027-01-05T00:00:00Z");
  private final Clock clock = ((InstantSource) () -> now).withZone(ZoneOffset.UTC);
  private final RequestLimitFilter filter =
      new RequestLimitFilter(60, clock, new SecurityErrorHandler(JsonMapper.shared()));

  @AfterEach
  void tearDown() {
    SecurityContextHolder.clearContext();
  }

  @Test
  @DisplayName("1분에 60번까지 되고, 넘으면 같은 오류 형식으로 429를 보낸다")
  void limitsRequests() throws Exception {
    login(1L);
    assertThat(send(60)).containsOnly(200);

    MockHttpServletResponse response = send("1.1.1.1", "/api/v1/home");
    assertThat(response.getStatus()).isEqualTo(429);
    assertThat(response.getContentAsString()).contains("COMMON-429", "요청이 너무 많아요. 잠시 후 다시 시도해주세요");
  }

  @Test
  @DisplayName("정각이 아니라 최근 1분을 기준으로 세고, 막힌 요청은 세지 않는다")
  void usesRecentMinute() throws Exception {
    login(1L);
    send(30);
    now = now.plusSeconds(50);
    assertThat(send(40)).filteredOn(status -> status == 200).hasSize(30);

    now = now.plusSeconds(10);
    assertThat(send(40)).filteredOn(status -> status == 200).hasSize(30);
  }

  @Test
  @DisplayName("IP가 같아도 로그인한 사용자는 따로 세고, 로그인하지 않으면 IP로 센다")
  void countsByUserOrIp() throws Exception {
    send(60);
    assertThat(send("1.1.1.1", "/api/v1/home").getStatus()).isEqualTo(429);
    assertThat(send("2.2.2.2", "/api/v1/home").getStatus()).isEqualTo(200);
    login(1L);
    assertThat(send(60)).containsOnly(200);
    login(2L);
    assertThat(send(60)).containsOnly(200);
  }

  @Test
  @DisplayName("상태 확인은 세지 않는다")
  void ignoresHealthCheck() throws Exception {
    for (int i = 0; i < 100; i++) {
      assertThat(send("1.1.1.1", "/actuator/health").getStatus()).isEqualTo(200);
    }
  }

  @Test
  @DisplayName("동시에 보내도 60번만 통과한다")
  void countsConcurrentRequests() {
    List<CompletableFuture<Integer>> results =
        IntStream.range(0, 200)
            .mapToObj(i ->
                CompletableFuture.supplyAsync(() -> {
                  try {
                    return send("1.1.1.1", "/api/v1/home").getStatus();
                  } catch (Exception e) {
                    throw new IllegalStateException(e);
                  }
                }))
            .toList();
    assertThat(results.stream().map(CompletableFuture::join).filter(status -> status == 200))
        .hasSize(60);
  }

  @Test
  @DisplayName("1분 동안 요청이 없는 사용자의 기록은 지운다")
  void removesOldKeys() throws Exception {
    for (int i = 0; i < 100; i++) {
      send("10.0.0." + i, "/api/v1/home");
    }
    assertThat(filter.getKeyCount()).isEqualTo(100);
    now = now.plus(Duration.ofMinutes(1));
    send("1.1.1.1", "/api/v1/home");
    assertThat(filter.getKeyCount()).isEqualTo(1);
  }

  private static void login(Long userId) {
    SecurityContextHolder.getContext()
        .setAuthentication(
            UsernamePasswordAuthenticationToken.authenticated(
                new LoginUser(userId), null, List.of()));
  }

  private List<Integer> send(int count) throws Exception {
    Integer[] statuses = new Integer[count];
    for (int i = 0; i < count; i++) {
      statuses[i] = send("1.1.1.1", "/api/v1/home").getStatus();
    }
    return List.of(statuses);
  }

  private MockHttpServletResponse send(String ip, String path) throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest("GET", path);
    request.setRemoteAddr(ip);
    MockHttpServletResponse response = new MockHttpServletResponse();
    filter.doFilter(request, response, new MockFilterChain());
    return response;
  }
}
