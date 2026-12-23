package com.microthon.global.page;

import com.microthon.global.error.BusinessException;
import com.microthon.global.error.CommonErrorCode;
import java.util.Base64;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * 커서에 담을 값(마지막 ID, 정렬 값, 첫 조회 시각 등을 가진 record)을 문자열로 바꾸고 되돌립니다.
 *
 * <p>암호화하지 않으므로 사용자가 고칠 수 있습니다. 권한 판정에 쓰는 값은 담지 않습니다.
 *
 * <p>ID처럼 비면 안 되는 값은 {@code Long} 대신 {@code long}으로 선언합니다. 그러면 값을 지운 커서도 COMMON-400이 됩니다. 다른 타입은
 * 생성자에서 {@code Objects.requireNonNull}로 검사합니다.
 */
public final class CursorCodec {

  private static final JsonMapper JSON_MAPPER =
      JsonMapper.builder()
          .enable(DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES)
          .enable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
          .build();

  private CursorCodec() {}

  public static String encode(Object cursor) {
    return Base64.getUrlEncoder()
        .withoutPadding()
        .encodeToString(JSON_MAPPER.writeValueAsBytes(cursor));
  }

  /** 풀 수 없는 커서는 COMMON-400입니다. */
  public static <T> T decode(String cursor, Class<T> type) {
    try {
      T decoded = JSON_MAPPER.readValue(Base64.getUrlDecoder().decode(cursor), type);
      if (decoded != null) {
        return decoded;
      }
    } catch (IllegalArgumentException | JacksonException e) {
      // 아래에서 같은 오류로 응답
    }
    throw new BusinessException(CommonErrorCode.INVALID_INPUT);
  }
}
