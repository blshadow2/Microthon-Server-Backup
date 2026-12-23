package com.microthon.global.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.WebUtils;

/**
 * 세션 쿠키의 토큰으로 로그인한 사용자를 정합니다. 토큰이 없거나 맞지 않으면 비로그인으로 넘기고, 막을지는 SecurityConfig가 정합니다.
 *
 * <p>빈으로 등록하면 서블릿 필터로도 한 번 더 등록되므로 SecurityConfig에서 직접 만듭니다.
 */
@RequiredArgsConstructor
class LoginTokenFilter extends OncePerRequestFilter {

  private final ObjectProvider<LoginUserResolver> resolvers;

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    extractToken(request).flatMap(this::resolve).ifPresent(LoginTokenFilter::login);
    filterChain.doFilter(request, response);
  }

  private static Optional<String> extractToken(HttpServletRequest request) {
    return Optional.ofNullable(WebUtils.getCookie(request, LoginCookie.NAME))
        .map(Cookie::getValue)
        .filter(token -> !token.isBlank());
  }

  private Optional<LoginUser> resolve(String token) {
    return resolvers
        .orderedStream()
        .flatMap(resolver -> resolver.resolve(token).stream())
        .findFirst();
  }

  private static void login(LoginUser loginUser) {
    SecurityContext context = SecurityContextHolder.createEmptyContext();
    context.setAuthentication(
        UsernamePasswordAuthenticationToken.authenticated(loginUser, null, List.of()));
    SecurityContextHolder.setContext(context);
  }
}
