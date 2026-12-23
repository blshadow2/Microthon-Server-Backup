package com.microthon.global.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 글자 수 검증. {@code @Size}는 이모지 1개를 2자로 세므로 화면 글자 수에는 이 애너테이션을 씁니다.
 *
 * <p>MySQL VARCHAR의 길이와 같은 기준(코드 포인트)으로 셉니다. 여러 이모지를 합친 문자(가족 이모지 등)는 2자 이상입니다. null은 통과하므로 필수 값에는
 * {@code @NotBlank}를 함께 붙입니다.
 */
@Documented
@Constraint(validatedBy = TextLengthValidator.class)
@Target({
  ElementType.FIELD,
  ElementType.PARAMETER,
  ElementType.RECORD_COMPONENT,
  ElementType.TYPE_USE
})
@Retention(RetentionPolicy.RUNTIME)
public @interface TextLength {

  int min() default 0;

  int max();

  String message() default "{min}~{max}자로 입력해주세요";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};
}
