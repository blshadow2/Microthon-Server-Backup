# 마이크로톤 서버 개발 규칙

서버 개발자 6명이 서로 다른 패키지를 동시에 만들 때 이름과 형식이 달라 생기는 오류를 막기 위한 규칙입니다. 규칙마다 이유는 [서버 협업 규약](docs/마이크로톤_서버_협업규약.md)에, 실행 방법과 버전은 [개발 환경](docs/개발_환경.md)에 있습니다.

이름은 `docs/마이크로톤_기능별_구현계획.xlsx`의 **용어 사전** 시트에서 가져오고, 패키지 담당과 호출 관계는 **작업 분배**·**패키지 의존** 시트를 봅니다.

## 1. 기본 원칙

1. 한 패키지는 한 사람이 소유합니다. 소유자가 그 패키지의 PR을 승인하고 병합하고, 다른 사람은 PR로만 바꿉니다.
2. 이름은 용어 사전에서 가져옵니다. 사전에 없는 이름이 필요하면 사전부터 고치고 같은 PR에 올립니다.
3. 다른 패키지는 Reader, Facade, 이벤트로만 만납니다. 다른 패키지의 Repository나 엔티티를 직접 쓰지 않습니다.
4. `global`을 바꿀 때는 2명 이상이 승인합니다.
5. CI를 통과하지 못한 PR은 병합하지 않습니다.
6. 설계 엑셀은 S1이 관리하고, 바꿀 내용은 이슈로 요청합니다.

## 2. 패키지 구조와 계층 (MVC·JPA)

도메인 패키지마다 Controller → Service → Repository 계층과 JPA 엔티티로 나눕니다. 서버는 REST API만 제공하므로 응답 DTO(JSON)가 View 역할을 합니다. 자세한 규칙과 예시 코드는 [협업 규약 3장](docs/마이크로톤_서버_협업규약.md)에 있습니다.

```
com.microthon
├── global/            공통 코드 (global/ai는 S6)
│   ├── config/        JpaConfig, TimeConfig(Clock), AsyncConfig, OpenApiConfig
│   ├── entity/        BaseTimeEntity, BaseCreatedTimeEntity
│   ├── error/         ErrorCode, CommonErrorCode, BusinessException, GlobalExceptionHandler
│   ├── link/          LinkContentReader (외부 링크 접속·읽기)
│   ├── page/          CursorRequest, CursorPage, OffsetPage
│   ├── security/      SecurityConfig, LoginUser, LoginUserResolver
│   ├── validation/    TextLength (글자 수 검증)
│   ├── web/           WebConfig, RequestTime (요청을 받은 시각), KeepWhitespace
│   └── type/          Part, Round, LinkType, ReadStatus (여러 패키지가 함께 쓰는 Enum)
└── contest/           패키지 하나 = 도메인 하나, 소유자 한 명
    ├── controller/    ContestController, ContestManageController
    ├── dto/request/   ContestCreateRequest (record + Bean Validation)
    ├── dto/response/  ContestDetailResponse (record, from(엔티티))
    ├── service/       ContestService, ContestQueryService, ContestReaderImpl, ContestFacadeImpl
    ├── repository/    ContestRepository (JpaRepository)
    ├── entity/        Contest, ContestPart, TemplateType
    ├── exception/     ContestErrorCode
    ├── provided/      ContestReader, ContestFacade, ContestSummary, ContestStatus (다른 패키지에 공개)
    ├── event/         ContestCanceledEvent (다른 패키지가 구독)
    └── infra/         외부 API 클라이언트 (필요할 때만)
```

다른 패키지가 import할 수 있는 곳은 `provided`와 `event`뿐입니다.

| 계층 | 쓸 수 있는 것 | 쓰면 안 되는 것 |
|---|---|---|
| controller | 자기 패키지 service, dto | repository, 엔티티 |
| service | repository, entity, dto, exception, provided, event | controller |
| repository | entity | controller, service, dto |
| entity | 같은 패키지 entity, 자기 provided의 Enum, exception | controller, service, repository, dto |
| dto | entity (변환할 때), provided의 Enum | controller, service, repository |
| provided, event | 자기 provided, `global/type` | 나머지 계층 |

