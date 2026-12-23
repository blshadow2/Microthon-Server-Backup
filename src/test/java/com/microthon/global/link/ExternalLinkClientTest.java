package com.microthon.global.link;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.microthon.global.link.ExternalLinkException.Reason;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** 이 PC에 띄운 서버(127.0.0.1)를 인터넷 서버로 보고, 나머지 내부 주소는 실제 규칙대로 막습니다. */
class ExternalLinkClientTest {

  private final List<String> requests = new CopyOnWriteArrayList<>();
  private final List<String> hosts = new CopyOnWriteArrayList<>();
  private final AtomicInteger lookups = new AtomicInteger();
  private HttpServer server;
  private ExternalLinkClient client;

  @BeforeEach
  void setUp() throws Exception {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
    server.createContext("/", this::handle);
    server.start();
    client = new ExternalLinkClient(new LocalServerPolicy(), Duration.ofSeconds(1));
  }

  @AfterEach
  void tearDown() throws Exception {
    client.close();
    server.stop(0);
  }

  @Test
  @DisplayName("본문과 형식, 마지막 주소를 돌려준다")
  void getsBody() {
    ExternalLinkResponse response = client.get(url("/redirect?to=/hello"));
    assertThat(response.status()).isEqualTo(200);
    assertThat(response.url()).isEqualTo(url("/hello"));
    assertThat(response.contentType()).isEqualTo("text/plain; charset=utf-8");
    assertThat(new String(response.body(), StandardCharsets.UTF_8)).isEqualTo("안녕");
    assertThat(response.truncated()).isFalse();
  }

  @Test
  @DisplayName("오류 상태도 그대로 돌려준다")
  void returnsErrorStatus() {
    assertThat(client.getStatus(url("/missing"))).isEqualTo(404);
  }

  @Test
  @DisplayName("리다이렉트는 3번까지 따라간다")
  void followsThreeRedirects() {
    assertThat(client.getStatus(url("/count/3"))).isEqualTo(200);
    assertReason(url("/count/4"), Reason.FAILED);
  }

  @ParameterizedTest
  @DisplayName("리다이렉트로 내부 주소나 다른 포트에 보내도 막는다")
  @ValueSource(
      strings = {
        "http://169.254.169.254/latest/meta-data",
        "http://10.0.0.1/",
        "http://[::1]/",
        "http://[::ffff:10.0.0.1]/",
        "http://localhost.internal.test/",
        "//192.168.0.1/admin",
        "http://public.test:22/",
        "file:///etc/passwd"
      })
  void blocksInternalRedirect(String target) {
    assertReason(url("/redirect?to=" + target), Reason.BLOCKED);
  }

  @ParameterizedTest
  @DisplayName("내부 주소는 처음부터 막는다")
  @ValueSource(
      strings = {
        "http://10.0.0.1/",
        "http://[::1]/",
        "http://localhost.internal.test/",
        "http://2852039166/",
        "http://１０.0.0.1/",
        "글자"
      })
  void blocksInternalAddress(String target) {
    assertReason(target, Reason.BLOCKED);
  }

  @Test
  @DisplayName("한 번만 조회한 IP로 접속하므로, 검사한 뒤 도메인의 IP를 바꿔도 내부로 가지 않는다")
  void connectsToCheckedAddress() {
    assertThat(client.getStatus("http://rebinding.test:" + port() + "/hello")).isEqualTo(200);
    assertThat(lookups).hasValue(1);
  }

  @Test
  @DisplayName("상태만 확인할 때는 끝나지 않는 본문을 받지 않는다")
  void ignoresBodyWhenCheckingStatus() {
    assertThat(client.getStatus(url("/endless"))).isEqualTo(200);
  }

  @Test
  @DisplayName("5MB를 넘는 본문은 앞부분만 받는다")
  void truncatesLargeBody() {
    ExternalLinkResponse response = client.get(url("/endless"));
    assertThat(response.body()).hasSize(ExternalLinkClient.MAX_BODY_BYTES);
    assertThat(response.truncated()).isTrue();
  }

  @ParameterizedTest
  @DisplayName("응답이 없거나 조금씩 보내도 전체 제한 시간에 끝낸다")
  @ValueSource(strings = {"/silent", "/drip"})
  void stopsSlowResponse(String path) {
    long startedAt = System.nanoTime();
    assertThatThrownBy(() -> client.get(url(path)))
        .isInstanceOfSatisfying(
            ExternalLinkException.class,
            e -> assertThat(e.getReason()).isIn(Reason.TIMEOUT, Reason.FAILED));
    assertThat(Duration.ofNanos(System.nanoTime() - startedAt)).isLessThan(Duration.ofSeconds(2));
  }

