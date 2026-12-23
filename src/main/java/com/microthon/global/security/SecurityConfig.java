package com.microthon.global.security;

import com.microthon.global.config.GlobalProperties;
import jakarta.servlet.DispatcherType;
import java.time.Clock;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import tools.jackson.databind.json.JsonMapper;

/**
 * 로그인이 필요한 경로를 정합니다. 여기에 없는 경로는 모두 로그인이 필요합니다.
 *
 * <p>팀장, 주최자 같은 권한은 각 패키지의 서비스가 확인합니다.
 */
@Configuration
public class SecurityConfig {

  private static final String API = "/api/v1";

  @Bean
  public SecurityFilterChain securityFilterChain(
      HttpSecurity http,
      ObjectProvider<LoginUserResolver> loginUserResolvers,
      JsonMapper jsonMapper,
      GlobalProperties properties,
      Clock clock,
      Environment environment)
      throws Exception {
    SecurityErrorHandler errorHandler = new SecurityErrorHandler(jsonMapper);
    boolean local = environment.acceptsProfiles(Profiles.of("local"));

    return http.cors(Customizer.withDefaults())
        // CSRF 토큰 대신 두 가지로 막음. 하나라도 풀면 CSRF 토큰을 켜야 함
        // 1. 세션 쿠키가 SameSite=Lax라 다른 사이트가 보낸 POST에는 쿠키가 붙지 않음
        // 2. 허용하지 않은 Origin의 요청은 CORS 필터가 본 처리 전에 403으로 거절함
        .csrf(AbstractHttpConfigurer::disable)
        .formLogin(AbstractHttpConfigurer::disable)
        .httpBasic(AbstractHttpConfigurer::disable)
        .logout(AbstractHttpConfigurer::disable)
        .requestCache(AbstractHttpConfigurer::disable)
        .sessionManagement(
            session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .exceptionHandling(exceptions ->
            exceptions.authenticationEntryPoint(errorHandler).accessDeniedHandler(errorHandler))
        .addFilterBefore(
            new LoginTokenFilter(loginUserResolvers), UsernamePasswordAuthenticationFilter.class)
        // 사용자별로 세야 하므로 로그인을 확인한 뒤에 둠
        .addFilterAfter(
            new RequestLimitFilter(properties.requestLimitPerMinute(), clock, errorHandler),
            LoginTokenFilter.class)
        .authorizeHttpRequests(requests -> {
          requests.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll();
          requests
              .requestMatchers(
                  HttpMethod.POST,
                  API + "/auth/login",
                  API + "/auth/signup",
                  API + "/auth/email-verifications",
                  API + "/auth/email-verifications/confirm",
                  API + "/auth/password-reset",
                  API + "/auth/password-reset/{token}")
              .permitAll();
          // /contests/** 로 열면 신청자 표와 심사 화면까지 공개되므로 한 단계만 엶
          requests
              .requestMatchers(
                  HttpMethod.GET,
                  API + "/auth/password-reset/{token}",
                  API + "/home",
                  API + "/contests",
                  API + "/contests/{contestId}",
                  API + "/meta/options",
                  "/actuator/health")
              .permitAll();
          if (local) {
            requests
                .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**")
                .permitAll();
          }
          // 운영자를 확인할 방법이 정해질 때까지 모두 거부
          requests.requestMatchers(API + "/admin/**").denyAll();
          requests.anyRequest().authenticated();
        })
        .build();
  }

  /** 비밀번호 해시. 결과 앞에 방식 이름이 붙어({@code {bcrypt}...}) 나중에 방식을 바꿀 수 있습니다. */
  @Bean
  public PasswordEncoder passwordEncoder() {
    return PasswordEncoderFactories.createDelegatingPasswordEncoder();
  }
}