**Controller**
- 검증(`@Valid`), 서비스 메서드 하나 호출, 응답 DTO 반환만 합니다. 엔티티를 반환하지 않고 예외를 잡지 않습니다.
- 상태 코드: 조회·변경 200, 생성 201, 본문 없음 204.

**DTO**
- 모두 `record`입니다. 요청은 Bean Validation과 `toEntity(...)`, 응답은 `static from(엔티티)`를 가집니다.
- 엔티티는 DTO를 모르고, Mapper 클래스는 쓰지 않습니다.

**Service**
- 쓰기 `{대상}Service`는 `@Transactional`, 조회 `{대상}QueryService`는 `@Transactional(readOnly = true)`입니다.
- 엔티티를 Controller에 넘기지 않습니다(`open-in-view: false`).
- 조회한 엔티티는 메서드로 바꾸고 `save()`를 다시 부르지 않습니다(변경 감지). `save()`는 새 엔티티에만 씁니다.

**Repository**
- `JpaRepository<엔티티, Long>`을 상속하고 메서드 이름 쿼리, `@Query` JPQL 순서로 씁니다.
- native query는 이유를 주석으로 남길 때만 씁니다.
- 연관 엔티티를 쓰는 목록은 `@EntityGraph`나 `join fetch`로 N+1을 막습니다.

**엔티티**
- `@Entity`, `@Table(name)`, `@Getter`, `@NoArgsConstructor(access = PROTECTED)`를 붙입니다. `@Setter`·`@Data`는 쓰지 않습니다.
- 생성은 `create(...)`, 변경은 `publish()`처럼 뜻이 드러나는 메서드로 합니다.
- `@ManyToOne`·`@OneToOne`은 `fetch = LAZY`입니다. `@OneToMany`는 함께 저장되는 자식에만 쓰고, `@ManyToMany`는 쓰지 않습니다.
- 연관관계는 같은 패키지 안에서만 겁니다. 다른 패키지 엔티티는 ID(`Long contestId`)로만 가집니다.
- ERD에 `createdAt`·`updatedAt`이 다 있으면 `BaseTimeEntity`, `createdAt`만 있으면 `BaseCreatedTimeEntity`를 상속합니다.

## 3. 패키지 사이 호출

| 하려는 일 | 방법 | 방향 |
|---|---|---|
| 다른 패키지 데이터 읽기 | `{패키지}Reader` 호출, 엔티티 대신 `{대상}Summary` record를 받음 | 제한 없음 |
| 다른 패키지 데이터 바꾸기 | `{패키지}Facade` 호출 | 아래 층으로만 |
| 위 층 패키지에 알리기 | `{대상}{과거분사}Event` 발행 | 아래 층 → 위 층 |
| 마감 시각에 처리하기 | `ProcessStepHandler` 구현 | common 실행기가 호출 |

- Reader는 자기 패키지의 Repository만 씁니다.
- `@ManyToOne` 같은 연관관계는 같은 패키지 안에서만 겁니다. 다른 패키지의 엔티티는 `Long contestId`처럼 ID로만 가집니다.
- 같은 트랜잭션에서 처리할 이벤트는 `@EventListener`, 나중에 해도 되는 일은 `@TransactionalEventListener(phase = AFTER_COMMIT)` + `@Async`를 씁니다.
- 알림 메일은 이벤트로 보내지 않고 `NotificationFacade`를 직접 부릅니다.
- 마감 처리 단계는 다시 실행해도 결과가 같아야 합니다.

**의존 층** (쓰기 호출과 이벤트 구독은 이 순서를 따르고, 낮은 층은 높은 층을 모릅니다)

| 층 | 패키지 | 층 | 패키지 |
|---|---|---|---|
| 0 | common | 5 | team |
| 1 | user | 6 | submission |
| 2 | notification | 7 | feedback |
| 3 | auth, contest | 8 | judging |
| 4 | application | | |

## 4. 이름

### 공통

- 영어 이름은 용어 사전을 따르고, 로마자 표기(`daehoe`)는 쓰지 않습니다.
- 약어도 일반 단어처럼 씁니다. `userId`, `aiUsage`, `apiUrl`, `HttpClient` (O) / `userID`, `URL`, `AIUsage` (X)
- 컬렉션은 복수형으로 씁니다. 예: `members`, `criteria`, `partLinks`

