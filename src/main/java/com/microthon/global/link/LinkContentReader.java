package com.microthon.global.link;

/**
 * 사용자가 제출한 링크에 접속해 확인하고 내용을 읽습니다. 링크 종류는 {@code LinkType.from(url)}로 판별합니다.
 *
 * <p>외부에 접속하므로 오래 걸릴 수 있습니다. DB 트랜잭션 안에서 부르지 않습니다.
 */
public interface LinkContentReader {

  /** 서비스 링크가 열리는지. 본문은 받지 않고 상태 코드만 봅니다. 접속이 막힌 주소도 false입니다. */
  boolean checkReachable(String url);

  /** AI가 읽을 수 있는 공개 링크인지. 5초 안에 확인하지 못하면 null입니다. */
  Boolean checkReadable(String url);

  /** 내용을 읽습니다. 읽지 못해도 예외를 던지지 않고 {@link LinkContent#readStatus()}로 알려 줍니다. */
  LinkContent read(String url);
}
