package com.microthon.global.web;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.microthon.global.error.BusinessException;
import com.microthon.global.error.CommonErrorCode;
import com.microthon.global.error.FieldMessage;
import com.microthon.global.error.GlobalErrorController;
import com.microthon.global.page.CursorRequest;
import com.microthon.global.security.LoginCookie;
import com.microthon.global.security.LoginUser;
import com.microthon.global.support.ControllerTest;
import com.microthon.global.type.Part;
import com.microthon.global.type.Round;
import com.microthon.global.validation.TextLength;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.Cookie;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@ControllerTest(GlobalWebTest.SampleController.class)
@Import({GlobalWebTest.SampleController.class, GlobalErrorController.class})
class GlobalWebTest {

  private static final Cookie LOGIN = new Cookie(LoginCookie.NAME, "local-user-7");

  @Autowired private MockMvc mockMvc;

  // ---------------------------------------------------------------- 로그인과 권한

  @ParameterizedTest
  @DisplayName("공개 API는 로그인 없이 부를 수 있다")
  @ValueSource(strings = {"/api/v1/home", "/api/v1/contests/1"})
  void allowsPublicApi(String path) throws Exception {
    mockMvc.perform(get(path)).andExpect(status().isOk()).andExpect(content().string("비로그인"));
  }

  @Test
  @DisplayName("공개 API도 로그인하면 사용자를 받는다")
  void passesLoginUser() throws Exception {
    mockMvc.perform(get("/api/v1/home").cookie(LOGIN)).andExpect(content().string("7"));
  }

  @ParameterizedTest
  @DisplayName("그 밖의 API는 세션 쿠키가 없거나 틀리면 401이다")
  @CsvSource({
    "/api/v1/contests/1/manage/applicants, ''",
    "/api/v1/users/me, ''",
    "/api/v1/users/me, wrong"
  })
  void requiresLogin(String path, String token) throws Exception {
    mockMvc
        .perform(get(path).cookie(new Cookie(LoginCookie.NAME, token)))
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.code").value("COMMON-401"))
        .andExpect(jsonPath("$.message").value("로그인이 필요해요"))
        .andExpect(jsonPath("$.fieldErrors", hasSize(0)));
  }

