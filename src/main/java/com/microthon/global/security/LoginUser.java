package com.microthon.global.security;

/**
 * 로그인한 사용자. 컨트롤러에서 {@code @AuthenticationPrincipal LoginUser loginUser}로 받습니다. 로그인 없이도 되는 API에서는
 * null일 수 있습니다.
 */
public record LoginUser(Long userId) {}
