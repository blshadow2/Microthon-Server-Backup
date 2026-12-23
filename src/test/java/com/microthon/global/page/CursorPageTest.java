package com.microthon.global.page;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.microthon.global.error.BusinessException;
import com.microthon.global.error.CommonErrorCode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CursorPageTest {

  record SampleCursor(long id, LocalDateTime firstReadAt, String sortValue) {
    SampleCursor {
      Objects.requireNonNull(firstReadAt);
    }
  }

  @Test
  @DisplayName("하나 더 읽은 결과가 있으면 다음 커서를 만들고, 풀면 마지막 항목을 가리킨다")
  void createsNextCursor() {
    CursorRequest request = new CursorRequest(null, 2);
    LocalDateTime now = LocalDateTime.of(2027, 1, 5, 9, 0);

    CursorPage<String> page =
        CursorPage.of(
            List.of(30L, 20L, 10L),
            request,
            id -> "대회 " + id,
            id -> new SampleCursor(id, now, null));

    assertThat(request.limit().max()).isEqualTo(3);
    assertThat(page.items()).containsExactly("대회 30", "대회 20");
    assertThat(page.hasNext()).isTrue();
    assertThat(CursorCodec.decode(page.nextCursor(), SampleCursor.class))
        .isEqualTo(new SampleCursor(20L, now, null));
  }

  @Test
  @DisplayName("마지막 묶음이면 커서가 없다")
  void hasNoCursorOnLastPage() {
    CursorPage<Long> page =
        CursorPage.of(List.of(1L, 2L), new CursorRequest(null, 2), id -> id, id -> id);

    assertThat(page.hasNext()).isFalse();
    assertThat(page.nextCursor()).isNull();
  }

  @Test
  @DisplayName("크기는 기본 20, 최대 100이고 빈 커서는 첫 요청으로 본다")
  void normalizesRequest() {
    assertThat(new CursorRequest("", null)).isEqualTo(new CursorRequest(null, 20));
    assertThat(new CursorRequest(null, 1000).size()).isEqualTo(100);
    assertThat(new CursorRequest(null, -1).size()).isEqualTo(1);
  }

  @ParameterizedTest
  @DisplayName("망가진 커서는 입력값 오류이다")
  @ValueSource(
      strings = {
        "%%%",
        "null",
        "{}",
        "[1",
        "{\"id\":\"글자\",\"firstReadAt\":\"2027-01-05T09:00:00\",\"sortValue\":null}",
        "{\"id\":null,\"firstReadAt\":\"2027-01-05T09:00:00\",\"sortValue\":null}",
        "{\"id\":1,\"firstReadAt\":null,\"sortValue\":null}"
      })
  void rejectsBrokenCursor(String json) {
    String cursor =
        json.equals("%%%")
            ? json
            : Base64.getUrlEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));

    assertThatThrownBy(() -> CursorCodec.decode(cursor, SampleCursor.class))
        .isInstanceOfSatisfying(
            BusinessException.class,
            e -> assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.INVALID_INPUT));
  }
}
