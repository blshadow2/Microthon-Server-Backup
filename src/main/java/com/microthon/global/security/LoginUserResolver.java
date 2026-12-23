package com.microthon.global.security;

import java.util.Optional;

/** 로그인 토큰으로 사용자를 찾습니다. auth 패키지가 LoginSession을 보고 구현합니다. */
public interface LoginUserResolver {

  /** 없거나 만료된 토큰이면 빈 값을 돌려줍니다. */
  Optional<LoginUser> resolve(String token);
}
