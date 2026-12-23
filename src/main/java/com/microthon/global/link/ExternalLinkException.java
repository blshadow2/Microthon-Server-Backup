package com.microthon.global.link;

import lombok.Getter;

/** 외부 주소에 접속하지 못했을 때. global/link 안에서만 쓰며, 밖에는 읽기 결과로 바꿔 알려 줍니다. */
@Getter
class ExternalLinkException extends RuntimeException {

  private final Reason reason;

  ExternalLinkException(Reason reason, String message) {
    super(message);
    this.reason = reason;
  }

  ExternalLinkException(Reason reason, Throwable cause) {
    super(cause);
    this.reason = reason;
  }

  enum Reason {
    /** 접속하면 안 되는 주소. 다시 시도해도 같음 */
    BLOCKED,
    /** 제한 시간 안에 끝나지 않음 */
    TIMEOUT,
    /** 없는 도메인, 연결 실패, 너무 많은 리다이렉트 */
    FAILED
  }
}
