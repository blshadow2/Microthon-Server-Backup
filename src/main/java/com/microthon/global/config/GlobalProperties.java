package com.microthon.global.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * {@code microthon.global} 설정.
 *
 * @param allowedOrigins 브라우저에서 API를 부를 수 있는 프론트엔드 주소. 예: {@code http://localhost:3000}
 * @param cookieSecure 세션 쿠키를 HTTPS에서만 보낼지. 로컬 개발에서만 끕니다
 * @param localLoginEnabled 비밀번호 없는 개발용 로그인을 켤지. local 프로필에서만 동작하며 운영에서는 켜지 않습니다
 * @param requestLimitPerMinute 한 사용자(로그인하지 않았으면 IP)가 1분 동안 보낼 수 있는 요청 수
 */
@ConfigurationProperties("microthon.global")
public record GlobalProperties(
    @DefaultValue List<String> allowedOrigins,
    @DefaultValue("true") boolean cookieSecure,
    @DefaultValue("false") boolean localLoginEnabled,
    @DefaultValue("60") int requestLimitPerMinute) {}
