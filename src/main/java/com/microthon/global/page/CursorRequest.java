package com.microthon.global.page;

import org.springframework.data.domain.Limit;

/**
 * 무한 스크롤 목록의 요청. 컨트롤러가 파라미터로 받으면 쿼리의 cursor와 size가 채워집니다.
 *
 * @param cursor 이전 응답의 nextCursor. 첫 요청이면 null
 * @param size 한 번에 받을 개수. 없으면 20, 1~100으로 맞춤
 */
public record CursorRequest(String cursor, Integer size) {

  private static final int DEFAULT_SIZE = 20;
  private static final int MAX_SIZE = 100;

  public CursorRequest {
    cursor = cursor == null || cursor.isBlank() ? null : cursor;
    size = size == null ? DEFAULT_SIZE : Math.clamp(size, 1, MAX_SIZE);
  }

  /** 다음 묶음이 있는지 알 수 있도록 하나 더 읽습니다. */
  public Limit limit() {
    return Limit.of(size + 1);
  }
}
