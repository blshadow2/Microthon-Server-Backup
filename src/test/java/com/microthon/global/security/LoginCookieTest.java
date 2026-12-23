package com.microthon.global.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.microthon.global.config.GlobalProperties;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LoginCookieTest {

  private final LoginCookie loginCookie =
      new LoginCookie(new GlobalProperties(List.of(), true, false, 60));

  @Test
  @DisplayName("스크립트가 읽을 수 없고 HTTPS와 같은 사이트에서만 보내는 쿠키를 만든다")
  void createsProtectedCookie() {
    assertThat(loginCookie.create("abc", true).toString())
        .startsWith("MICROTHON_SESSION=abc;")
        .contains("Path=/", "Max-Age=34560000", "Secure", "HttpOnly", "SameSite=Lax");
  }

  @Test
  @DisplayName("로그인 유지를 고르지 않으면 브라우저를 닫을 때 지워진다")
  void createsBrowserSessionCookie() {
    assertThat(loginCookie.create("abc", false).toString()).doesNotContain("Max-Age", "Expires");
  }

  @Test
  @DisplayName("로그아웃하면 쿠키를 바로 지운다")
  void expiresCookie() {
    assertThat(loginCookie.expire().toString())
        .startsWith("MICROTHON_SESSION=;")
        .contains("Path=/", "Max-Age=0");
  }
}
