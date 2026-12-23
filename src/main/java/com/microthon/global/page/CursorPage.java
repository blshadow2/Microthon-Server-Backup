package com.microthon.global.page;

import java.util.List;
import java.util.function.Function;

/** 무한 스크롤 목록의 응답. 마지막 묶음이면 nextCursor는 null입니다. */
public record CursorPage<T>(List<T> items, boolean hasNext, String nextCursor) {

  /**
   * {@link CursorRequest#limit()}으로 하나 더 읽은 결과를 응답으로 바꿉니다.
   *
   * @param rows 조회 결과 (최대 size + 1개)
   * @param toItem 조회 결과를 응답 항목으로 바꾸는 함수
   * @param toCursor 마지막 항목에서 커서에 담을 값(record)을 꺼내는 함수
   */
  public static <R, T> CursorPage<T> of(
      List<R> rows, CursorRequest request, Function<R, T> toItem, Function<R, Object> toCursor) {
    boolean hasNext = rows.size() > request.size();
    List<R> page = hasNext ? rows.subList(0, request.size()) : rows;
    String nextCursor = hasNext ? CursorCodec.encode(toCursor.apply(page.getLast())) : null;
    return new CursorPage<>(page.stream().map(toItem).toList(), hasNext, nextCursor);
  }
}
