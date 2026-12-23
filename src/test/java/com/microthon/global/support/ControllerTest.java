package com.microthon.global.support;

import com.microthon.global.config.TimeConfig;
import com.microthon.global.security.LocalLoginUserResolver;
import com.microthon.global.security.LoginCookie;
import com.microthon.global.security.SecurityConfig;
import com.microthon.global.web.RequestTime;
import com.microthon.global.web.WebConfig;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.annotation.AliasFor;

/**
 * DB 없이 컨트롤러만 띄우는 테스트. {@code @ControllerTest(ContestController.class)}처럼 쓰고, 서비스는
 * {@code @MockitoBean}으로 넣습니다.
 *
 * <p>{@code @WebMvcTest}는 global의 설정 클래스를 읽지 않으므로 여기서 함께 불러옵니다. 로그인한 요청은 {@code .cookie(new
 * Cookie(LoginCookie.NAME, "local-user-1"))}로 보냅니다.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@WebMvcTest(
    properties = {
      "microthon.global.local-login-enabled=true",
      // 테스트 여러 개가 같은 사용자로 요청하므로 요청 제한에 걸리지 않게 함
      "microthon.global.request-limit-per-minute=100000"
    })
@Import({
  TimeConfig.class,
  WebConfig.class,
  RequestTime.class,
  SecurityConfig.class,
  LoginCookie.class,
  LocalLoginUserResolver.class
})
public @interface ControllerTest {

  @AliasFor(annotation = WebMvcTest.class, attribute = "controllers")
  Class<?>[] value() default {};
}