  @Test
  @DisplayName("운영자 API는 로그인해도 403이다")
  void deniesAdminApi() throws Exception {
    mockMvc
        .perform(post("/api/v1/admin/contests/1/matching/rerun").cookie(LOGIN))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("COMMON-403"));
  }

  @Test
  @DisplayName("설정에 적은 프론트엔드 주소만 CORS를 허용한다")
  void allowsConfiguredOrigin() throws Exception {
    mockMvc
        .perform(
            options("/api/v1/users/me")
                .header("Origin", "http://localhost:3000")
                .header("Access-Control-Request-Method", "PATCH"))
        .andExpect(status().isOk())
        .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"));
    mockMvc
        .perform(
            options("/api/v1/users/me")
                .header("Origin", "https://evil.example")
                .header("Access-Control-Request-Method", "PATCH"))
        .andExpect(status().isForbidden());
  }

  @Test
  @DisplayName("다른 사이트가 폼으로 보낸 요청은 쿠키가 있어도 처리하지 않는다")
  void rejectsCrossSiteRequest() throws Exception {
    for (String origin : List.of("https://evil.example", "null")) {
      mockMvc
          .perform(
              post("/api/v1/test/actions")
                  .cookie(LOGIN)
                  .header("Origin", origin)
                  .contentType(MediaType.APPLICATION_FORM_URLENCODED))
          .andExpect(status().isForbidden());
    }
    mockMvc
        .perform(
            post("/api/v1/test/actions").cookie(LOGIN).header("Origin", "http://localhost:3000"))
        .andExpect(status().isOk())
        .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
  }

  // ---------------------------------------------------------------- 오류 응답

  @ParameterizedTest
  @DisplayName("예외를 정해진 상태와 코드로 바꾼다")
  @CsvSource({
    "business, 403, COMMON-403, 1월 9일까지 신청할 수 없어요",
    "version, 409, COMMON-409, 다른 팀원이 먼저 수정했어요. 최신 내용을 불러온 뒤 다시 저장해주세요",
    "denied, 403, COMMON-403, 이 작업을 할 수 있는 권한이 없어요",
    "unexpected, 500, COMMON-500, 일시적인 오류예요. 잠시 후 다시 시도해주세요"
  })
  void convertsException(String kind, int status, String code, String message) throws Exception {
    mockMvc
        .perform(get("/api/v1/test/errors/" + kind).cookie(LOGIN))
        .andExpect(status().is(status))
        .andExpect(jsonPath("$.code").value(code))
        .andExpect(jsonPath("$.message").value(message))
        .andExpect(jsonPath("$.fieldErrors", hasSize(0)));
  }

  @Test
  @DisplayName("서비스가 던진 항목별 이유를 그대로 보낸다")
  void keepsFieldErrorsOfBusinessException() throws Exception {
    mockMvc
        .perform(get("/api/v1/test/errors/fields").cookie(LOGIN))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors[0].field").value("criteria"))
        .andExpect(jsonPath("$.fieldErrors[0].reason").value("배점 합계가 100점이어야 해요"));
  }

  @Test
  @DisplayName("없는 경로와 지원하지 않는 메서드는 404이다")
  void returnsNotFound() throws Exception {
    mockMvc
        .perform(get("/api/v1/nothing").cookie(LOGIN))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("COMMON-404"));
    mockMvc
        .perform(put("/api/v1/home").cookie(LOGIN))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("COMMON-404"));
  }

  @Test
  @DisplayName("필터나 톰캣에서 난 오류도 같은 형식이다")
  void convertsContainerError() throws Exception {
    mockMvc
        .perform(get("/error").cookie(LOGIN).requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 503))
        .andExpect(status().isInternalServerError())
        .andExpect(jsonPath("$.code").value("COMMON-500"));
  }

  @Test
  @DisplayName("본문 검증에 실패하면 항목별 이유를 모두 보낸다")
  void returnsFieldErrors() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/test/bodies")
                .cookie(LOGIN)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"name": "여섯글자이름", "password": "pw", "part": "SERVER",
                     "items": [{"title": " "}]}
                    """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("COMMON-400"))
        .andExpect(jsonPath("$.fieldErrors[*].field", containsInAnyOrder("name", "items[0].title")))
        .andExpect(
            jsonPath("$.fieldErrors[*].reason", containsInAnyOrder("1~5자로 입력해주세요", "제목을 입력해주세요")));
  }

  @Test
  @DisplayName("클래스에 붙인 제약은 항목 이름 없이 이유를 보낸다")
  void returnsClassLevelError() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/test/periods")
                .cookie(LOGIN)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"startDay\": 5, \"endDay\": 3}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors", hasSize(1)))
        .andExpect(jsonPath("$.fieldErrors[0].field").value(""))
        .andExpect(jsonPath("$.fieldErrors[0].reason").value("종료일이 시작일보다 빨라요"));
  }

  @ParameterizedTest
  @DisplayName("읽을 수 없는 본문은 400이고, 알 수 있으면 항목을 알려 준다")
  @CsvSource(
      delimiter = '|',
      value = {
        "{\"part\": \"CHEF\"} | part",
        "{\"items\": [{\"title\": \"a\"}, {\"title\": {}}]} | items[1].title"
      })
  void returnsPathOfUnreadableField(String body, String field) throws Exception {
    mockMvc
        .perform(
            post("/api/v1/test/bodies")
                .cookie(LOGIN)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("COMMON-400"))
        .andExpect(jsonPath("$.fieldErrors[0].field").value(field));
  }

  @Test
  @DisplayName("깨진 JSON과 JSON이 아닌 본문은 400이다")
  void rejectsBrokenBody() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/test/bodies")
                .cookie(LOGIN)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("COMMON-400"));
    mockMvc
        .perform(
            post("/api/v1/test/bodies")
                .cookie(LOGIN)
                .contentType(MediaType.TEXT_PLAIN)
                .content("name=a"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("COMMON-400"));
  }

  @ParameterizedTest
  @DisplayName("쿼리 값이 없거나 틀리면 어느 항목인지 알려 준다")
  @CsvSource({
    "/api/v1/test/queries, count",
    "/api/v1/test/queries?count=a, count",
    "/api/v1/test/queries?count=99, count",
    "/api/v1/test/queries?count=1&part=CHEF, part",
    "/api/v1/test/cursors?size=a, size"
  })
  void returnsQueryFieldErrors(String path, String field) throws Exception {
    mockMvc
        .perform(get(path).cookie(LOGIN))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("COMMON-400"))
        .andExpect(jsonPath("$.fieldErrors", hasSize(1)))
        .andExpect(jsonPath("$.fieldErrors[0].field").value(field));
  }

  // ---------------------------------------------------------------- 요청 값 변환

  @Test
  @DisplayName("문자열 앞뒤 공백을 지우고 비밀번호는 그대로 둔다. 이모지 1개는 1자로 센다")
  void trimsStrings() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/test/bodies")
                .cookie(LOGIN)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"name": "  다섯글자👋 ", "password": " pw ", "part": "SERVER",
                     "items": [{"title": " 제목 "}], "tags": [" a "]}
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("다섯글자👋"))
        .andExpect(jsonPath("$.password").value(" pw "))
        .andExpect(jsonPath("$.items[0].title").value("제목"))
        .andExpect(jsonPath("$.tags[0]").value("a"));
  }

  @Test
  @DisplayName("경로의 소문자 회차를 Enum으로 바꾸고, 없는 회차는 400이다")
  void convertsRound() throws Exception {
    mockMvc
        .perform(get("/api/v1/test/rounds/mid1").cookie(LOGIN))
        .andExpect(content().string("MID1"));
    mockMvc
        .perform(get("/api/v1/test/rounds/mid9").cookie(LOGIN))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors[0].field").value("round"));
  }

  @Test
  @DisplayName("커서 요청은 쿼리에서 채워진다")
  void bindsCursorRequest() throws Exception {
    mockMvc
        .perform(get("/api/v1/test/cursors").cookie(LOGIN))
        .andExpect(content().string("null/20"));
    mockMvc
        .perform(get("/api/v1/test/cursors?cursor=abc&size=500").cookie(LOGIN))
        .andExpect(content().string("abc/100"));
  }

  record SampleRequest(
      @TextLength(min = 1, max = 5) String name,
      @KeepWhitespace String password,
      Part part,
      List<@Valid Item> items,
      List<String> tags) {

    record Item(@NotBlank(message = "제목을 입력해주세요") String title) {}
  }

  @ValidPeriod
  record PeriodRequest(int startDay, int endDay) {}

  @Target(ElementType.TYPE)
  @Retention(RetentionPolicy.RUNTIME)
  @Constraint(validatedBy = ValidPeriodValidator.class)
  @interface ValidPeriod {
    String message() default "종료일이 시작일보다 빨라요";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
  }

  static class ValidPeriodValidator implements ConstraintValidator<ValidPeriod, PeriodRequest> {
    @Override
    public boolean isValid(PeriodRequest request, ConstraintValidatorContext context) {
      return request.startDay() <= request.endDay();
    }
  }

  @RestController
  static class SampleController {

    @GetMapping({"/api/v1/home", "/api/v1/contests/{contestId}"})
    String open(@AuthenticationPrincipal LoginUser loginUser) {
      return loginUser == null ? "비로그인" : loginUser.userId().toString();
    }

    @PostMapping("/api/v1/test/bodies")
    SampleRequest body(@Valid @RequestBody SampleRequest request) {
      return request;
    }

    @PostMapping("/api/v1/test/periods")
    void period(@Valid @RequestBody PeriodRequest request) {}

    @PostMapping("/api/v1/test/actions")
    void action() {}

    @GetMapping("/api/v1/test/queries")
    String query(
        @RequestParam @Max(value = 10, message = "10 이하로 입력해주세요") int count,
        @RequestParam(required = false) Part part) {
      return count + "/" + part;
    }

    @GetMapping("/api/v1/test/cursors")
    String cursor(CursorRequest request) {
      return request.cursor() + "/" + request.size();
    }

    @GetMapping("/api/v1/test/rounds/{round}")
    String round(@PathVariable Round round) {
      return round.name();
    }

    @GetMapping("/api/v1/test/errors/{kind}")
    void error(@PathVariable String kind) {
      throw switch (kind) {
        case "business" -> new BusinessException(CommonErrorCode.FORBIDDEN, "1월 9일까지 신청할 수 없어요");
        case "fields" ->
            new BusinessException(
                CommonErrorCode.INVALID_INPUT,
                List.of(new FieldMessage("criteria", "배점 합계가 100점이어야 해요")));
        case "version" -> new ObjectOptimisticLockingFailureException("Submission", 1L);
        case "denied" -> new AccessDeniedException("거부");
        default -> new IllegalStateException("DB 비밀번호 같은 내부 정보");
      };
    }
  }
}
