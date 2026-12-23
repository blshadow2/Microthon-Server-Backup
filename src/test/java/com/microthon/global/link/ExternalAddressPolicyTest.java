package com.microthon.global.link;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ExternalAddressPolicyTest {

  private final ExternalAddressPolicy policy = new ExternalAddressPolicy();

  @ParameterizedTest
  @DisplayName("내부 주소와 예약된 주소를 막는다")
  @ValueSource(
      strings = {
        "0.0.0.0",
        "10.0.0.1",
        "100.64.0.1",
        "100.127.255.255",
        "127.0.0.1",
        "127.255.255.254",
        "169.254.169.254",
        "172.16.0.1",
        "172.31.255.255",
        "192.0.0.1",
        "192.168.0.1",
        "198.18.0.1",
        "198.19.255.255",
        "224.0.0.1",
        "240.0.0.1",
        "255.255.255.255",
        "::",
        "::1",
        "::ffff:127.0.0.1",
        "::ffff:a00:1",
        "::127.0.0.1",
        "64:ff9b::a00:1",
        "fc00::1",
        "fd00:ec2::254",
        "fe80::1",
        "ff02::1",
        "2001::1",
        "2001:db8::1",
        "2002:7f00:1::1"
      })
  void blocksInternalAddress(String address) throws Exception {
    assertThat(policy.allowsAddress(InetAddress.getByName(address))).isFalse();
  }

  @ParameterizedTest
  @DisplayName("인터넷 주소는 허용한다")
  @ValueSource(
      strings = {
        "1.1.1.1",
        "8.8.8.8",
        "100.63.255.255",
        "100.128.0.1",
        "140.82.112.3",
        "172.15.255.255",
        "172.32.0.1",
        "192.167.255.255",
        "223.255.255.255",
        "2606:4700::1111",
        "2001:4860:4860::8888",
        "2404:6800:400a::200e"
      })
  void allowsPublicAddress(String address) throws Exception {
    assertThat(policy.allowsAddress(InetAddress.getByName(address))).isTrue();
  }

  @ParameterizedTest
  @DisplayName("숫자를 다르게 써도 내부 주소면 막는다")
  @ValueSource(strings = {"localhost", "2130706433", "127.1", "0"})
  void blocksDisguisedAddress(String host) {
    assertThatThrownBy(() -> policy.resolve(host)).isInstanceOf(ExternalLinkException.class);
  }

  @Test
  @DisplayName("IP가 여러 개인 도메인은 하나만 내부 주소여도 막는다")
  void blocksPartlyInternalDomain() {
    ExternalAddressPolicy mixed =
        new ExternalAddressPolicy() {
          @Override
          InetAddress[] lookup(String host) throws UnknownHostException {
            return new InetAddress[] {
              InetAddress.getByName("8.8.8.8"), InetAddress.getByName("10.0.0.1")
            };
          }
        };
    assertThatThrownBy(() -> mixed.resolve("mixed.test")).isInstanceOf(ExternalLinkException.class);
  }

  @ParameterizedTest
  @DisplayName("http·https와 80·443 포트가 아니면 막는다")
  @ValueSource(
      strings = {
        "ftp://example.com/a",
        "file:///etc/passwd",
        "gopher://example.com",
        "https://example.com:8080",
        "http://example.com:22",
        "https://user:pw@example.com",
        "/path",
        "mailto:a@example.com"
      })
  void blocksOtherSchemesAndPorts(String url) {
    assertThatThrownBy(() -> policy.assertAllowed(URI.create(url)))
        .isInstanceOf(ExternalLinkException.class);
  }

  @ParameterizedTest
  @ValueSource(strings = {"http://example.com", "HTTPS://example.com:443/a?b=c", "http://a.b:80"})
  @DisplayName("일반 주소는 허용한다")
  void allowsNormalUrl(String url) {
    assertThatCode(() -> policy.assertAllowed(URI.create(url))).doesNotThrowAnyException();
  }
}
