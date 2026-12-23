package com.microthon.global.page;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

/** 주최자·운영자 표의 응답. page는 0부터 셉니다. */
public record OffsetPage<T>(List<T> items, long totalCount, int page, int size) {

  public static <R, T> OffsetPage<T> of(Page<R> page, Function<R, T> toItem) {
    return new OffsetPage<>(
        page.getContent().stream().map(toItem).toList(),
        page.getTotalElements(),
        page.getNumber(),
        page.getSize());
  }
}
