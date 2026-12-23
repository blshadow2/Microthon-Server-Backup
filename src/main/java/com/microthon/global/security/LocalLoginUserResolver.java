package com.microthon.global.security;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * 개발용 로그인. 세션 쿠키 값이 {@code local-user-1}이면 1번 사용자로 봅니다. auth의 로그인이 완성되면 지웁니다.
 *
 * <p>프로필을 정하지 않고 띄우면 local이 되므로 프로필만으로는 켜지지 않게 했습니다. {@code ./gradlew bootRun}이 설정을 함께 켭니다.
 */
@Component
@Profile("local")
@ConditionalOnProperty("microthon.global.local-login-enabled")
public class LocalLoginUserResolver implements LoginUserResolver {

  private static final Pattern TOKEN = Pattern.compile("local-user-(\\d{1,18})");

  @Override
  public Optional<LoginUser> resolve(String token) {
    Matcher matcher = TOKEN.matcher(token);
    return matcher.matches()
        ? Optional.of(new LoginUser(Long.valueOf(matcher.group(1))))
        : Optional.empty();
  }
}
