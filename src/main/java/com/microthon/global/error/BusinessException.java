package com.microthon.global.error;

import java.util.List;
import lombok.Getter;

/** 업무 규칙을 어겼을 때 던지는 예외. GlobalExceptionHandler가 오류 응답으로 바꿉니다. */
@Getter
public class BusinessException extends RuntimeException {

  private final transient ErrorCode errorCode;
  private final transient List<FieldMessage> fieldErrors;

  public BusinessException(ErrorCode errorCode) {
    this(errorCode, errorCode.getMessage(), List.of());
  }

  /** 문구에 날짜나 이름이 들어갈 때 씁니다. message는 화면에 그대로 보입니다. */
  public BusinessException(ErrorCode errorCode, String message) {
    this(errorCode, message, List.of());
  }

  /** 서비스에서 항목별로 검증할 때 씁니다. */
  public BusinessException(ErrorCode errorCode, List<FieldMessage> fieldErrors) {
    this(errorCode, errorCode.getMessage(), fieldErrors);
  }

  private BusinessException(ErrorCode errorCode, String message, List<FieldMessage> fieldErrors) {
    super(message);
    this.errorCode = errorCode;
    this.fieldErrors = List.copyOf(fieldErrors);
  }
}
