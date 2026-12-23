package com.microthon.global.web;

import com.microthon.global.config.GlobalProperties;
import com.microthon.global.type.Round;
import java.util.List;
import java.util.Locale;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.format.FormatterRegistry;
import org.springframework.http.HttpHeaders;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@EnableConfigurationProperties(GlobalProperties.class)
public class WebConfig implements WebMvcConfigurer {

  /** 경로의 소문자 회차({@code mid1})를 {@link Round}로 바꿉니다. */
  @Override
  public void addFormatters(FormatterRegistry registry) {
    registry.addConverter(
        String.class, Round.class, source -> Round.valueOf(source.toUpperCase(Locale.ROOT)));
  }

  /** 설정에 적은 프론트엔드 주소만 허용합니다. 세션 쿠키를 받으므로 CSRF 방어도 겸합니다. SecurityConfig가 이 빈을 씁니다. */
  @Bean
  public CorsConfigurationSource corsConfigurationSource(GlobalProperties properties) {
    CorsConfiguration configuration = new CorsConfiguration();
    configuration.setAllowedOrigins(properties.allowedOrigins());
    configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE"));
    configuration.setAllowedHeaders(List.of(HttpHeaders.CONTENT_TYPE));
    configuration.setAllowCredentials(true);
    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/api/**", configuration);
    return source;
  }
}
