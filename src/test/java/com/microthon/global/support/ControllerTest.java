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

/** DB 없이 컨트롤러만 띄우는 테스트. 로그인은 쿠키 값 {@code local-user-1} 사용 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@WebMvcTest(
    properties = {
      "microthon.global.local-login-enabled=true",
      // 요청 제한에 걸리지 않게 함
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
