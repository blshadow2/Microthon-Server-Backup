package com.microthon.global.link;

import static org.assertj.core.api.Assertions.assertThat;

import com.microthon.global.type.ReadStatus;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LinkContentTest {

  @Test
  @DisplayName("읽은 분량은 글자면 글자 수, 이미지면 장 수이다")
  void countsReadLength() {
    LinkContent.Image image = new LinkContent.Image("메인 화면", "image/png", new byte[] {1});

    assertThat(LinkContent.ofText("안녕👋", false).readLength()).isEqualTo(3);
    assertThat(LinkContent.ofImages(List.of(image, image), true).readLength()).isEqualTo(2);
    assertThat(LinkContent.notRead(ReadStatus.PRIVATE, false).readLength()).isZero();
  }
}
