package com.microthon.global.error;

import org.springframework.http.HttpStatus;

/** 패키지마다 이 인터페이스를 구현한 {@code {패키지}ErrorCode} Enum을 둡니다 (협업 규약 7장). */
public interface ErrorCode {

  /** 예: {@code CONTEST-001} */
  String getCode();

  HttpStatus getStatus();

  /** 화면에 그대로 보여 줄 문장 */
  String getMessage();
}
