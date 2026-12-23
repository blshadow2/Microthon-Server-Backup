package com.microthon.global.type;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class LinkTypeTest {

  @ParameterizedTest
  @DisplayName("주소로 링크 종류를 판별한다")
  @CsvSource({
    "https://github.com/owner/repo, GITHUB",
    "https://GitHub.com/owner/repo/tree/main?tab=readme, GITHUB",
    "https://docs.google.com/document/d/abc/edit, GOOGLE_DOCS",
    "https://docs.google.com/spreadsheets/d/abc, GOOGLE_SHEETS",
    "https://docs.google.com/presentation/d/abc, GOOGLE_SLIDES",
    "https://www.figma.com/design/abc/name, FIGMA",
    "https://figma.com/file/abc, FIGMA",
    "https://www.figma.com/proto/abc, FIGMA"
  })
  void detectsKnownLinks(String url, LinkType expected) {
    assertThat(LinkType.from(url)).isEqualTo(expected);
  }

  @ParameterizedTest
  @DisplayName("AI가 읽지 않는 주소와 잘못된 주소는 기타이다")
  @NullAndEmptySource
  @ValueSource(
      strings = {
        "https://github.com/owner",
        "https://github.com.evil.com/owner/repo",
        "https://evil.com/github.com/owner/repo",
        "https://github.com@evil.com/owner/repo",
        "https://docs.google.com/forms/d/abc",
        "https://www.figma.com/community",
        "ftp://github.com/owner/repo",
        "github.com/owner/repo",
        "https://exa mple.com",
        "그냥 글자"
      })
  void treatsOthersAsOther(String url) {
    assertThat(LinkType.from(url)).isEqualTo(LinkType.OTHER);
  }
}
