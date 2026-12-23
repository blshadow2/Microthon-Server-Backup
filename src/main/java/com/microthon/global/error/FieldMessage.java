package com.microthon.global.error;

/**
 * 항목별 검증 결과.
 *
 * @param field 항목 경로. 예: {@code criteria[0].name}
 * @param reason 화면에 보여 줄 문장
 */
public record FieldMessage(String field, String reason) {}
