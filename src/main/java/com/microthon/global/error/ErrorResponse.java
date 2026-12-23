package com.microthon.global.error;

import java.util.List;

/** 모든 오류 응답의 형식. 항목별 이유가 없으면 fieldErrors는 빈 배열입니다. */
public record ErrorResponse(String code, String message, List<FieldMessage> fieldErrors) {

  public static ErrorResponse from(ErrorCode errorCode) {
    return new ErrorResponse(errorCode.getCode(), errorCode.getMessage(), List.of());
  }

  public static ErrorResponse of(ErrorCode errorCode, List<FieldMessage> fieldErrors) {
    return new ErrorResponse(errorCode.getCode(), errorCode.getMessage(), fieldErrors);
  }

  public static ErrorResponse from(BusinessException exception) {
    return new ErrorResponse(
        exception.getErrorCode().getCode(), exception.getMessage(), exception.getFieldErrors());
  }
}
