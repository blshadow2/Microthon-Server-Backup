package com.microthon.global.security;

import com.microthon.global.config.GlobalProperties;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/**
 * 로그인 세션 쿠키. auth가 로그인·가입·로그아웃 응답의 {@code Set-Cookie} 헤더에 넣습니다.
 *
 * <p>쿠키에는 추측할 수 없는 무작위 토큰만 담고, DB에는 그 해시만 저장합니다.
 */
@Component
@RequiredArgsConstructor
public class LoginCookie {

  public static final String NAME = "MICROTHON_SESSION";

  /**
   * 로그인 유지 쿠키의 수명. 30일 만료는 서버가 LoginSession.expiresAt으로 판정하므로, 접속할 때마다 쿠키를 다시 보내지 않아도 되도록 브라우저가
   * 허용하는 최대로 둡니다.
   */
  private static final Duration KEEP_MAX_AGE = Duration.ofDays(400);

  private final GlobalProperties properties;

  /**
   * @param keepLoggedIn false면 브라우저를 닫을 때 지워지는 쿠키를 만듭니다
   */
  public ResponseCookie create(String token, boolean keepLoggedIn) {
    ResponseCookie.ResponseCookieBuilder cookie = base(token);
    return keepLoggedIn ? cookie.maxAge(KEEP_MAX_AGE).build() : cookie.build();
  }

  /** 로그아웃과 탈퇴 때 브라우저의 쿠키를 지웁니다. */
  public ResponseCookie expire() {
    return base("").maxAge(Duration.ZERO).build();
  }

  private ResponseCookie.ResponseCookieBuilder base(String value) {
    return ResponseCookie.from(NAME, value)
        .httpOnly(true)
        .secure(properties.cookieSecure())
        .sameSite("Lax")
        .path("/");
  }
}