  @Test
  @DisplayName("도메인 조회가 늦어도 전체 제한 시간에 끝낸다")
  void stopsSlowLookup() {
    long startedAt = System.nanoTime();
    assertReason("http://slow.test/", Reason.TIMEOUT);
    assertThat(Duration.ofNanos(System.nanoTime() - startedAt)).isLessThan(Duration.ofSeconds(2));
  }

  @Test
  @DisplayName("없는 도메인은 접속 실패이다")
  void failsOnUnknownHost() {
    assertReason("http://unknown.test/", Reason.FAILED);
  }

  @Test
  @DisplayName("한글 도메인과 한글 경로에 접속한다")
  void supportsKorean() {
    assertThat(client.getStatus("http://한글.test:" + port() + "/안녕")).isEqualTo(200);
    assertThat(requests).containsExactly("/%EC%95%88%EB%85%95");
    assertThat(hosts).containsExactly("xn--bj0bj06e.test:" + port());
  }

  private void assertReason(String url, Reason reason) {
    assertThatThrownBy(() -> client.getStatus(url))
        .isInstanceOfSatisfying(
            ExternalLinkException.class, e -> assertThat(e.getReason()).isEqualTo(reason));
  }

  private int port() {
    return server.getAddress().getPort();
  }

  private String url(String path) {
    return "http://public.test:" + port() + path;
  }

  private void handle(HttpExchange exchange) throws IOException {
    String path = exchange.getRequestURI().getRawPath();
    requests.add(path);
    hosts.add(exchange.getRequestHeaders().getFirst("Host"));
    try (exchange) {
      if (path.equals("/redirect")) {
        redirect(exchange, exchange.getRequestURI().getRawQuery().substring("to=".length()));
      } else if (path.startsWith("/count/") && !path.equals("/count/0")) {
        redirect(exchange, "/count/" + (Integer.parseInt(path.substring("/count/".length())) - 1));
      } else if (path.equals("/missing")) {
        exchange.sendResponseHeaders(404, -1);
      } else if (path.equals("/silent")) {
        sleep(3000);
      } else if (path.equals("/drip") || path.equals("/endless")) {
        exchange.sendResponseHeaders(200, 0);
        writeForever(exchange.getResponseBody(), path.equals("/drip"));
      } else {
        byte[] body = "안녕".getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "text/plain; charset=utf-8");
        exchange.sendResponseHeaders(200, body.length);
        exchange.getResponseBody().write(body);
      }
    }
  }

  private static void redirect(HttpExchange exchange, String target) throws IOException {
    exchange.getResponseHeaders().add("Location", target);
    exchange.sendResponseHeaders(302, -1);
  }

  /** 받는 쪽이 끊으면 IOException으로 끝납니다. */
  private static void writeForever(OutputStream output, boolean slowly) throws IOException {
    byte[] chunk = new byte[slowly ? 1 : 64 * 1024];
    while (true) {
      output.write(chunk);
      output.flush();
      if (slowly) {
        sleep(100);
      }
    }
  }

  private static void sleep(long millis) {
    try {
      Thread.sleep(millis);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }

  private class LocalServerPolicy extends ExternalAddressPolicy {

    @Override
    boolean allowsPort(int port) {
      return port == port() || super.allowsPort(port);
    }

    @Override
    boolean allowsAddress(InetAddress address) {
      return address.getHostAddress().equals("127.0.0.1") || super.allowsAddress(address);
    }

    @Override
    InetAddress[] lookup(String host) throws UnknownHostException {
      return switch (host) {
        case "public.test", "xn--bj0bj06e.test" -> addresses("127.0.0.1");
        case "localhost.internal.test" -> addresses("10.0.0.1");
        case "rebinding.test" ->
            addresses(lookups.incrementAndGet() == 1 ? "127.0.0.1" : "10.0.0.1");
        case "slow.test" -> {
          sleep(3000);
          yield addresses("127.0.0.1");
        }
        case "unknown.test" -> throw new UnknownHostException(host);
        default -> super.lookup(host);
      };
    }

    private static InetAddress[] addresses(String address) throws UnknownHostException {
      return new InetAddress[] {InetAddress.getByName(address)};
    }
  }
}
