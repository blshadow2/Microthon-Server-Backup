package com.microthon.global.link;

import com.microthon.global.type.ReadStatus;
import java.util.List;

/**
 * 링크에서 읽은 내용. 원문은 저장하거나 로그에 남기지 않습니다.
 *
 * @param readStatus 읽은 결과. READ가 아니면 text는 빈 문자열, images는 빈 목록
 * @param text 읽은 글자
 * @param images 화면 이미지 (Figma)
 * @param truncated 상한을 넘어 일부만 읽었는지
 * @param retryable 호출 한도나 상대 서버 오류처럼 나중에 다시 읽으면 될 수 있는지
 */
public record LinkContent(
    ReadStatus readStatus, String text, List<Image> images, boolean truncated, boolean retryable) {

  public static LinkContent ofText(String text, boolean truncated) {
    return new LinkContent(ReadStatus.READ, text, List.of(), truncated, false);
  }

  public static LinkContent ofImages(List<Image> images, boolean truncated) {
    return new LinkContent(ReadStatus.READ, "", List.copyOf(images), truncated, false);
  }

  public static LinkContent notRead(ReadStatus readStatus, boolean retryable) {
    return new LinkContent(readStatus, "", List.of(), false, retryable);
  }

  /** 읽은 분량. 이미지로 읽었으면 장 수, 아니면 글자 수입니다. */
  public int readLength() {
    return images.isEmpty() ? text.codePointCount(0, text.length()) : images.size();
  }

  /**
   * @param name 화면(프레임) 이름
   * @param mediaType 예: {@code image/png}
   */
  public record Image(String name, String mediaType, byte[] data) {}
}
