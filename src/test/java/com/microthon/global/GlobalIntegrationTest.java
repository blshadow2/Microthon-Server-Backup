package com.microthon.global;

import static org.assertj.core.api.Assertions.assertThat;

import com.microthon.TestcontainersConfiguration;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.testcontainers.junit.jupiter.Testcontainers;

/** 실제 톰캣과 MySQL로 앱 전체를 띄워 확인합니다. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Testcontainers(disabledWithoutDocker = true)
class GlobalIntegrationTest {

  @LocalServerPort private int port;

  @Test
  @DisplayName("상태 확인과 API 문서는 로그인 없이 열린다")
  void opensHealthAndApiDocs() throws Exception {
    assertThat(get("/actuator/health").statusCode()).isEqualTo(200);
    assertThat(get("/swagger-ui/index.html").statusCode()).isEqualTo(200);
    assertThat(get("/v3/api-docs").body()).contains("마이크로톤 API", "MICROTHON_SESSION");
  }

  @Test
  @DisplayName("로그인이 필요한 경로는 401이고 세션 쿠키를 만들지 않는다")
  void requiresLogin() throws Exception {
    HttpResponse<String> response = get("/api/v1/users/me");

    assertThat(response.statusCode()).isEqualTo(401);
    assertThat(response.body()).contains("COMMON-401");
    assertThat(response.headers().firstValue("Set-Cookie")).isEmpty();
  }

  @Test
  @DisplayName("개발용 로그인은 설정을 켜지 않으면 동작하지 않는다")
  void ignoresLocalLoginByDefault() throws Exception {
    assertThat(get("/api/v1/users/me", "Cookie", "MICROTHON_SESSION=local-user-1").statusCode())
        .isEqualTo(401);
  }

  @Test
  @DisplayName("보안 필터가 거절한 주소도 같은 오류 형식이다")
  void convertsFirewallError() throws Exception {
    HttpResponse<String> response = get("/api/v1//home");

    assertThat(response.statusCode()).isEqualTo(400);
    assertThat(response.body()).contains("COMMON-400").doesNotContain("timestamp");
  }

  private HttpResponse<String> get(String path, String... headers) throws Exception {
    HttpRequest.Builder request =
        HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
    if (headers.length > 0) {
      request.headers(headers);
    }
    try (HttpClient client = HttpClient.newHttpClient()) {
      return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
  }
}