### 클래스

클래스 이름은 패키지 이름이나 그 패키지의 엔티티 이름으로 시작하고, 프로젝트 전체에서 하나뿐이어야 합니다(`ContestService`, `BookmarkRepository` (O), `StatusService` (X)). 이름이 겹치면 Spring 빈 충돌로 앱이 시작되지 않으므로 `Validator`, `Mapper` 같은 일반 이름은 쓰지 않습니다.

| 대상 | 규칙 | 예 |
|---|---|---|
| 컨트롤러 | `{대상}Controller` | `ContestController` |
| 서비스 | 쓰기 `{대상}Service`, 조회 `{대상}QueryService` | `TeamService`, `TeamQueryService` |
| Repository | `{엔티티}Repository` | `TeamInvitationRepository` |
| 공개 인터페이스 | `{패키지}Reader`, `{패키지}Facade` (구현은 `~Impl`) | `TeamReader`, `TeamReaderImpl` |
| Reader 반환값 / Facade 입력값 | `{대상}Summary` / `{대상}{동작}Command` (record) | `ContestSummary`, `ApplicationCancelCommand` |
| 이벤트 구독 | `{패키지}EventListener` | `TeamEventListener` |
| 집계 조회 결과 | `{대상}Row` (record, repository) | `ApplicationCountRow` |
| 요청 DTO | `{대상}{동작}Request` | `ContestCreateRequest` |
| 응답 DTO | `{대상}{형태}Response` | `ContestDetailResponse` |
| 이벤트 | `{대상}{과거분사}Event` | `ApplicationCanceledEvent` |
| 마감 처리 | `{대상}{동작}StepHandler` | `SubmissionLockStepHandler` |
| 오류 코드 | `{패키지}ErrorCode` | `ContestErrorCode` |

### 메서드

| 의미 | 이름 | 없을 때 |
|---|---|---|
| 하나 조회 | `get{대상}` | 예외 |
| 하나 찾기 | `find{대상}` | `Optional` |
| 조건 목록 | `search{대상}s` | 빈 목록 |
| 존재 확인 | `exists{대상}` | `false` |
| 권한·상태 검증 | `assert{조건}` | 예외 |
| 생성·변경·삭제 | `create`, `update`, `delete` | - |
| 상태 전환 | 동사 그대로 (`publish`, `cancel`, `confirm`, `withdraw`) | - |

### 필드·JSON 키·DB 컬럼

엔티티 필드, JSON 키, DB 컬럼은 같은 이름을 씁니다. DB 컬럼은 필드 이름의 snake_case입니다.

| 종류 | 규칙 | 예 |
|---|---|---|
| 다른 엔티티 참조 | `{대상}Id`, 역할이 있으면 `{역할}{대상}Id` | `contestId`, `savedByUserId` |
| 시각 / 기한 / 날짜 | `~At` / `~Until` / `~Date` | `createdAt`, `lockedUntil`, `sendDate` |
| boolean | 형용사·과거분사, **`is`로 시작하지 않음** | `agreed`, `confirmed` |
| 개수 / 순서 | `~Count` / `sortOrder` | `attemptCount` |
| 동시 수정 확인 | `version` | |
| JSON 컬럼 | `~Json` (전용 record로 변환) | `resultJson` |
| 해시 값 | `~Hash` | `passwordHash`, `tokenHash` |

boolean 필드를 `isAgreed`로 지으면 JSON 키가 `agreed`로 바뀌어 필드 이름과 달라집니다. 메서드 `isAgreed()`는 괜찮습니다.

### 타입

| 논리 타입 | DB | Java |
|---|---|---|
| ID, 참조 | BIGINT | Long |
| 정수 | INT (TINYINT·SMALLINT 쓰지 않음) | Integer (필수면 int) |
| 소수 점수 | DECIMAL | BigDecimal |
| 참·거짓 | BOOLEAN | boolean |
| 시각 / 날짜 | DATETIME / DATE | LocalDateTime / LocalDate |
| 문자 | VARCHAR, CHAR, TEXT | String |
| Enum | VARCHAR(30) | `@Enumerated(EnumType.STRING)` |
| JSON | JSON | 전용 record |

