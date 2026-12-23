package com.microthon.global.error;

import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 필터나 톰캣에서 난 오류처럼 GlobalExceptionHandler까지 오지 못한 오류를 같은 형식으로 응답합니다. */
@Hidden
@RestController
public class GlobalErrorController implements ErrorController {

  @RequestMapping("${spring.web.error.path:/error}")
  public ResponseEntity<ErrorResponse> handleError(HttpServletRequest request) {
    // 오류 없이 /error를 직접 부르면 상태 값이 없음
    int status =
        request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE) instanceof Integer code
            ? code
            : 404;
    CommonErrorCode errorCode = CommonErrorCode.fromStatus(status);
    return ResponseEntity.status(errorCode.getStatus()).body(ErrorResponse.from(errorCode));
  }
}