- Enum은 `ORDINAL`로 저장하지 않습니다. 새 값은 끝에 추가하고, 값 이름을 바꿀 때는 마이그레이션을 함께 올립니다.
- 같은 이름의 필드는 어느 엔티티에서나 같은 Java 타입입니다(`status`, `type` 제외).

### DB

| 대상 | 규칙 | 예 |
|---|---|---|
| 테이블 | 엔티티 이름의 snake_case 단수, `@Table(name)` 필수 | `team_invitation` |
| 예외 | `User`는 예약어라 `users` | |
| PK | `id` BIGINT AUTO_INCREMENT | |
| FK 컬럼 | `{대상}_id` | `contest_id` |
| 인덱스 / 유니크 | `idx_{테이블}_{컬럼}` / `uk_{테이블}_{컬럼}` | `idx_application_contest_id` |
| FK 제약 | `fk_{테이블}_{참조 테이블}` | `fk_application_contest` |
| 공통 시각 | `createdAt`, `updatedAt`은 `BaseTimeEntity` 상속 | |

### 마이그레이션 (Flyway)

파일을 만드는 방법과 오류 해결은 [Flyway 사용법](docs/Flyway_사용법.md)에 있습니다.

- 파일 이름: `V{yyyyMMddHHmm}__{패키지}_{내용}.sql` (예: `V202701051030__contest_add_notice.sql`). `V1`, `V2` 순번은 쓰지 않습니다.
- 자기 패키지의 테이블만 바꿉니다.
- main에 병합된 파일은 고치지 않고, 고칠 내용은 새 파일로 올립니다.
- 병합할 때 내 파일의 버전이 main의 마지막 파일보다 작으면 시각을 다시 붙입니다.

## 5. API

### 경로와 메서드

| 대상 | 규칙 | 예 |
|---|---|---|
| 기본 | `/api/v1` + 복수 명사, kebab-case | `/api/v1/contests` |
| 경로 변수 | 필드 이름과 같게 | `{contestId}` |
| 내 정보 | `/users/me/...` | `/users/me/bookmarks` |
| 주최자 운영 | `/contests/{contestId}/manage/...` | `/manage/applicants` |
| 운영자 | `/admin/...` | `/admin/contests/{contestId}/matching/rerun` |
| 상태 전환 | `POST /{자원}/{동사}` | `POST /contests/{contestId}/publish` |

GET 조회, POST 생성·상태 전환, PUT 전체 저장(임시 저장 포함), PATCH 일부 변경, DELETE 삭제.

API 경로는 패키지가 아니라 화면 기준으로 정합니다. 컨트롤러 메서드에는 엑셀의 API ID를 `@Operation(operationId = "CONTEST-13")`로 붙입니다.

### 요청과 응답

- JSON 키는 camelCase이고 필드 이름과 같습니다.
- 시각은 `"2027-03-02T09:00:00"` 형식, 한국 시간입니다.
- Enum은 코드 문자열(`"RECRUITING"`)로 주고받습니다.
- 값이 없는 필드도 빼지 않고 `null`로 보냅니다.
- 성공 응답은 본문을 감싸지 않습니다. 생성은 201입니다.
- 동시에 고칠 수 있는 자원은 요청에 `version`을 받고, 다르면 409를 돌려줍니다.

### 목록

| 종류 | 쓰는 곳 | 요청 | 응답 |
|---|---|---|---|
| `CursorPage<T>` | 사용자 화면의 무한 스크롤 | `cursor`, `size` | `items`, `hasNext`, `nextCursor` |
| `OffsetPage<T>` | 주최자·운영자 표 | `page` (0부터), `size` | `items`, `totalCount`, `page`, `size` |

### 오류 응답

```json
{
  "code": "CONTEST-003",
  "message": "모집 기간이 끝나 신청할 수 없어요.",
  "fieldErrors": [{ "field": "name", "reason": "1~50자로 입력해 주세요." }]
}
```

`message`는 화면에 그대로 보여 줄 수 있는 문장으로 씁니다.

## 6. 오류 코드

형식은 `{접두어}-{세 자리 숫자}`이고, 각 패키지는 `{패키지}ErrorCode` Enum에서 자기 번호만 늘려 갑니다.

| 패키지 | 접두어 | 패키지 | 접두어 |
|---|---|---|---|
| auth | AUTH | submission | SUB |
| user | USER | feedback | FEEDBACK |
| contest | CONTEST | judging | JUDGE |
| application | APPLY | notification | NOTI |
| team | TEAM | common | COMMON |

공통 오류: `COMMON-400` 입력값 오류(`fieldErrors` 포함), `COMMON-401` 로그인 필요, `COMMON-403` 권한 없음, `COMMON-404` 없는 자원, `COMMON-409` 다른 사람이 먼저 수정함, `COMMON-429` 요청이 너무 많음, `COMMON-500` 서버 오류.

## 7. 그 밖의 규칙

- **시간대**: JVM, DB 연결, JSON 모두 `Asia/Seoul`
- **트랜잭션**: `@Transactional`은 service에만. 조회 서비스는 `readOnly = true`
- **주입**: 생성자 주입만 (`@RequiredArgsConstructor` + `private final`), 필드 `@Autowired` 금지
- **설정 키**: `microthon.{패키지}.{항목}` (예: `microthon.feedback.retry-count`)
- **로그**: 이메일, 토큰, 비밀번호는 남기지 않음
- **테스트**: 단위 테스트 `{대상}Test`, DB를 쓰는 테스트 `{대상}IntegrationTest`, 테스트 이름은 `@DisplayName`에 한국어로

## 8. Git과 리뷰

| 대상 | 규칙 | 예 |
|---|---|---|
| 브랜치 | `{종류}/{패키지}/{API·기능 ID}-{설명}` | `feat/contest/CONTEST-13-publish` |
| 종류 | `feat`, `fix`, `refactor`, `test`, `chore`, `docs` | |
| 커밋 | `{종류}({패키지}): {내용} ({ID})` | `feat(contest): 대회 게시 API (CONTEST-13)` |
| 병합 | squash merge, main 직접 push 금지 | |

- PR은 400줄 이하로 작게 올리고, 하루 한 번 이상 main에 병합합니다.
- `CODEOWNERS`로 패키지 소유자를 리뷰어로 자동 지정합니다.
- `global`, `build.gradle`, CI 설정은 2명 이상이 승인합니다.
- 다른 사람의 패키지는 소유자에게 이슈로 요청하거나, PR을 올리고 소유자 승인을 받습니다.

## 9. 자동 검사

| 검사 | 도구 | 막는 오류 | 지금 |
|---|---|---|---|
| 코드 형식 | Spotless (google-java-format) | 들여쓰기·import 순서 차이 | 동작 (`build`에 포함) |
| 이름 | Checkstyle | `userID` 같은 약어, `is`로 시작하는 boolean 필드, 패키지 이름, `*` import | 동작 (`build`에 포함) |
| 엔티티와 테이블 | Flyway + Testcontainers MySQL + `ddl-auto: validate` | 필드와 컬럼의 이름·타입 불일치 | 동작 (Docker 필요) |
| 구조 | ArchUnit | 다른 패키지 내부 사용, 아래에서 위로 쓰기 호출·이벤트 구독, 계층 의존, 클래스 접미사, 같은 이름 클래스, service 밖 `@Transactional`, 필드 주입 | 의존성만 있음, 테스트 작성 필요 |
| JPA 매핑 | ArchUnit | `@Table` 없는 엔티티, EAGER 연관관계, `@ManyToMany`, `ORDINAL` Enum, 엔티티 setter | 의존성만 있음, 테스트 작성 필요 |
| 마이그레이션 버전 | 스크립트 | 같은 버전, main보다 이른 버전 | 만들 것 |
| API 목록 | 카탈로그 테스트 (`api-catalog.csv`) | 엑셀 API 목록과 컨트롤러의 메서드·경로 차이 | 만들 것 |
| 필드 이름 | 용어 사전 테스트 (`glossary.csv`) | 사전에 없는 엔티티 필드 이름 | 만들 것 |
| PR 검사 | CI (GitHub Actions) | 위 검사를 통과하지 않은 병합 | 만들 것 |

커밋 전에 `./gradlew spotlessApply`로 형식을 맞추고, `./gradlew build`가 통과하는지 확인합니다.
