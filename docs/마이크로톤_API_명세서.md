# 마이크로톤 API 명세서

2026-12-22 · 서버 API 94개 · 대상: 서버 개발자 6명, 프론트엔드

API마다 요청·응답 필드의 타입과 제약, 오류 코드를 정리한 문서입니다. 경로와 권한은 패키지별 API·엔티티 엑셀에서, 제약과 오류 문구는 기능정의서에서, 형식 규칙은 서버 협업 규약 6·7장에서 가져왔습니다.

엑셀에는 요청·응답 항목의 이름만 있었습니다. 그래서 **타입, null 여부, 상태 코드, 오류 번호는 이 문서에서 처음 정한 제안**입니다. 각 패키지 담당자가 확인하고 확정해 주세요. 설계와 다르게 적은 곳은 부록 A, 결정이 필요한 곳은 부록 B에 모았습니다.

| 우선순위 | API 수 |
|---|---|
| MVP | 71 |
| MVP 후순위 | 2 |
| 확장 | 20 |
| 확장 2차 | 1 |
| 합계 | 94 |

## 1. 읽는 방법

- `agreements.terms`는 `agreements` 객체 안의 `terms`, `slots[].part`는 `slots` 배열 항목의 `part`입니다.
- 요청의 **필수**가 `O`인 값은 없거나 `null`이면 `COMMON-400`입니다.
- 응답의 **null**이 `O`인 값은 `null`일 수 있습니다. 이때도 키는 빼지 않습니다.
- `Object`는 바로 아래에 안쪽 필드를 적은 객체입니다. 이름이 있는 형식(`ContestCard` 등)은 각 장 앞의 '같이 쓰는 형식'에 있습니다.
- `DateTime`은 Java의 `LocalDateTime`입니다. Enum의 값은 15장에 있습니다.

## 2. 공통 규칙

### 2.1 요청과 응답

- 모든 경로는 `/api/v1`로 시작하고 본문은 JSON(UTF-8)입니다.
- 시각은 `"2027-03-02T09:00:00"` 형식의 한국 시간입니다. 마감 판정은 서버가 요청을 받은 시각으로 합니다.
- 성공 응답은 감싸지 않습니다. 조회·변경은 200, 생성은 201, 본문이 없으면 204, 접수만 하고 나중에 처리하면 202입니다.
- 문자열은 앞뒤 공백을 지우고 저장합니다. 글자 수에는 공백과 줄바꿈이 들어가고 이모지 1개는 1자입니다.
- PATCH는 보낸 값만 바꿉니다. 키가 없거나 `null`이면 그대로 두고, 문자열을 비우려면 빈 문자열을 보냅니다.
- 경로의 `{round}`는 소문자(`mid1`, `mid2`, `final`), `{provider}`도 소문자(`github`, `figma`)입니다. 쿼리와 본문에서는 Enum 코드(`MID1`)를 씁니다.

### 2.2 목록

| 형식 | 요청 | 응답 |
|---|---|---|
| `CursorPage<T>` | `cursor`(첫 요청은 생략), `size` | `items`, `hasNext`, `nextCursor`(마지막이면 null) |
| `OffsetPage<T>` | `page`(0부터), `size` | `items`, `totalCount`, `page`, `size` |

```json
{ "items": [], "hasNext": true, "nextCursor": "eyJpZCI6MTIwfQ" }
```

`nextCursor`는 서버가 만든 값이라 프론트는 해석하지 않고 그대로 돌려보냅니다.

### 2.3 오류

```json
{
  "code": "COMMON-400",
  "message": "입력한 내용을 확인해주세요",
  "fieldErrors": [{ "field": "criteria", "reason": "배점 합계가 100점이어야 해요 (현재 90점)" }]
}
```

아래 오류는 여러 API에서 나올 수 있어 API별 표에 되풀이하지 않습니다. API별 표에 있으면 그 API만의 뜻이 따로 있는 경우입니다.

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `COMMON-400` | 400 | 입력한 내용을 확인해주세요* | 형식·길이·금칙어 위반. `fieldErrors`에 항목별 이유 |
| `COMMON-401` | 401 | 로그인이 필요해요 | 권한이 '모두', '비로그인'이 아닌 API를 로그인 없이 요청 |
| `COMMON-403` | 403 | 이 작업을 할 수 있는 권한이 없어요 | 로그인했지만 권한이 없음 (예: 팀장만 되는 요청을 팀원이 함) |
| `COMMON-404` | 404 | 찾을 수 없어요* | 전용 코드가 없는 자원 |
| `COMMON-409` | 409 | 다른 팀원이 먼저 수정했어요. 최신 내용을 불러온 뒤 다시 저장해주세요 | `version`이 다름 |
| `COMMON-429` | 429 | 요청이 너무 많아요. 잠시 후 다시 시도해주세요 | 한 사용자가 1분에 60회를 넘김 |
| `COMMON-500` | 500 | 일시적인 오류예요. 잠시 후 다시 시도해주세요 | 서버 오류 |

- 문구 끝의 `*`는 기능정의서에 문구가 없어 제안한 것입니다. 실제 응답에는 `*`를 넣지 않습니다.
- 남의 대회 관리 화면과 게시 전 대회는 403이 아니라 `CONTEST-001`(404)로 응답해 대회가 있다는 사실을 숨깁니다. 남의 팀은 `TEAM-001`(404)입니다.
- 문구에 날짜·이름·남은 시간이 들어가는 오류는 서버가 문장을 완성해서 보냅니다.

### 2.4 신청 가능 판정

혼자 신청(APPLY-01), 팀 만들기(TEAM-01), 초대 수락(TEAM-05)은 아래 순서로 검사하고 처음 걸린 오류를 돌려줍니다.

| 순서 | 조건 | 어긋나면 | 상태 | 문구 |
|---|---|---|---|---|
| 1 | 프로필 설정을 마침 | `USER-001` | 403 | 프로필을 먼저 설정해주세요 |
| 2 | 주최자 본인이 아님 | `APPLY-001` | 403 | 내가 연 대회에는 신청할 수 없어요 |
| 3 | 신청 제한 기간이 아님 | `APPLY-002` | 403 | 신청 제한 중이에요 (M월 D일 HH:MM까지) |
| 4 | 모집 중 | `CONTEST-003` | 409 | 모집 기간이 아니에요 |
| 5 | 초대 코드 대회면 코드를 통과함 | `APPLY-003` | 403 | 초대 코드를 먼저 입력해주세요 |
| 6 | 이 대회에 진행 중인 내 신청이 없음 | `APPLY-004` | 409 | 이미 신청한 대회예요 |
| 7 | 초보자 부문이면 경험 수준이 1 또는 2 | `APPLY-005` | 403 | 초보자 부문은 참가 경험 2회 이하만 신청할 수 있어요 |
| 8 | 직접 취소가 2회 미만 | `APPLY-006` | 409 | 이 대회는 더 이상 신청할 수 없어요 |
| 9 | 정원이 남음 | `APPLY-007` | 409 | 정원이 마감되었어요 |

### 2.5 제출 가능 판정

제출물 저장(SUB-02)은 아래 순서로 검사합니다.

| 순서 | 조건 | 어긋나면 | 상태 | 문구 |
|---|---|---|---|---|
| 1 | 포기하지 않음 | `SUB-001` | 403 | 포기한 대회에는 제출할 수 없어요 |
| 2 | 모집 중 또는 진행 중 | `SUB-002` | 409 | 제출 기간이 아니에요 |
| 3 | 회차 마감 전 | `SUB-003` | 409 | 이 회차는 마감되었어요 |

경로에 `teamId`가 있으므로 팀이 없는 사람(미신청, 매칭 대기)은 `TEAM-001`을 받습니다. 기능정의서의 '팀 매칭이 끝난 뒤 제출할 수 있어요', '신청한 대회만 제출할 수 있어요'는 프론트가 CONTEST-03의 `viewer.applicationStatus`를 보고 표시합니다.

### 2.6 여러 패키지에서 쓰는 형식

**UserRecord**: 참가·완주 횟수. 팀을 꾸리는 화면에서만 다른 참가자에게 보임. 참가 0회면 화면에 '첫 참가'

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `participationCount` | `Integer` |  | 참가 횟수 |
| `completedCount` | `Integer` |  | 완주 횟수 |

**Departure**: 진행 중 이탈한 팀원

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `part` | `Part` |  | 이탈한 파트 |
| `count` | `Integer` |  | 그 파트에서 이탈한 인원 |

**FieldMessage**: 항목별 검증 결과

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `field` | `String` |  | 항목 경로. 예: `criteria[0].name` |
| `reason` | `String` |  | 화면에 보여 줄 문장 |

## 3. API 목록

경로 앞의 `/api/v1`은 뺐습니다.

### 인증

| ID | 메서드 | 경로 | 하는 일 | 권한 |
|---|---|---|---|---|
| AUTH-01 | POST | `/auth/login` | 로그인 | 비로그인 |
| AUTH-02 | POST | `/auth/logout` | 로그아웃 (요청한 기기만) | 로그인 |
| AUTH-03 | GET | `/auth/me` | 현재 로그인 사용자·프로필 설정 여부 | 로그인 |
| AUTH-04 | POST | `/auth/email-verifications` | 회원가입 인증 코드 발송 | 비로그인 |
| AUTH-05 | POST | `/auth/email-verifications/confirm` | 인증 코드 확인 | 비로그인 |
| AUTH-06 | POST | `/auth/signup` | 가입 요청 (계정 생성 + 자동 로그인) | 비로그인 |
| AUTH-07 | POST | `/auth/password-reset` | 비밀번호 재설정 메일 요청 | 비로그인 |
| AUTH-08 | GET | `/auth/password-reset/{token}` | 재설정 링크 유효성 확인 | 비로그인 |
| AUTH-09 | POST | `/auth/password-reset/{token}` | 새 비밀번호 설정 | 비로그인 |

### 사용자

| ID | 메서드 | 경로 | 하는 일 | 권한 |
|---|---|---|---|---|
| USER-01 | GET | `/users/nickname-availability` | 닉네임 사용 가능 확인 | 로그인 |
| USER-02 | POST | `/users/me/profile` | 첫 프로필 저장 | 로그인 |
| USER-03 | GET | `/users/me` | 내 프로필·계정 정보 | 로그인 |
| USER-04 | PATCH | `/users/me/profile` | 프로필 수정 | 로그인 |
| USER-05 | PATCH | `/users/me/password` | 비밀번호 변경 | 로그인 |
| USER-06 | PATCH | `/users/me/marketing-consent` | 대회 소식 이메일 수신 동의 변경 | 로그인 |
| USER-07 | DELETE | `/users/me` | 회원 탈퇴 | 로그인 |
| USER-08 | GET | `/users/me/records` | 참가·완주 기록, 신청·게시 제한 상태 | 로그인 |
| USER-09 | GET | `/users/search` | 초대할 사용자 닉네임 검색 | 팀장 |
| USER-10 | GET | `/users/me/host-profile` | 주최자 정보 조회 | 로그인 |
| USER-11 | PUT | `/users/me/host-profile` | 주최자 정보 저장·수정 | 로그인(프로필 완료) |

### 대회

| ID | 메서드 | 경로 | 하는 일 | 권한 |
|---|---|---|---|---|
| CONTEST-01 | GET | `/home` | 홈 상단 데이터 | 모두 |
| CONTEST-02 | GET | `/contests` | 대회 목록 (검색·필터·정렬) | 모두 |
| CONTEST-03 | GET | `/contests/{contestId}` | 대회 상세 (헤더 + 탭 3개 + 신청 박스 판정 값) | 모두 |
| CONTEST-04 | POST | `/contests/{contestId}/bookmark` | 찜 토글 | 로그인 |
| CONTEST-05 | GET | `/users/me/bookmarks` | 찜한 대회 목록 | 로그인 |
| CONTEST-06 | POST | `/contests/{contestId}/invite-code/verify` | 초대 코드 확인 | 로그인 |
| CONTEST-07 | GET | `/meta/options` | 선택지 목록 (파트·부문·주제 분야·결과물 형태 등) | 모두 |
| CONTEST-08 | GET | `/contest-templates` | 템플릿 목록·기본값 | 로그인 |
| CONTEST-09 | POST | `/contests` | 대회 만들기 (준비 중 상태로 생성) | 프로필 완료 사용자 |
| CONTEST-10 | PUT | `/contests/{contestId}/draft` | 작성 중 대회 저장 | 주최자 |
| CONTEST-11 | DELETE | `/contests/{contestId}` | 작성 중 대회 삭제 | 주최자 |
| CONTEST-12 | GET | `/contests/{contestId}/preview` | 게시 전 미리보기 | 주최자 |
| CONTEST-13 | POST | `/contests/{contestId}/publish` | 대회 게시 | 주최자 |
| CONTEST-14 | GET | `/users/me/hosted-contests` | 내가 연 대회 목록 | 로그인 |
| CONTEST-15 | GET | `/contests/{contestId}/manage` | 대회 운영 개요·처리 상황·홍보 정보 | 주최자 |
| CONTEST-16 | PATCH | `/contests/{contestId}` | 게시 후 대회 수정 | 주최자 |
| CONTEST-17 | POST | `/contests/{contestId}/cancel` | 대회 취소 | 주최자 |
| CONTEST-18 | POST | `/contests/{contestId}/notices` | 공지 작성 (신청자 알림) | 주최자 |

### 참가 신청

| ID | 메서드 | 경로 | 하는 일 | 권한 |
|---|---|---|---|---|
| APPLY-01 | POST | `/contests/{contestId}/applications` | 혼자 신청 (매칭 대기) | 프로필 완료 사용자 |
| APPLY-02 | GET | `/contests/{contestId}/my-application` | 내 신청 내역·팀 정보 | 신청자 |
| APPLY-03 | PATCH | `/contests/{contestId}/my-application` | 참가 파트 변경 | 신청자 |
| APPLY-04 | DELETE | `/contests/{contestId}/my-application` | 신청 취소 (팀장이면 팀 해체) | 신청자 |
| APPLY-05 | POST | `/contests/{contestId}/my-application/withdraw` | 중도 포기 | 팀원 |
| APPLY-06 | GET | `/users/me/participations` | 참여 내역 + 대회별 다음 할 일 | 로그인 |
| APPLY-07 | GET | `/contests/{contestId}/manage/applicants` | 신청자 표 | 주최자 |

### 팀

| ID | 메서드 | 경로 | 하는 일 | 권한 |
|---|---|---|---|---|
| TEAM-01 | POST | `/contests/{contestId}/teams` | 팀 만들기 (팀으로 신청) | 프로필 완료 사용자 |
| TEAM-02 | POST | `/teams/{teamId}/invitations` | 지인 초대 보내기 | 팀장 |
| TEAM-03 | DELETE | `/teams/{teamId}/invitations/{invitationId}` | 초대 취소 | 팀장 |
| TEAM-04 | GET | `/users/me/invitations` | 받은 초대 목록 | 로그인 |
| TEAM-05 | POST | `/invitations/{invitationId}/accept` | 초대 수락 | 초대받은 사람 |
| TEAM-06 | POST | `/invitations/{invitationId}/decline` | 초대 거절 | 초대받은 사람 |
| TEAM-07 | PUT | `/teams/{teamId}/matching-slots` | 부족한 파트 매칭 자리 설정 | 팀장 |
| TEAM-08 | PATCH | `/teams/{teamId}` | 팀 이름·연락 링크 수정 | 팀장 |
| TEAM-09 | DELETE | `/teams/{teamId}/members/me` | 팀 나가기 | 팀원(팀장 제외) |
| TEAM-10 | DELETE | `/teams/{teamId}/members/{userId}` | 팀원 내보내기 | 팀장 |
| TEAM-11 | POST | `/teams/{teamId}/forfeit` | 팀 포기 | 팀장 |
| TEAM-12 | GET | `/contests/{contestId}/manage/teams` | 팀 현황 | 주최자 |
| TEAM-13 | POST | `/admin/contests/{contestId}/matching/rerun` | 팀 매칭 다시 실행 | 운영자 |

### 제출

| ID | 메서드 | 경로 | 하는 일 | 권한 |
|---|---|---|---|---|
| SUB-01 | GET | `/teams/{teamId}/submissions` | 회차별 제출 내역 | 팀원 |
| SUB-02 | PUT | `/teams/{teamId}/submissions/{round}` | 제출물 저장·수정 (round = mid1/mid2/final) | 팀원 |
| SUB-03 | POST | `/link-checks` | 링크 확인 (서비스 링크 응답 코드, AI 읽기 가능 여부) | 팀원 |
| SUB-04 | GET | `/teams/{teamId}/submissions/{round}/history` | 제출물 수정 기록 | 팀원 |
| SUB-05 | GET | `/contests/{contestId}/manage/submissions` | 제출 현황 | 주최자 |

### 피드백

| ID | 메서드 | 경로 | 하는 일 | 권한 |
|---|---|---|---|---|
| FEEDBACK-01 | GET | `/teams/{teamId}/feedbacks/{round}` | 중간 피드백 조회 | 팀원 |
| FEEDBACK-02 | GET | `/teams/{teamId}/report` | 최종 리포트 조회 | 팀원(결과 발표 후), 주최자(검토용) |
| FEEDBACK-03 | POST | `/contests/{contestId}/rating` | 만족도 별점 입력 | 팀원(결과 발표 후) |

### 심사·수상

| ID | 메서드 | 경로 | 하는 일 | 권한 |
|---|---|---|---|---|
| JUDGE-01 | GET | `/contests/{contestId}/judging/teams` | 심사 목록 | 주최자(심사 중) |
| JUDGE-02 | GET | `/contests/{contestId}/judging/teams/{teamId}` | 심사 화면 (제출물·이탈 기록) | 주최자 |
| JUDGE-03 | PUT | `/contests/{contestId}/judging/teams/{teamId}/score` | 심사 점수·메모 저장 | 주최자 |
| JUDGE-04 | POST | `/contests/{contestId}/judging/teams/{teamId}/report-review` | 최종 리포트 검토 완료 표시 | 주최자 |
| JUDGE-05 | GET | `/contests/{contestId}/awards` | 수상 항목·팀 조회 | 주최자 |
| JUDGE-06 | PUT | `/contests/{contestId}/awards` | 수상 임시 저장 | 주최자 |
| JUDGE-07 | POST | `/contests/{contestId}/awards/confirm` | 수상 확정 | 주최자 |

### 외부 연동 (확장)

| ID | 메서드 | 경로 | 하는 일 | 권한 |
|---|---|---|---|---|
| INTEG-01 | GET | `/users/me/account-links` | 내 연동 계정 목록 | 로그인 |
| INTEG-02 | GET | `/integrations/{provider}/authorize` | 계정 연동 시작 (OAuth 인가 페이지로 이동) | 로그인 |
| INTEG-03 | GET | `/integrations/{provider}/callback` | OAuth 콜백 (계정 연결) | 로그인 |
| INTEG-04 | DELETE | `/users/me/account-links/{provider}` | 계정 연동 해제 | 로그인 |
| INTEG-05 | GET | `/teams/{teamId}/repositories` | 팀 저장소 연동 상태 | 팀원, 주최자 |
| INTEG-06 | POST | `/teams/{teamId}/repositories` | 저장소 연동 등록 (App 설치 후 저장소 선택) | 팀장 |
| INTEG-07 | POST | `/webhooks/github` | GitHub App 웹훅 수신 (push, installation) | GitHub 서명 검증 |

### 산출물 분석 (확장)

| ID | 메서드 | 경로 | 하는 일 | 권한 |
|---|---|---|---|---|
| ANALYSIS-01 | GET | `/teams/{teamId}/contributions` | 팀원별 참여 기록 | 팀원, 주최자 |
| ANALYSIS-02 | GET | `/teams/{teamId}/metrics` | 산출물 규칙 지표 | 팀원, 주최자 |
| ANALYSIS-03 | GET | `/contests/{contestId}/manage/contributions` | 대회 전체 참여 기록 | 주최자 |
| ANALYSIS-04 | POST | `/admin/teams/{teamId}/snapshots/{round}/recapture` | 스냅샷 다시 수집 | 운영자 |

### AI 채점 (확장)

| ID | 메서드 | 경로 | 하는 일 | 권한 |
|---|---|---|---|---|
| SCORE-01 | GET | `/rubric-templates` | 기본 루브릭 목록 | 로그인 |
| SCORE-02 | POST | `/contests/{contestId}/rubric/draft` | 루브릭 초안 생성 (템플릿 + AI) | 주최자 |
| SCORE-03 | GET | `/contests/{contestId}/rubric` | 루브릭 조회 | 주최자(초안), 모두(확정 후) |
| SCORE-04 | PUT | `/contests/{contestId}/rubric` | 루브릭 수정 | 주최자 |
| SCORE-05 | POST | `/contests/{contestId}/rubric/confirm` | 루브릭 확정 | 주최자 |
| SCORE-06 | GET | `/contests/{contestId}/scores` | AI 채점 결과 목록 | 주최자 |
| SCORE-07 | GET | `/contests/{contestId}/scores/teams/{teamId}` | 팀 채점 상세 | 주최자 |
| SCORE-08 | POST | `/score-items/{scoreItemId}/review` | 채점 검토 (확인·조정) | 주최자 |
| SCORE-09 | GET | `/teams/{teamId}/score` | 우리 팀 채점 결과 | 팀원 (결과 발표 후, 공개 범위 = 참가자) |
| SCORE-10 | GET | `/admin/scoring/calibration` | 채점 보정 지표 | 운영자 |

## 4. 인증

### AUTH-01 로그인

`POST /api/v1/auth/login`

권한: 비로그인 · MVP · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `email` | `String` | O | 최대 64자. 앞뒤 공백을 지우고 소문자로 바꿔 비교 |
| 본문 | `password` | `String` | O | 가입 규칙은 다시 확인하지 않음 |
| 본문 | `keepLoggedIn` | `Boolean` |  | 기본값 false. true면 마지막 접속부터 30일 유지, false면 브라우저를 닫을 때 만료 |

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `userId` | `Long` |  | 로그인한 사용자 |
| `profileCompleted` | `Boolean` |  | false면 프로필 설정 화면으로 이동 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `AUTH-001` | 401 | 이메일 또는 비밀번호가 맞지 않아요 | 계정이 없거나 비밀번호가 틀림 (어느 쪽인지 구분하지 않음) |
| `AUTH-002` | 429 | 로그인 시도가 너무 많아요. 10분 후 다시 시도해주세요 | 5회 연속 실패 후 10분 동안. 이때는 비밀번호가 맞아도 거부 |

- 서버 오류로 실패한 요청은 실패 횟수에 넣지 않습니다. 성공하면 실패 횟수를 0으로 되돌립니다.
- 로그인 상태를 쿠키로 줄지 토큰으로 줄지는 정하지 않았습니다(Q1).

### AUTH-02 로그아웃 (요청한 기기만)

`POST /api/v1/auth/logout`

권한: 로그인 · MVP · 성공 204

### AUTH-03 현재 로그인 사용자·프로필 설정 여부

`GET /api/v1/auth/me`

권한: 로그인 · MVP · 성공 200

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `userId` | `Long` |  | 사용자 |
| `email` | `String` |  | 가입 이메일 |
| `nickname` | `String` | O | 프로필 설정 전이면 null |
| `profileCompleted` | `Boolean` |  | 프로필 설정 완료 여부 |

- 화면에 들어올 때 로그인과 프로필 설정 여부를 판정하는 데 씁니다.

### AUTH-04 회원가입 인증 코드 발송

`POST /api/v1/auth/email-verifications`

권한: 비로그인 · MVP · 성공 201

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `email` | `String` | O | 최대 64자 |

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `expiresAt` | `DateTime` |  | 코드 만료 시각 (발급 + 5분) |
| `resendAvailableAt` | `DateTime` |  | 다시 보낼 수 있는 시각 (발송 + 60초) |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `AUTH-003` | 409 | 이미 가입된 이메일이에요 | 이미 가입된 이메일 |
| `AUTH-004` | 409 | 탈퇴 후 30일이 지나야 다시 가입할 수 있어요 | 탈퇴한 지 30일이 지나지 않음 |
| `AUTH-005` | 429 | 60초 후에 다시 보낼 수 있어요* | 직전 발송 후 60초가 지나지 않음 |
| `AUTH-006` | 429 | 오늘은 더 보낼 수 없어요. 내일 다시 시도해주세요 | 하루 5회를 넘음 |
| `AUTH-007` | 503 | 메일을 보내지 못했어요. 잠시 후 다시 시도해주세요 | 메일 서비스 오류 |

- 다시 보내면 이전 코드는 바로 무효가 됩니다. 메일 서비스 오류로 보내지 못한 건은 발송 횟수에 넣지 않습니다.

### AUTH-05 인증 코드 확인

`POST /api/v1/auth/email-verifications/confirm`

권한: 비로그인 · MVP · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `email` | `String` | O | 코드를 받은 이메일 |
| 본문 | `code` | `String` | O | 숫자 6자리 |

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `verifiedExpiresAt` | `DateTime` |  | 인증 완료가 유효한 시각 (인증 + 30분) |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `AUTH-008` | 429 | 인증 시도 횟수를 넘었어요. 코드를 다시 받아주세요 | 이 코드를 5회 틀림 |
| `AUTH-009` | 400 | 인증 코드가 맞지 않아요 | 가장 최근 코드와 다름 (틀린 횟수 +1) |
| `AUTH-010` | 400 | 인증 시간이 지났어요. 코드를 다시 받아주세요 | 발급 후 5분이 지남 |

### AUTH-06 가입 요청 (계정 생성 + 자동 로그인)

`POST /api/v1/auth/signup`

권한: 비로그인 · MVP · 성공 201

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `email` | `String` | O | 인증을 마친 이메일 |
| 본문 | `password` | `String` | O | 8~20자, 영문·숫자·특수문자 각 1자 이상, 공백 불가. 특수문자는 `! @ # $ % ^ & * ( ) - _ = +` |
| 본문 | `agreements` | `Object` | O | 약관 동의 |
| 본문 | `agreements.terms` | `Boolean` | O | 서비스 이용약관 (필수 동의) |
| 본문 | `agreements.privacy` | `Boolean` | O | 개인정보 수집·이용 (필수 동의) |
| 본문 | `agreements.age14` | `Boolean` | O | 만 14세 이상 (필수 동의) |
| 본문 | `agreements.marketing` | `Boolean` | O | 대회 소식·이벤트 이메일 (선택 동의) |

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `userId` | `Long` |  | 만든 계정 |
| `profileCompleted` | `Boolean` |  | 항상 false |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `AUTH-011` | 400 | 인증이 만료되었어요. 이메일 인증을 다시 해주세요 | 인증 완료 기록이 없거나 30분이 지남 |
| `AUTH-003` | 409 | 이미 가입된 이메일이에요 | 그 사이 같은 이메일로 가입됨 |
| `AUTH-012` | 400 | 필수 약관에 모두 동의해주세요* | 필수 약관 3개 중 하나라도 false |

- 같은 이메일로 동시에 가입하면 먼저 처리된 1건만 만들고 나머지는 `AUTH-003`입니다.
- 가입하면 바로 로그인됩니다(로그인 유지 = false).

### AUTH-07 비밀번호 재설정 메일 요청

`POST /api/v1/auth/password-reset`

권한: 비로그인 · MVP · 성공 204

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `email` | `String` | O | 최대 64자 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `AUTH-005` | 429 | 60초 후에 다시 보낼 수 있어요* | 직전 발송 후 60초가 지나지 않음 |
| `AUTH-006` | 429 | 오늘은 더 보낼 수 없어요. 내일 다시 시도해주세요 | 하루 5회를 넘음 |

- 새 링크를 보내면 이전 링크는 바로 무효가 됩니다.
- 가입되지 않았거나 탈퇴한 이메일도 똑같이 204로 응답하고 메일은 보내지 않습니다. 횟수 제한도 똑같이 적용해야 가입 여부가 드러나지 않습니다.

### AUTH-08 재설정 링크 유효성 확인

`GET /api/v1/auth/password-reset/{token}`

권한: 비로그인 · MVP · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 경로 | `token` | `String` | O | 메일 링크의 토큰 |

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `valid` | `Boolean` |  | 쓸 수 있는 링크인지 |
| `expiresAt` | `DateTime` | O | 만료 시각 (발급 + 30분). 없는 토큰이면 null |

- 만료되었거나 이미 쓴 링크도 오류가 아니라 `valid: false`로 응답합니다.

### AUTH-09 새 비밀번호 설정

`POST /api/v1/auth/password-reset/{token}`

권한: 비로그인 · MVP · 성공 204

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 경로 | `token` | `String` | O | 메일 링크의 토큰 |
| 본문 | `newPassword` | `String` | O | 규칙은 AUTH-06의 `password`와 같음 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `AUTH-013` | 400 | 링크가 만료되었어요. 다시 요청해주세요 | 링크가 만료되었거나 이미 사용함 |

- 로그인 실패 횟수와 잠금을 초기화하고 모든 기기에서 로그아웃합니다.

## 5. 사용자

이 장에서 같이 쓰는 형식을 먼저 적고, 그다음 API를 적었습니다.

### Profile

내 프로필.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `nickname` | `String` | O | 닉네임 |
| `experienceLevel` | `Integer` | O | 1 처음이에요 / 2 조금 해봤어요 / 3 익숙해요 |
| `interestPart` | `Part` | O | 관심 파트 |
| `bio` | `String` | O | 한 줄 소개 |
| `profileCompleted` | `Boolean` |  | 프로필 설정 완료 여부 |

### HostProfile

주최자가 쓴 정보.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `hostType` | `HostType` |  | 개인 / 단체 |
| `orgName` | `String` | O | 단체명. 개인이면 null (닉네임으로 표시) |
| `intro` | `String` | O | 한 줄 소개 |
| `link` | `String` | O | 외부 링크 |

### HostMetrics

서버가 계산하는 주최자 지표.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `hostedContestCount` | `Integer` |  | 게시한 대회 수 (준비 중 제외) |
| `totalParticipantCount` | `Integer` |  | 누적 참가자 수 (취소된 대회 제외) |
| `resultAnnounceRate` | `Integer` | O | 결과 발표 완료율(%). 결과 발표 일시가 지난 대회가 없으면 null |
| `averageRating` | `BigDecimal` | O | 리포트 평균 별점, 소수 첫째 자리. 응답 5개 미만이면 null |

### Restriction

이용 제한.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `endsAt` | `DateTime` |  | 제한이 끝나는 일시 |
| `causeContestId` | `Long` |  | 원인이 된 대회 |
| `causeContestName` | `String` |  | 원인이 된 대회 이름 |

### USER-01 닉네임 사용 가능 확인

`GET /api/v1/users/nickname-availability`

권한: 로그인 · MVP · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 쿼리 | `nickname` | `String` | O | 확인할 닉네임 |

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `available` | `Boolean` |  | 사용할 수 있는지 |
| `reason` | `String` | O | 쓸 수 없는 이유 문장. 쓸 수 있으면 null |

- 프론트는 입력을 멈추고 0.5초 뒤에 1번만 요청합니다.
- 형식 오류, 금칙어, 중복 모두 200과 `available: false`로 응답합니다. 본인의 현재 닉네임은 중복으로 보지 않습니다.

### USER-02 첫 프로필 저장

`POST /api/v1/users/me/profile`

권한: 로그인 · MVP · 성공 201

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `nickname` | `String` | O | 2~12자, 한글·영문·숫자만 |
| 본문 | `experienceLevel` | `Integer` | O | 1~3 |
| 본문 | `interestPart` | `Part` |  | 관심 파트 |
| 본문 | `bio` | `String` |  | 최대 50자 |

응답 본문은 `Profile`입니다.

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `USER-002` | 400 | 사용할 수 없는 닉네임이에요 | 금칙어가 들어 있음 |
| `USER-003` | 409 | 이미 사용 중인 닉네임이에요 | 다른 사용자와 같음 (영문 대소문자 구분 없음) |
| `USER-005` | 409 | 이미 프로필을 설정했어요* | 이미 프로필을 설정한 계정 |

- 저장하면 `profileCompleted`가 true가 됩니다. 같은 닉네임을 동시에 저장하면 먼저 처리된 1건만 저장합니다.

### USER-03 내 프로필·계정 정보

`GET /api/v1/users/me`

권한: 로그인 · MVP · 성공 200

응답 본문은 `Profile`입니다. 아래 항목이 더 있습니다.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `email` | `String` |  | 가입 이메일 (변경 불가) |
| `marketingAgreed` | `Boolean` |  | 대회 소식 이메일 수신 동의 |
| `nicknameChangeableAt` | `DateTime` | O | 닉네임을 바꿀 수 있는 시각. 지금 바꿀 수 있으면 null |

### USER-04 프로필 수정

`PATCH /api/v1/users/me/profile`

권한: 로그인 · MVP · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `nickname` | `String` |  | 2~12자, 한글·영문·숫자만 |
| 본문 | `experienceLevel` | `Integer` |  | 1~3 |
| 본문 | `interestPart` | `Part` |  | 관심 파트 |
| 본문 | `bio` | `String` |  | 최대 50자. 빈 문자열이면 비움 |

응답 본문은 `Profile`입니다.

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `USER-002` | 400 | 사용할 수 없는 닉네임이에요 | 금칙어가 들어 있음 |
| `USER-003` | 409 | 이미 사용 중인 닉네임이에요 | 다른 사용자와 같음 |
| `USER-004` | 409 | M월 D일부터 바꿀 수 있어요 | 마지막 변경 후 30일이 지나지 않음 |

- 경험 수준을 바꿔도 이미 신청한 대회는 다시 판정하지 않습니다.

### USER-05 비밀번호 변경

`PATCH /api/v1/users/me/password`

권한: 로그인 · MVP · 성공 204

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `currentPassword` | `String` | O | 지금 비밀번호 |
| 본문 | `newPassword` | `String` | O | 규칙은 AUTH-06의 `password`와 같음 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `USER-006` | 400 | 현재 비밀번호가 맞지 않아요 | 지금 비밀번호가 다름 |

- 지금 쓰는 기기의 로그인은 유지합니다.

### USER-06 대회 소식 이메일 수신 동의 변경

`PATCH /api/v1/users/me/marketing-consent`

권한: 로그인 · MVP · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `agreed` | `Boolean` | O | 수신 동의 여부 |

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `agreed` | `Boolean` |  | 저장된 값 |
| `agreedAt` | `DateTime` |  | 바꾼 시각 |

- 서비스 이용에 필요한 알림 메일은 이 값과 관계없이 보냅니다.

### USER-07 회원 탈퇴

`DELETE /api/v1/users/me`

권한: 로그인 · MVP · 성공 204

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `password` | `String` | O | 지금 비밀번호 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `USER-007` | 409 | 참가 중인 대회가 끝난 뒤 탈퇴할 수 있어요 | 결과 발표 전인 참가 대회가 있음 (메시지에 대회 이름 포함) |
| `USER-008` | 409 | 운영 중인 대회가 끝난 뒤 탈퇴할 수 있어요 | 게시 후 끝나지 않은 내 대회가 있음 (메시지에 대회 이름 포함) |
| `USER-006` | 400 | 현재 비밀번호가 맞지 않아요 | 비밀번호가 다름 |

- 모든 기기에서 로그아웃합니다.
- 위 순서대로 검사합니다. 작성 중인 대회, 찜, 주최자 정보는 삭제하고 지난 대회 기록은 '탈퇴한 사용자'로 남깁니다.

### USER-08 참가·완주 기록, 신청·게시 제한 상태

`GET /api/v1/users/me/records`

권한: 로그인 · MVP · 성공 200

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `participationCount` | `Integer` |  | 참가 횟수 |
| `completedCount` | `Integer` |  | 완주 횟수 |
| `notCompletedCount` | `Integer` |  | 미완주 횟수 |
| `applyRestriction` | `Restriction` | O | 참가 신청 제한. 제한 중이 아니면 null |
| `publishRestriction` | `Restriction` | O | 대회 게시 제한. 제한 중이 아니면 null |

- 본인만 볼 수 있습니다.

### USER-09 초대할 사용자 닉네임 검색

`GET /api/v1/users/search`

권한: 팀장 · MVP · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 쿼리 | `q` | `String` | O | 닉네임에 들어 있는 글자, 1~12자 |
| 쿼리 | `contestId` | `Long` | O | 초대할 대회. 요청한 사람이 이 대회의 팀장인지 확인 |

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `items` | `Object[]` |  | 최대 10명 |
| `items[].userId` | `Long` |  | 사용자 |
| `items[].nickname` | `String` |  | 닉네임 |
| `items[].bio` | `String` | O | 한 줄 소개 |
| `items[].record` | `UserRecord` |  | 참가·완주 횟수 |

### USER-10 주최자 정보 조회

`GET /api/v1/users/me/host-profile`

권한: 로그인 · MVP · 성공 200

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `hostProfile` | `HostProfile` | O | 입력한 적이 없으면 null |
| `metrics` | `HostMetrics` |  | 자동 지표 |

- `hostProfile`이 null이면 첫 개설 때 입력 화면을 보여 줍니다.

### USER-11 주최자 정보 저장·수정

`PUT /api/v1/users/me/host-profile`

권한: 로그인(프로필 완료) · MVP · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `hostType` | `HostType` | O | 개인 / 단체 |
| 본문 | `orgName` | `String` |  | 1~30자. 단체면 필수, 개인이면 보내지 않음 |
| 본문 | `intro` | `String` |  | 최대 100자 |
| 본문 | `link` | `String` |  | http(s)로 시작, 최대 500자 |

응답 본문은 `HostProfile`입니다.

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `USER-001` | 403 | 프로필을 먼저 설정해주세요 | 프로필을 설정하지 않음 |

- 저장하면 내가 연 모든 대회의 주최자 정보에 바로 반영됩니다. 단체명과 소개에 금칙어가 있으면 `COMMON-400`입니다.

## 6. 대회

이 장에서 같이 쓰는 형식을 먼저 적고, 그다음 API를 적었습니다.

### ContestCard

대회 목록 카드. 대회 상세에도 같은 항목이 들어감.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `contestId` | `Long` |  | 대회 |
| `name` | `String` |  | 대회 이름 |
| `topic` | `String` |  | 대회 주제 한 줄 |
| `topicCategory` | `TopicCategory` |  | 주제 분야 |
| `division` | `Division` |  | 부문 |
| `outputType` | `OutputType` |  | 결과물 형태 |
| `status` | `ContestStatus` |  | 대회 상태 |
| `hostNickname` | `String` |  | 주최자 닉네임 |
| `parts` | `Part[]` |  | 참가 파트 |
| `teamMinSize` | `Integer` |  | 팀 최소 인원 |
| `teamMaxSize` | `Integer` |  | 팀 최대 인원 |
| `recruitStartAt` | `DateTime` |  | 모집 시작 |
| `recruitEndAt` | `DateTime` |  | 모집 마감 (= 대회 시작) |
| `midCheckCount` | `Integer` |  | 중간 점검 횟수 (0~2) |
| `midCheck1EndAt` | `DateTime` | O | 중간 점검 1 마감 |
| `midCheck2EndAt` | `DateTime` | O | 중간 점검 2 마감 |
| `submitEndAt` | `DateTime` |  | 제출 마감 |
| `resultAnnounceAt` | `DateTime` |  | 결과 발표 |
| `applicantCount` | `Integer` |  | 신청 인원 (매칭 대기 포함) |
| `maxParticipants` | `Integer` |  | 최대 참가 인원 |
| `full` | `Boolean` |  | 정원 마감 여부 |
| `applied` | `Boolean` | O | 내가 신청했는지. 비로그인이면 null |
| `hosted` | `Boolean` | O | 내가 연 대회인지. 비로그인이면 null |
| `bookmarked` | `Boolean` | O | 내가 찜했는지. 비로그인이면 null |

### PartRecruit

파트별 모집 현황.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `part` | `Part` |  | 파트 |
| `recruitCount` | `Integer` | O | 모집 인원. 주최자가 정하지 않았으면 null (참고용, 넘어도 신청 가능) |
| `applicantCount` | `Integer` |  | 신청 인원 |

### Criterion

평가 기준.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `criterionId` | `Long` |  | 평가 기준 |
| `name` | `String` |  | 이름 |
| `description` | `String` |  | 설명 |
| `maxScore` | `Integer` |  | 배점. 대회 합계 100 |
| `sortOrder` | `Integer` |  | 순서 |

### ContestDetail

대회 상세. ContestCard의 모든 항목에 아래 항목이 더 있음.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `intro` | `String` | O | 대회 소개 |
| `submissionNotice` | `String` | O | 제출 시 유의사항 (MVP 후순위) |
| `visibility` | `Visibility` |  | 공개 범위 |
| `lastEditedAt` | `DateTime` | O | 게시 후 마지막 수정 시각. 수정한 적 없으면 null |
| `cancelReason` | `String` | O | 취소 사유. 취소된 대회만 |
| `canceledAt` | `DateTime` | O | 취소 시각. 취소된 대회만 |
| `host` | `Object` |  | 주최자 |
| `host.hostProfile` | `HostProfile` | O | 주최자가 쓴 정보 |
| `host.metrics` | `HostMetrics` |  | 자동 지표 |
| `partRecruits` | `PartRecruit[]` |  | 파트별 모집 현황 |
| `criteria` | `Criterion[]` |  | 평가 기준 (주최자가 정한 순서) |
| `latestNotice` | `Notice` | O | 가장 최근 공지. 없으면 null (MVP 후순위) |
| `result` | `Object` | O | 결과. 종료된 대회만 |
| `result.resultType` | `AwardResultType` |  | 수상 / 수상 없음 / 주최자 미확정 |
| `result.awards` | `Object[]` |  | 수상 목록 (주최자가 정한 순서) |
| `result.awards[].name` | `String` |  | 수상명 |
| `result.awards[].teams` | `Object[]` |  | 수상 팀 |
| `result.awards[].teams[].teamId` | `Long` |  | 팀 |
| `result.awards[].teams[].name` | `String` |  | 팀 이름 |
| `viewer` | `Object` | O | 신청 박스 판정 값. 비로그인이면 null |
| `viewer.applicationStatus` | `ApplicationStatus` | O | 내 신청 상태. 신청한 적 없으면 null |
| `viewer.teamId` | `Long` | O | 내 팀 |
| `viewer.submissions` | `Object[]` |  | 회차별 우리 팀 제출 상태 |
| `viewer.submissions[].round` | `Round` |  | 회차 |
| `viewer.submissions[].status` | `SubmissionStatus` |  | 제출 상태 |
| `viewer.finalSubmittedAt` | `DateTime` | O | 최종 제출 시각 |
| `viewer.inviteCodePassed` | `Boolean` |  | 초대 코드를 통과했는지 |
| `viewer.divisionEligible` | `Boolean` |  | 초보자 부문에 신청할 수 있는지 |
| `viewer.profileCompleted` | `Boolean` |  | 프로필 설정 완료 여부 |
| `viewer.applyRestrictedUntil` | `DateTime` | O | 신청 제한이 끝나는 일시. 제한이 없으면 null |
| `viewer.reapplyBlocked` | `Boolean` |  | 재신청 불가 여부 |

### Notice

공지.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `noticeId` | `Long` |  | 공지 |
| `content` | `String` |  | 내용 |
| `createdAt` | `DateTime` |  | 작성 시각 |

### ContestForm

대회 개설 폼. 작성 중에는 모두 비워 둘 수 있고, '게시 필수' 항목은 게시할 때 확인함.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `name` | `String` |  | 게시 필수. 1~50자 |
| `topic` | `String` |  | 게시 필수. 1~50자 |
| `topicCategory` | `TopicCategory` |  | 게시 필수 |
| `outputType` | `OutputType` |  | 게시 필수 |
| `intro` | `String` |  | 최대 1,000자, 줄바꿈 포함 |
| `submissionNotice` | `String` |  | 최대 500자 (MVP 후순위) |
| `startOnPublish` | `Boolean` |  | 게시하면 바로 모집 시작. 기본값 false |
| `recruitStartAt` | `DateTime` |  | 게시 필수 (`startOnPublish`가 true면 보내지 않음). 10분 단위 |
| `recruitEndAt` | `DateTime` |  | 게시 필수. 10분 단위, 모집 시작 + 24시간 이후 |
| `midCheckCount` | `Integer` |  | 0~2. 기본값 0 |
| `midCheck1EndAt` | `DateTime` |  | 횟수가 1 이상이면 게시 필수. 10분 단위 |
| `midCheck2EndAt` | `DateTime` |  | 횟수가 2이면 게시 필수. 10분 단위 |
| `submitEndAt` | `DateTime` |  | 게시 필수. 10분 단위 |
| `resultAnnounceAt` | `DateTime` |  | 게시 필수. 10분 단위, 제출 마감 + 24시간 이후 |
| `division` | `Division` |  | 게시 필수 |
| `parts` | `Object[]` |  | 게시 필수. 모집 파트 1개 이상 |
| `parts[].part` | `Part` |  | 파트. 중복 불가 |
| `parts[].recruitCount` | `Integer` |  | 파트별 모집 인원, 1명 이상. 합계는 최대 참가 인원 이하 |
| `maxParticipants` | `Integer` |  | 게시 필수. 2~20명 |
| `teamMaxSize` | `Integer` |  | 게시 필수. 2~5명 |
| `teamMinSize` | `Integer` |  | 1명 ~ 팀 최대 인원. 기본값 2 |
| `criteria` | `Object[]` |  | 게시 필수. 3~7개, 배열 순서가 표시 순서 |
| `criteria[].name` | `String` |  | 1~20자. 대회 안에서 중복 불가 |
| `criteria[].description` | `String` |  | 1~200자 |
| `criteria[].maxScore` | `Integer` |  | 1~100. 합계 100 |
| `visibility` | `Visibility` |  | 게시 필수 |
| `aiScoringEnabled` | `Boolean` |  | 확장. AI 채점 사용 여부. 기본값 false |
| `scoreVisibility` | `ScoreVisibility` |  | 확장. 기본값 `HOST_ONLY` |

### CONTEST-01 홈 상단 데이터

`GET /api/v1/home`

권한: 모두 · MVP · 성공 200

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `myContests` | `Object[]` | O | 내가 참여 중인 대회. 제출 마감이 빠른 순, 최대 3개. 비로그인이면 null |
| `myContests[].contestId` | `Long` |  | 대회 |
| `myContests[].name` | `String` |  | 대회 이름 |
| `myContests[].submitEndAt` | `DateTime` |  | 제출 마감 |
| `myContests[].applicationStatus` | `ApplicationStatus` |  | `WAITING_MATCH` 또는 `IN_TEAM` |
| `myContests[].finalSubmissionStatus` | `SubmissionStatus` | O | 최종 제출 상태. 매칭 대기면 null |
| `myContestCount` | `Integer` | O | 참여 중인 대회 전체 개수. 비로그인이면 null |
| `closingSoon` | `ContestCard[]` |  | 모집 마감까지 3일 이하이고 정원이 남은 전체 공개 대회. 마감이 빠른 순, 최대 4개 |

### CONTEST-02 대회 목록 (검색·필터·정렬)

`GET /api/v1/contests`

권한: 모두 · MVP · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 쿼리 | `q` | `String` |  | 검색어 1~30자. 이름·주제·소개에 들어 있는지 비교 (`%`, `_`, `*`도 글자로 취급) |
| 쿼리 | `status` | `ContestStatusFilter` |  | 기본값 `RECRUITING` |
| 쿼리 | `part` | `Part` |  | 없으면 전체 |
| 쿼리 | `division` | `Division` |  | 없으면 전체 |
| 쿼리 | `topicCategory` | `TopicCategory` |  | 없으면 전체 |
| 쿼리 | `outputType` | `OutputType` |  | `WEB`, `APP`, `NONE`. 웹이나 앱을 고르면 `WEB_OR_APP` 대회도 포함 |
| 쿼리 | `sort` | `ContestSort` |  | 기본값은 관심 파트가 있는 로그인 사용자면 `RECOMMENDED`, 그 외 `LATEST` |
| 쿼리 | `cursor` | `String` |  | 이전 응답의 `nextCursor` |
| 쿼리 | `size` | `Integer` |  | 기본값 20 |

응답 본문은 `CursorPage<ContestCard>`입니다. 아래 항목이 더 있습니다.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `totalCount` | `Long` |  | 조건에 맞는 전체 개수 |

- 준비 중, 취소됨, 초대 코드 대회는 어떤 조건에서도 나오지 않습니다.
- `RECRUITING`은 모집 중 대회 뒤에 모집 예정 대회를 모집 시작이 빠른 순으로 이어 붙입니다. `IN_PROGRESS`는 심사 중을 포함합니다.
- 허용되지 않는 조합(종료 + 마감 임박순, 비로그인 + 추천순)은 오류 대신 기본 정렬로 처리합니다. `ENDED`는 정렬과 관계없이 결과 발표가 최근인 순입니다.
- '더 보기' 사이에 새 대회가 게시돼도 중복·누락이 없도록 첫 조회 시점을 커서에 담습니다.

### CONTEST-03 대회 상세 (헤더 + 탭 3개 + 신청 박스 판정 값)

`GET /api/v1/contests/{contestId}`

권한: 모두 · MVP · 성공 200

응답 본문은 `ContestDetail`입니다.

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `CONTEST-001` | 404 | 찾을 수 없는 대회예요 | 없거나 삭제된 대회, 주최자가 아닌 사람이 준비 중 대회를 요청함 |

- 초대 코드 대회도 주소를 알면 조회할 수 있습니다.
- 대회 상세의 탭 3개와 신청 박스에 필요한 값을 한 번에 응답합니다.

### CONTEST-04 찜 토글

`POST /api/v1/contests/{contestId}/bookmark`

권한: 로그인 · MVP · 성공 200

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `bookmarked` | `Boolean` |  | 처리한 뒤의 찜 상태 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `CONTEST-001` | 404 | 찾을 수 없는 대회예요 | 없는 대회 |
| `CONTEST-004` | 409 | 찜은 100개까지 할 수 있어요 | 이미 100개를 찜함 |

- 이미 찜한 대회면 해제합니다.

### CONTEST-05 찜한 대회 목록

`GET /api/v1/users/me/bookmarks`

권한: 로그인 · MVP · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 쿼리 | `sort` | `BookmarkSort` |  | 기본값 `BOOKMARKED` |
| 쿼리 | `cursor` | `String` |  | 이전 응답의 `nextCursor` |
| 쿼리 | `size` | `Integer` |  | 기본값 20 |

응답 본문은 `CursorPage<ContestCard>`입니다. 아래 항목이 더 있습니다.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `items[].bookmarkedAt` | `DateTime` |  | 찜한 시각 (카드마다 추가) |

- 종료된 대회는 남고, 삭제되거나 취소된 대회는 빠집니다.

### CONTEST-06 초대 코드 확인

`POST /api/v1/contests/{contestId}/invite-code/verify`

권한: 로그인 · MVP · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `code` | `String` | O | 6자리. 소문자는 대문자로 바꿔 비교 |

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `passed` | `Boolean` |  | 항상 true |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `CONTEST-005` | 400 | 코드를 다시 확인해주세요 | 코드가 다름 |
| `CONTEST-006` | 429 | 입력 횟수를 넘었어요. 10분 후 다시 시도해주세요 | 5회 연속 틀린 뒤 10분 동안 |
| `CONTEST-001` | 404 | 찾을 수 없는 대회예요 | 없는 대회 |

- 한 번 통과하면 그 대회에서는 다시 묻지 않습니다(신청을 취소한 뒤 다시 신청할 때도).

### CONTEST-07 선택지 목록 (파트·부문·주제 분야·결과물 형태 등)

`GET /api/v1/meta/options`

권한: 모두 · MVP · 성공 200

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `parts` | `Object[]` |  | 참가 파트 |
| `parts[].code` | `String` |  | Enum 코드 |
| `parts[].name` | `String` |  | 화면 이름 |
| `divisions` | `Object[]` |  | 부문. 형식은 `parts`와 같음 |
| `topicCategories` | `Object[]` |  | 주제 분야. 형식은 `parts`와 같음 |
| `outputTypes` | `Object[]` |  | 결과물 형태. 형식은 `parts`와 같음 |

- 프론트 상수로 두면 만들지 않아도 됩니다.

### CONTEST-08 템플릿 목록·기본값

`GET /api/v1/contest-templates`

권한: 로그인 · MVP · 성공 200

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `items` | `Object[]` |  | 템플릿 4종 |
| `items[].templateType` | `TemplateType` |  | 템플릿 |
| `items[].name` | `String` |  | 이름 |
| `items[].description` | `String` |  | 한 줄 설명 |
| `items[].recruitDays` | `Integer` |  | 모집 기간(일) |
| `items[].progressDays` | `Integer` |  | 진행 기간(일) |
| `items[].judgingDays` | `Integer` |  | 심사 기간(일) |
| `items[].defaults` | `ContestForm` |  | 개설 폼에 채울 기본값. 일정은 비어 있고 위 기간으로 계산 |

- DB 테이블 없이 서버의 정적 데이터로 둡니다.
- '직접 만들기'는 템플릿이 아니므로 목록에 없습니다.
- 미니 해커톤과 리디자인 챌린지의 기본값은 정의서에 아직 없습니다(Q6).

### CONTEST-09 대회 만들기 (준비 중 상태로 생성)

`POST /api/v1/contests`

권한: 프로필 완료 사용자 · MVP · 성공 201

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `templateType` | `TemplateType` |  | 고른 템플릿. 직접 만들기면 보내지 않음 |

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `contestId` | `Long` |  | 만든 대회 (상태 = `DRAFT`) |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `USER-001` | 403 | 프로필을 먼저 설정해주세요 | 프로필을 설정하지 않음 |
| `CONTEST-007` | 409 | 작성 중인 대회는 5개까지 둘 수 있어요 | 작성 중인 대회가 이미 5개 |

### CONTEST-10 작성 중 대회 저장

`PUT /api/v1/contests/{contestId}/draft`

권한: 주최자 · MVP · 성공 200

요청 본문은 `ContestForm`입니다.

응답 본문은 `ContestForm`입니다. 저장된 내용을 그대로 돌려줌. 아래 항목이 더 있습니다.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `validationErrors` | `FieldMessage[]` |  | 지금 게시하면 걸리는 항목. 없으면 빈 배열 |
| `updatedAt` | `DateTime` |  | 저장 시각 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `CONTEST-001` | 404 | 찾을 수 없는 대회예요 | 없는 대회, 남의 대회 |
| `CONTEST-002` | 409 | 작성 중인 대회만 할 수 있어요* | 이미 게시한 대회 (수정은 CONTEST-16) |

- 마지막 수정 후 30일이 지난 작성 중 대회는 자동으로 삭제합니다.
- 보낸 내용으로 전체를 바꿉니다. 비어 있거나 게시 조건에 맞지 않는 값은 저장하고 `validationErrors`로 알려 줍니다. 글자 수 초과처럼 저장할 수 없는 값만 `COMMON-400`입니다.

### CONTEST-11 작성 중 대회 삭제

`DELETE /api/v1/contests/{contestId}`

권한: 주최자 · MVP · 성공 204

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `CONTEST-001` | 404 | 찾을 수 없는 대회예요 | 없는 대회, 남의 대회 |
| `CONTEST-002` | 409 | 작성 중인 대회만 할 수 있어요* | 이미 게시한 대회 (취소는 CONTEST-17) |

### CONTEST-12 게시 전 미리보기

`GET /api/v1/contests/{contestId}/preview`

권한: 주최자 · MVP · 성공 200

응답 본문은 `ContestDetail`입니다. 값이 비어 있는 항목은 null.

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `CONTEST-001` | 404 | 찾을 수 없는 대회예요 | 없는 대회, 남의 대회 |
| `CONTEST-002` | 409 | 작성 중인 대회만 할 수 있어요* | 이미 게시한 대회 |

- 신청 박스는 참가자가 보는 '모집 중' 모습으로 그립니다.

### CONTEST-13 대회 게시

`POST /api/v1/contests/{contestId}/publish`

권한: 주최자 · MVP · 성공 200

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `contestId` | `Long` |  | 게시한 대회 |
| `status` | `ContestStatus` |  | `SCHEDULED` 또는 `RECRUITING` (바로 모집 시작) |
| `contestUrl` | `String` |  | 공유할 대회 주소. 초대 코드는 넣지 않음 |
| `inviteCode` | `String` | O | 초대 코드 대회만 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `COMMON-400` | 400 | 입력한 내용을 확인해주세요* | 개설 폼 검증에 걸림. `fieldErrors`에 어긋난 항목을 모두 담음 |
| `CONTEST-001` | 404 | 찾을 수 없는 대회예요 | 없는 대회, 남의 대회 |
| `CONTEST-002` | 409 | 작성 중인 대회만 할 수 있어요* | 이미 게시한 대회 |
| `CONTEST-008` | 409 | 동시에 운영할 수 있는 대회는 3개까지예요 | 모집 예정·모집 중·진행 중·심사 중인 내 대회가 이미 3개 |
| `CONTEST-009` | 403 | 수상을 정하지 않고 끝난 대회가 있어 M월 D일까지 새 대회를 게시할 수 없어요 | 게시 제한 기간 |
| `CONTEST-014` | 409 | 루브릭을 확정해야 게시할 수 있어요* | 확장. AI 채점을 켰는데 확정된 루브릭이 없음 |

- 개설 폼 전체를 다시 검증합니다. 요청이 연달아 와도 한 번만 게시합니다.

### CONTEST-14 내가 연 대회 목록

`GET /api/v1/users/me/hosted-contests`

권한: 로그인 · MVP · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 쿼리 | `tab` | `HostedContestTab` |  | 기본값 `ACTIVE` |

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `items` | `Object[]` |  | 대회 목록 |
| `items[].contestId` | `Long` |  | 대회 |
| `items[].name` | `String` | O | 작성 중이면 비어 있을 수 있음 |
| `items[].status` | `ContestStatus` |  | 대회 상태 |
| `items[].nextScheduleType` | `ScheduleType` | O | 다음 일정. 없으면 null |
| `items[].nextScheduleAt` | `DateTime` | O | 다음 일정 시각 |
| `items[].applicantCount` | `Integer` |  | 신청 인원 |
| `items[].maxParticipants` | `Integer` | O | 최대 참가 인원 |
| `items[].todos` | `HostTodo[]` |  | 할 일 0~2개 |
| `items[].updatedAt` | `DateTime` |  | 마지막 수정 시각 |

- 정렬: 작성 중은 마지막 수정이 최근인 순, 운영 중은 다음 일정이 빠른 순, 종료·취소됨은 결과 발표(취소) 시각이 최근인 순입니다.

### CONTEST-15 대회 운영 개요·처리 상황·홍보 정보

`GET /api/v1/contests/{contestId}/manage`

권한: 주최자 · MVP · 성공 200

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `contestId` | `Long` |  | 대회 |
| `name` | `String` |  | 대회 이름 |
| `status` | `ContestStatus` |  | 대회 상태 |
| `recruitStartAt` | `DateTime` |  | 모집 시작 |
| `recruitEndAt` | `DateTime` |  | 모집 마감 |
| `midCheckCount` | `Integer` |  | 중간 점검 횟수 |
| `midCheck1EndAt` | `DateTime` | O | 중간 점검 1 마감 |
| `midCheck2EndAt` | `DateTime` | O | 중간 점검 2 마감 |
| `submitEndAt` | `DateTime` |  | 제출 마감 |
| `resultAnnounceAt` | `DateTime` |  | 결과 발표 |
| `applicantCount` | `Integer` |  | 신청 인원 |
| `maxParticipants` | `Integer` |  | 최대 참가 인원 |
| `partRecruits` | `PartRecruit[]` |  | 파트별 모집 현황 |
| `teamCount` | `Integer` |  | 팀 수 |
| `waitingMatchCount` | `Integer` |  | 매칭 대기 인원 |
| `submissions` | `Object[]` |  | 회차별 제출 현황 |
| `submissions[].round` | `Round` |  | 회차 |
| `submissions[].submittedTeamCount` | `Integer` |  | 제출한 팀 수 |
| `submissions[].teamCount` | `Integer` |  | 전체 팀 수 |
| `averageRating` | `BigDecimal` | O | 이 대회의 리포트 평균 별점. 종료 전이면 null |
| `ratingCount` | `Integer` | O | 별점 응답 수. 종료 전이면 null |
| `processing` | `Object` | O | 모집 마감 후 매칭이 끝나기 전에만. 그 외 null |
| `processing.state` | `MatchingState` |  | 매칭 중 / 매칭 실패(복구 중) |
| `processing.autoCancelAt` | `DateTime` | O | 복구하지 못하면 자동 취소되는 일시 |
| `contestUrl` | `String` |  | 대회 주소 |
| `inviteCode` | `String` | O | 초대 코드 대회만 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `CONTEST-001` | 404 | 찾을 수 없는 대회예요 | 없는 대회, 남의 대회 |

### CONTEST-16 게시 후 대회 수정

`PATCH /api/v1/contests/{contestId}`

권한: 주최자 · MVP · 성공 200

요청 본문은 `ContestForm`입니다. 바꿀 항목만 보냄.

응답 본문은 `ContestDetail`입니다.

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `CONTEST-001` | 404 | 찾을 수 없는 대회예요 | 없는 대회, 남의 대회 |
| `CONTEST-010` | 409 | 대회가 시작돼 이 항목은 바꿀 수 없어요 | 지금 상태에서 바꿀 수 없는 항목이 들어 있음 (종료·취소된 대회는 모든 항목) |
| `COMMON-400` | 400 | 입력한 내용을 확인해주세요* | 검증 규칙에 어긋남 |

- 일정을 바꾸면 예약된 처리 시각도 같이 바꾸고, 저장할 때마다 `lastEditedAt`을 갱신합니다.
- 모집 예정: 모든 항목을 바꿀 수 있습니다.
- 모집 중: `intro`, `submissionNotice`, `parts[].recruitCount`, `maxParticipants`(현재 신청 인원 이상 20명 이하), `visibility`
- 진행 중·심사 중: `intro`, `submissionNotice`
- 전체 공개를 초대 코드로 바꾸면 코드를 새로 만들고, 반대로 바꾸면 코드를 폐기합니다. 이미 신청한 사람은 그대로 참가합니다.

### CONTEST-17 대회 취소

`POST /api/v1/contests/{contestId}/cancel`

권한: 주최자 · MVP · 성공 204

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `reason` | `String` | O | 취소 사유 10~200자 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `CONTEST-001` | 404 | 찾을 수 없는 대회예요 | 없는 대회, 남의 대회 |
| `CONTEST-011` | 409 | 모집이 끝난 대회는 취소할 수 없어요* | 모집 예정·모집 중이 아님 |

- 예약된 처리를 모두 취소합니다. 모집 기간에 낸 제출물은 지우지 않습니다.
- 되돌릴 수 없습니다. 신청자 전원에게 사유와 함께 메일을 보냅니다.

### CONTEST-18 공지 작성 (신청자 알림)

`POST /api/v1/contests/{contestId}/notices`

권한: 주최자 · MVP 후순위 · 성공 201

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `content` | `String` | O | 10~500자 |

응답 본문은 `Notice`입니다.

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `CONTEST-001` | 404 | 찾을 수 없는 대회예요 | 없는 대회, 남의 대회 |
| `CONTEST-012` | 429 | 공지는 하루 3회까지 보낼 수 있어요* | 오늘 이미 3회 작성함 |
| `CONTEST-013` | 409 | 종료되거나 취소된 대회에는 공지를 쓸 수 없어요* | 종료되거나 취소된 대회 |

- 신청자 전원에게 메일을 보냅니다.

## 7. 참가 신청

이 장에서 같이 쓰는 형식을 먼저 적고, 그다음 API를 적었습니다.

### ApplicationInfo

신청 정보.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `applicationId` | `Long` |  | 신청 |
| `contestId` | `Long` |  | 대회 |
| `applyType` | `ApplyType` |  | 혼자 / 팀 |
| `status` | `ApplicationStatus` |  | 신청 상태 |
| `part` | `Part` |  | 내 참가 파트 |
| `appliedAt` | `DateTime` |  | 신청 시각 |

### APPLY-01 혼자 신청 (매칭 대기)

`POST /api/v1/contests/{contestId}/applications`

권한: 프로필 완료 사용자 · MVP · 성공 201

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `part` | `Part` | O | 대회가 모집하는 파트 중 1개 |

응답 본문은 `ApplicationInfo`입니다. `status`는 `WAITING_MATCH`.

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `USER-001` 등 9개 | - | 2.4 표 | 신청 가능 판정에 걸림 |
| `APPLY-008` | 400 | 이 대회가 모집하지 않는 파트예요 | 대회가 모집하지 않는 파트 |

- 마지막 자리에 동시에 신청하면 먼저 처리된 1건만 저장하고, 나머지는 `APPLY-007`에 '방금 정원이 마감되었어요'로 응답합니다.

### APPLY-02 내 신청 내역·팀 정보

`GET /api/v1/contests/{contestId}/my-application`

권한: 신청자 · MVP · 성공 200

응답 본문은 `ApplicationInfo`입니다. 아래 항목이 더 있습니다.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `contestName` | `String` |  | 대회 이름 |
| `contestStatus` | `ContestStatus` |  | 대회 상태 |
| `matchingInProgress` | `Boolean` |  | 팀 매칭 중인지. true면 `team`은 null이고 화면에 '팀 매칭 중이에요'를 표시 |
| `team` | `TeamDetail` | O | 내 팀. 팀이 없으면 null |
| `pendingInvitations` | `SentInvitation[]` | O | 대기 중인 초대. 팀장이 아니면 null |
| `matchingSlots` | `MatchingSlotInfo[]` | O | 매칭 자리. 팀장이 아니면 null |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `CONTEST-001` | 404 | 찾을 수 없는 대회예요 | 없는 대회 |
| `APPLY-009` | 404 | 이 대회에 신청한 내역이 없어요* | 신청한 적이 없음 |

### APPLY-03 참가 파트 변경

`PATCH /api/v1/contests/{contestId}/my-application`

권한: 신청자 · MVP · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `part` | `Part` | O | 대회가 모집하는 파트 중 1개 |

응답 본문은 `ApplicationInfo`입니다.

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `APPLY-008` | 400 | 이 대회가 모집하지 않는 파트예요 | 대회가 모집하지 않는 파트 |
| `APPLY-009` | 404 | 이 대회에 신청한 내역이 없어요* | 신청한 적이 없음 |
| `APPLY-012` | 409 | 지금은 참가 파트를 바꿀 수 없어요* | 모집 중이 아니고, 이탈이 생긴 팀의 1회 변경에도 해당하지 않음 |

- 모집 중에는 횟수 제한이 없습니다. 이탈이 생긴 팀의 남은 팀원은 진행 중에도 한 번 바꿀 수 있습니다.

### APPLY-04 신청 취소 (팀장이면 팀 해체)

`DELETE /api/v1/contests/{contestId}/my-application`

권한: 신청자 · MVP · 성공 204

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `APPLY-009` | 404 | 이 대회에 신청한 내역이 없어요* | 신청한 적이 없음 |
| `APPLY-010` | 409 | 대회가 시작된 후에는 취소할 수 없어요 | 모집 마감 시각 이후에 도착한 요청 |
| `COMMON-403` | 403 | 이 작업을 할 수 있는 권한이 없어요 | 팀장이 아닌 팀원 (나가기는 TEAM-09) |

- 팀장이 취소하면 팀이 해체되고 팀원 모두의 신청이 취소되며 팀 제출물도 삭제됩니다. 팀원에게 메일을 보냅니다.
- 혼자 신청한 사람과 팀장의 직접 취소 횟수만 1 늘어납니다. 2회가 되면 그 대회에 다시 신청할 수 없습니다.

### APPLY-05 중도 포기

`POST /api/v1/contests/{contestId}/my-application/withdraw`

권한: 팀원 · MVP · 성공 204

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `reason` | `WithdrawReason` |  | 포기 사유. 주최자에게는 보여 주지 않음 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `APPLY-009` | 404 | 이 대회에 신청한 내역이 없어요* | 이 대회의 팀원이 아님 |
| `APPLY-011` | 409 | 제출 마감 후에는 포기할 수 없어요 | 제출 마감 시각 이후에 도착한 요청 |
| `APPLY-013` | 409 | 대회가 시작되기 전이에요. 팀 나가기를 이용해주세요* | 아직 모집 중 (TEAM-09 나가기를 씀) |

- 되돌릴 수 없고 미완주로 기록됩니다. 팀장이 포기하면 가장 먼저 합류한 팀원이 팀장이 되고, 마지막 1명이 포기하면 팀 포기로 처리합니다.

### APPLY-06 참여 내역 + 대회별 다음 할 일

`GET /api/v1/users/me/participations`

권한: 로그인 · MVP · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 쿼리 | `tab` | `ParticipationTab` |  | 기본값 `ACTIVE` |
| 쿼리 | `cursor` | `String` |  | 이전 응답의 `nextCursor` |
| 쿼리 | `size` | `Integer` |  | 기본값 20 |

응답 본문은 `CursorPage`이고 항목은 아래와 같습니다.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `items[].contestId` | `Long` |  | 대회 |
| `items[].contestName` | `String` |  | 대회 이름 |
| `items[].contestStatus` | `ContestStatus` |  | 대회 상태 |
| `items[].applicationStatus` | `ApplicationStatus` |  | 내 신청 상태 |
| `items[].teamId` | `Long` | O | 내 팀 |
| `items[].teamName` | `String` | O | 팀 이름 |
| `items[].part` | `Part` |  | 내 참가 파트 |
| `items[].awardName` | `String` | O | 수상명 |
| `items[].nextAction` | `Object` | O | 다음 할 일 1개. 없으면 null |
| `items[].nextAction.type` | `NextActionType` |  | 할 일 종류 |
| `items[].nextAction.round` | `Round` | O | 제출하거나 확인할 회차 |
| `items[].nextAction.dueAt` | `DateTime` | O | 제출 마감 시각 |

- 다음 할 일은 매칭 대기 → 제출 → 중간 피드백 확인 → 리포트 확인 → 별점 순서로 처음 해당하는 1개입니다.
- 정렬: 참가 중은 다음 마감이 빠른 순, 종료는 결과 발표가 최근인 순, 포기·취소는 최근 순입니다.

### APPLY-07 신청자 표

`GET /api/v1/contests/{contestId}/manage/applicants`

권한: 주최자 · MVP · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 쿼리 | `q` | `String` |  | 닉네임·팀 이름 1~20자 |
| 쿼리 | `part` | `Part` |  | 없으면 전체 |
| 쿼리 | `status` | `ApplicationStatus` |  | `WAITING_MATCH` 또는 `IN_TEAM`. 없으면 전체 |
| 쿼리 | `page` | `Integer` |  | 0부터. 기본값 0 |
| 쿼리 | `size` | `Integer` |  | 기본값 50 |

응답 본문은 `OffsetPage`이고 항목은 아래와 같습니다.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `items[].applicationId` | `Long` |  | 신청 |
| `items[].nickname` | `String` |  | 신청자 닉네임 |
| `items[].applyType` | `ApplyType` |  | 혼자 / 팀 |
| `items[].status` | `ApplicationStatus` |  | 신청 상태 |
| `items[].teamName` | `String` | O | 팀 이름 |
| `items[].part` | `Part` |  | 참가 파트 |
| `items[].appliedAt` | `DateTime` |  | 신청 시각 (빠른 순으로 정렬) |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `CONTEST-001` | 404 | 찾을 수 없는 대회예요 | 없는 대회, 남의 대회 |

- 이메일과 경험 수준은 응답에 넣지 않습니다.

## 8. 팀

이 장에서 같이 쓰는 형식을 먼저 적고, 그다음 API를 적었습니다.

### TeamDetail

팀 정보.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `teamId` | `Long` |  | 팀 |
| `contestId` | `Long` |  | 대회 |
| `name` | `String` |  | 팀 이름 |
| `status` | `TeamStatus` |  | 팀 상태 |
| `leaderId` | `Long` |  | 팀장의 사용자 ID |
| `contactLink` | `String` | O | 연락 링크 (팀원만 조회) |
| `members` | `Object[]` |  | 팀원 |
| `members[].userId` | `Long` |  | 사용자 |
| `members[].nickname` | `String` |  | 닉네임 |
| `members[].part` | `Part` |  | 참가 파트 |
| `members[].bio` | `String` | O | 한 줄 소개 |
| `members[].joinType` | `JoinType` |  | 합류 방식 |
| `members[].joinedAt` | `DateTime` |  | 합류 시각 |
| `members[].record` | `UserRecord` |  | 참가·완주 횟수 |

### SentInvitation

팀장이 보낸 초대.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `invitationId` | `Long` |  | 초대 |
| `inviteeId` | `Long` |  | 받는 사람 |
| `nickname` | `String` |  | 받는 사람 닉네임 |
| `status` | `InvitationStatus` |  | 초대 상태 |
| `sentAt` | `DateTime` |  | 보낸 시각 |

### MatchingSlotInfo

매칭으로 채울 자리.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `part` | `Part` |  | 파트 |
| `count` | `Integer` |  | 인원 |
| `sortOrder` | `Integer` |  | 채우는 순서 |
| `filledCount` | `Integer` |  | 매칭으로 채운 인원 |

### TEAM-01 팀 만들기 (팀으로 신청)

`POST /api/v1/contests/{contestId}/teams`

권한: 프로필 완료 사용자 · MVP · 성공 201

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `teamName` | `String` | O | 1~20자, 한글·영문·숫자·공백 |
| 본문 | `part` | `Part` | O | 팀장의 참가 파트. 대회가 모집하는 파트 중 1개 |

응답 본문은 `TeamDetail`입니다.

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `USER-001` 등 9개 | - | 2.4 표 | 신청 가능 판정에 걸림 |
| `APPLY-008` | 400 | 이 대회가 모집하지 않는 파트예요 | 대회가 모집하지 않는 파트 |
| `TEAM-002` | 409 | 이 대회에 같은 이름의 팀이 있어요 | 같은 대회에 같은 이름의 팀이 있음 (영문 대소문자 구분 없음) |

- 만든 사람이 팀장이 되고 바로 신청이 끝납니다.
- 팀 이름에 금칙어가 있으면 `COMMON-400`입니다.

### TEAM-02 지인 초대 보내기

`POST /api/v1/teams/{teamId}/invitations`

권한: 팀장 · MVP · 성공 201

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `userId` | `Long` | O | 받는 사람 (USER-09에서 고름) |

응답 본문은 `SentInvitation`입니다.

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `TEAM-001` | 404 | 찾을 수 없는 팀이에요* | 없는 팀 |
| `CONTEST-003` | 409 | 모집 기간이 아니에요 | 모집 중이 아님 |
| `TEAM-003` | 409 | 팀 인원이 가득 찼어요 | 팀원 + 대기 초대 + 매칭 자리가 이미 팀 최대 인원 |
| `TEAM-004` | 409 | 이미 우리 팀이에요 | 이미 팀원인 사람 |
| `TEAM-005` | 409 | 이미 초대한 사람이에요 | 이미 대기 중인 초대가 있음 |
| `TEAM-006` | 409 | 주최자는 초대할 수 없어요 | 대회 주최자 |
| `TEAM-007` | 409 | 이미 이 대회에 참가 중인 사람이에요 | 이 대회에 이미 신청한 사람 |
| `COMMON-404` | 404 | 찾을 수 없는 사용자예요* | 없는 사용자 |

- 위 순서대로 검사하고, 받는 사람에게 메일을 보냅니다. 대기 중인 초대는 팀 인원에는 세고 대회 정원에는 세지 않습니다.

### TEAM-03 초대 취소

`DELETE /api/v1/teams/{teamId}/invitations/{invitationId}`

권한: 팀장 · MVP · 성공 204

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `TEAM-001` | 404 | 찾을 수 없는 팀이에요* | 없는 팀 |
| `TEAM-008` | 404 | 찾을 수 없는 초대예요* | 없는 초대 |
| `TEAM-009` | 409 | 이미 처리된 초대예요* | 대기 상태가 아닌 초대 |

### TEAM-04 받은 초대 목록

`GET /api/v1/users/me/invitations`

권한: 로그인 · MVP · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 쿼리 | `status` | `InvitationStatus` |  | 없으면 전체 |

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `items` | `Object[]` |  | 받은 초대. 최근에 받은 순 |
| `items[].invitationId` | `Long` |  | 초대 |
| `items[].status` | `InvitationStatus` |  | 초대 상태 |
| `items[].sentAt` | `DateTime` |  | 받은 시각 |
| `items[].contestId` | `Long` |  | 대회 |
| `items[].contestName` | `String` |  | 대회 이름 |
| `items[].teamId` | `Long` |  | 팀 |
| `items[].teamName` | `String` |  | 팀 이름 |
| `items[].leader` | `Object` |  | 팀장 |
| `items[].leader.nickname` | `String` |  | 닉네임 |
| `items[].leader.bio` | `String` | O | 한 줄 소개 |
| `items[].leader.record` | `UserRecord` |  | 참가·완주 횟수 |

- 초대 메일의 링크로 들어오는 화면에서 씁니다.

### TEAM-05 초대 수락

`POST /api/v1/invitations/{invitationId}/accept`

권한: 초대받은 사람 · MVP · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `part` | `Part` | O | 내 참가 파트. 대회가 모집하는 파트 중 1개 |

응답 본문은 `TeamDetail`입니다.

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `TEAM-008` | 404 | 찾을 수 없는 초대예요* | 없는 초대, 나에게 온 초대가 아님 |
| `TEAM-009` | 409 | 이미 처리된 초대예요* | 대기 상태가 아닌 초대 |
| `TEAM-010` | 409 | 이미 이 대회에 참가 중이에요 | 그 사이 같은 대회에 참가함 (초대는 거절로 바뀜) |
| `USER-001` 등 9개 | - | 2.4 표 | 신청 가능 판정에 걸림 |
| `APPLY-008` | 400 | 이 대회가 모집하지 않는 파트예요 | 대회가 모집하지 않는 파트 |

- 같은 대회의 다른 대기 초대는 자동으로 거절합니다. 정원의 마지막 자리는 먼저 처리된 1명만 합류합니다.
- 신청 가능 판정 6번은 `APPLY-004` 대신 `TEAM-010`으로 응답합니다. 팀장에게 수락 메일을 보냅니다.

### TEAM-06 초대 거절

`POST /api/v1/invitations/{invitationId}/decline`

권한: 초대받은 사람 · MVP · 성공 204

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `TEAM-008` | 404 | 찾을 수 없는 초대예요* | 없는 초대, 나에게 온 초대가 아님 |
| `TEAM-009` | 409 | 이미 처리된 초대예요* | 대기 상태가 아닌 초대 |

- 팀장에게 메일을 보냅니다.

### TEAM-07 부족한 파트 매칭 자리 설정

`PUT /api/v1/teams/{teamId}/matching-slots`

권한: 팀장 · MVP · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `slots` | `Object[]` | O | 배열 순서대로 채움. 빈 배열이면 모두 지움 |
| 본문 | `slots[].part` | `Part` | O | 대회가 모집하는 파트 |
| 본문 | `slots[].count` | `Integer` | O | 1명 이상 |

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `slots` | `MatchingSlotInfo[]` |  | 저장된 매칭 자리 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `TEAM-001` | 404 | 찾을 수 없는 팀이에요* | 없는 팀 |
| `CONTEST-003` | 409 | 모집 기간이 아니에요 | 모집 중이 아님 |
| `TEAM-003` | 409 | 팀 인원이 가득 찼어요 | 팀원 + 대기 초대 + 매칭 자리가 팀 최대 인원을 넘음 |
| `APPLY-008` | 400 | 이 대회가 모집하지 않는 파트예요 | 대회가 모집하지 않는 파트 |

- 채우지 못한 자리는 빈 채로 진행합니다.

### TEAM-08 팀 이름·연락 링크 수정

`PATCH /api/v1/teams/{teamId}`

권한: 팀장 · MVP · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `name` | `String` |  | 팀 이름. 1~20자, 한글·영문·숫자·공백 |
| 본문 | `contactLink` | `String` |  | http(s)로 시작, 최대 200자. 빈 문자열이면 비움 |

응답 본문은 `TeamDetail`입니다.

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `TEAM-001` | 404 | 찾을 수 없는 팀이에요* | 없는 팀 |
| `TEAM-002` | 409 | 이 대회에 같은 이름의 팀이 있어요 | 같은 대회에 같은 이름의 팀이 있음 |
| `TEAM-014` | 409 | 지금은 팀 정보를 바꿀 수 없어요* | 지금 상태에서 바꿀 수 없는 항목 |

- 이름은 모집 중에 바꿀 수 있고, 매칭으로 만든 팀은 진행 중에도 바꿀 수 있습니다. 연락 링크는 결과 발표 전까지 바꿀 수 있습니다.

### TEAM-09 팀 나가기

`DELETE /api/v1/teams/{teamId}/members/me`

권한: 팀원(팀장 제외) · MVP · 성공 204

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `TEAM-001` | 404 | 찾을 수 없는 팀이에요* | 없는 팀, 내가 속하지 않은 팀 |
| `TEAM-011` | 409 | 모집이 마감된 뒤에는 팀원을 바꿀 수 없어요* | 모집 중이 아님 (진행 중에는 APPLY-05 중도 포기) |
| `TEAM-012` | 409 | 팀장은 나갈 수 없어요. 팀을 없애려면 신청을 취소해주세요* | 팀장이 요청함 |

- 신청이 취소되고 신청 인원이 1 줄어듭니다. 같은 대회에 다시 신청할 수 있습니다.

### TEAM-10 팀원 내보내기

`DELETE /api/v1/teams/{teamId}/members/{userId}`

권한: 팀장 · MVP · 성공 204

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `TEAM-001` | 404 | 찾을 수 없는 팀이에요* | 없는 팀 |
| `TEAM-011` | 409 | 모집이 마감된 뒤에는 팀원을 바꿀 수 없어요* | 모집 중이 아님 |
| `COMMON-404` | 404 | 찾을 수 없는 사용자예요* | 이 팀의 팀원이 아닌 사용자 |

- 내보낸 사람에게 메일을 보냅니다. 내보내진 사람은 같은 대회에 다시 신청할 수 있습니다.

### TEAM-11 팀 포기

`POST /api/v1/teams/{teamId}/forfeit`

권한: 팀장 · MVP · 성공 204

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `reason` | `ForfeitReason` |  | 포기 사유 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `TEAM-001` | 404 | 찾을 수 없는 팀이에요* | 없는 팀 |
| `TEAM-013` | 409 | 진행 중인 대회에서만 팀을 포기할 수 있어요* | 진행 중이 아님 |

- 되돌릴 수 없습니다. 팀원 모두 신청 상태가 `TEAM_FORFEITED`가 되고, 팀원과 주최자에게 메일을 보냅니다. 받은 중간 피드백과 제출 내역은 계속 볼 수 있습니다.

### TEAM-12 팀 현황

`GET /api/v1/contests/{contestId}/manage/teams`

권한: 주최자 · MVP · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 쿼리 | `page` | `Integer` |  | 0부터. 기본값 0 |
| 쿼리 | `size` | `Integer` |  | 기본값 50 |

응답 본문은 `OffsetPage`이고 항목은 아래와 같습니다.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `items[].teamId` | `Long` |  | 팀 |
| `items[].name` | `String` |  | 팀 이름 |
| `items[].status` | `TeamStatus` |  | 팀 상태 |
| `items[].createType` | `TeamCreateType` |  | 직접 만든 팀 / 매칭 팀 |
| `items[].leaderNickname` | `String` |  | 팀장 닉네임 |
| `items[].memberCount` | `Integer` |  | 팀원 수 |
| `items[].teamMaxSize` | `Integer` |  | 팀 최대 인원 |
| `items[].matchedMemberCount` | `Integer` |  | 매칭으로 합류한 인원 |
| `items[].parts` | `Object[]` |  | 파트 구성 |
| `items[].parts[].part` | `Part` |  | 파트 |
| `items[].parts[].count` | `Integer` |  | 인원 |
| `items[].remainingSlotCount` | `Integer` |  | 남은 매칭 자리 |
| `items[].belowMinSize` | `Boolean` |  | 현재 최소 인원 미만인지 (모집 중에만 의미 있음) |
| `items[].departures` | `Departure[]` |  | 진행 중 이탈한 인원 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `CONTEST-001` | 404 | 찾을 수 없는 대회예요 | 없는 대회, 남의 대회 |

### TEAM-13 팀 매칭 다시 실행

`POST /api/v1/admin/contests/{contestId}/matching/rerun`

권한: 운영자 · MVP · 성공 200

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `status` | `StepStatus` |  | 매칭 처리 단계 상태 |
| `teamCount` | `Integer` |  | 처리 후 팀 수 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `CONTEST-001` | 404 | 찾을 수 없는 대회예요 | 없는 대회 |
| `TEAM-015` | 409 | 다시 실행할 매칭이 없어요* | 매칭이 실패 상태가 아님 |

- 성공하면 대회 시작 처리의 나머지 단계를 이어서 실행합니다. 운영 스크립트로 대신하면 만들지 않아도 됩니다.
- 운영자 인증 방식은 정하지 않았습니다(Q2).

## 9. 제출

이 장에서 같이 쓰는 형식을 먼저 적고, 그다음 API를 적었습니다.

### SubmissionDetail

회차 1개의 제출물.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `round` | `Round` |  | 회차 |
| `status` | `SubmissionStatus` |  | 제출 상태 |
| `roundEndAt` | `DateTime` |  | 회차 마감 시각 |
| `locked` | `Boolean` |  | 마감되어 저장할 수 없는지 |
| `serviceLink` | `String` | O | 서비스 링크. 최종만 |
| `serviceLinkStatus` | `LinkCheckStatus` | O | 서비스 링크 접속 확인 결과 |
| `serviceLinkCheckedAt` | `DateTime` | O | 접속 확인 시각 |
| `usageGuide` | `String` | O | 사용 안내. 최종만 |
| `summary` | `String` | O | 한 줄 소개. 최종만 |
| `partLinks` | `Object[]` |  | 파트별 산출물 링크 |
| `partLinks[].submissionLinkId` | `Long` |  | 링크 |
| `partLinks[].part` | `Part` |  | 파트 |
| `partLinks[].name` | `String` | O | 링크 이름. 없으면 주소를 그대로 표시 |
| `partLinks[].url` | `String` |  | 주소 |
| `partLinks[].linkType` | `LinkType` |  | 서버가 주소로 판별한 종류 |
| `partLinks[].aiReadable` | `Boolean` | O | AI가 읽을 수 있는지. 확인하지 못했으면 null |
| `partLinks[].checkedAt` | `DateTime` | O | 확인 시각 |
| `partLinks[].sortOrder` | `Integer` |  | 순서 |
| `firstSubmittedAt` | `DateTime` | O | 처음 제출한 시각 |
| `lastSavedAt` | `DateTime` | O | 마지막 저장 시각 |
| `lastSavedByNickname` | `String` | O | 마지막에 저장한 사람 |
| `version` | `Integer` |  | 버전 번호. 저장한 적 없으면 0 |

### SUB-01 회차별 제출 내역

`GET /api/v1/teams/{teamId}/submissions`

권한: 팀원 · MVP · 성공 200

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `teamId` | `Long` |  | 팀 |
| `items` | `SubmissionDetail[]` |  | 대회에 있는 모든 회차 (중간 점검 횟수 + 최종) |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `TEAM-001` | 404 | 찾을 수 없는 팀이에요* | 없는 팀, 내가 속하지 않은 팀 |

- 결과 발표 후에도 볼 수 있습니다.

### SUB-02 제출물 저장·수정 (round = mid1/mid2/final)

`PUT /api/v1/teams/{teamId}/submissions/{round}`

권한: 팀원 · MVP · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 경로 | `round` | `String` | O | `mid1` / `mid2` / `final` |
| 본문 | `version` | `Integer` | O | 화면을 열 때 받은 버전. 저장한 적 없으면 0 |
| 본문 | `partLinks` | `Object[]` | O | 중간은 파트마다 0~3개(전체 1개 이상), 최종은 팀원이 있는 파트마다 1~3개 |
| 본문 | `partLinks[].part` | `Part` | O | 우리 팀에 팀원이 있는 파트 |
| 본문 | `partLinks[].name` | `String` |  | 최대 30자 |
| 본문 | `partLinks[].url` | `String` | O | http(s)로 시작, 최대 500자. 같은 회차 안에서 중복 불가 |
| 본문 | `serviceLink` | `String` |  | 최종만. 결과물 형태가 `NONE`이 아니면 필수. http(s)로 시작, 최대 500자 |
| 본문 | `usageGuide` | `String` |  | 최종만. 최대 300자. 주최자에게만 보임 |
| 본문 | `summary` | `String` |  | 최종이면 필수. 1~300자, 서식 없는 텍스트 |

응답 본문은 `SubmissionDetail`입니다.

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `TEAM-001` | 404 | 찾을 수 없는 팀이에요* | 없는 팀, 내가 속하지 않은 팀 |
| `SUB-001` 등 3개 | - | 2.5 표 | 제출 가능 판정에 걸림 |
| `SUB-009` | 404 | 이 대회에 없는 회차예요* | 대회에 없는 회차 (중간 점검 횟수보다 큰 회차) |
| `COMMON-409` | 409 | 다른 팀원이 먼저 수정했어요. 최신 내용을 불러온 뒤 다시 저장해주세요 | 다른 팀원이 먼저 저장함 |
| `SUB-010` | 409 | 저장하고 있어요. 잠시 후 다시 시도해주세요* | 내가 보낸 저장 요청을 처리하는 중 |
| `SUB-004` | 400 | 이미 추가한 링크예요 | 같은 주소를 두 번 넣음 |
| `SUB-005` | 400 | 링크를 1개 이상 추가해주세요 | 중간 점검에 링크가 하나도 없음 |
| `SUB-006` | 400 | 기획 링크를 1개 이상 추가해주세요 | 최종에 링크가 빠진 파트가 있음 (메시지에 파트 이름) |
| `SUB-007` | 400 | 우리 팀에 없는 파트예요* | 팀원이 없는 파트 |
| `SUB-008` | 400 | 서비스 링크를 입력해주세요* | 서비스 링크가 필요한 대회인데 비어 있음 |

- 처음 저장하면 제출, 다시 저장하면 수정입니다. 회차 제출물 전체를 보낸 내용으로 바꿉니다.
- 비공개 링크나 열리지 않는 링크도 저장됩니다. `aiReadable`과 `serviceLinkStatus`로 경고를 표시합니다.
- `COMMON-409`를 받으면 SUB-01로 최신 제출물을 불러와 입력하던 내용과 함께 보여 줍니다.
- 마감은 서버가 요청을 받은 시각으로 판정합니다.

### SUB-03 링크 확인 (서비스 링크 응답 코드, AI 읽기 가능 여부)

`POST /api/v1/link-checks`

권한: 팀원 · MVP · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `url` | `String` | O | http(s)로 시작, 최대 500자 |
| 본문 | `kind` | `LinkCheckKind` | O | 서비스 링크 / 산출물 링크 |

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `linkType` | `LinkType` |  | 링크 종류 |
| `reachable` | `Boolean` | O | 접속되는지. 확인하지 못했으면 null |
| `aiReadable` | `Boolean` | O | AI가 읽을 수 있는지. 서비스 링크이거나 확인하지 못했으면 null |
| `warning` | `String` | O | 화면에 보여 줄 경고 문장. 없으면 null |

- 내부 주소 접속을 막는 규칙(공통 규칙 6 '접속 보안')을 적용하고 5초 안에 끝냅니다. 결과는 저장하지 않습니다.
- 경로에 팀이 없어 '팀원' 권한을 확인할 수 없습니다(Q8).

### SUB-04 제출물 수정 기록

`GET /api/v1/teams/{teamId}/submissions/{round}/history`

권한: 팀원 · MVP 후순위 · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 경로 | `round` | `String` | O | `mid1` / `mid2` / `final` |

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `items` | `Object[]` |  | 최근 기록 최대 20개 |
| `items[].savedAt` | `DateTime` |  | 저장 시각 |
| `items[].savedByNickname` | `String` |  | 저장한 사람 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `TEAM-001` | 404 | 찾을 수 없는 팀이에요* | 없는 팀, 내가 속하지 않은 팀 |
| `SUB-009` | 404 | 이 대회에 없는 회차예요* | 대회에 없는 회차 |

- 설계의 '바뀐 항목'은 넣지 않았습니다. 정의서와 `SubmissionHistory`가 내용을 저장하지 않기 때문입니다.

### SUB-05 제출 현황

`GET /api/v1/contests/{contestId}/manage/submissions`

권한: 주최자 · MVP · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 쿼리 | `round` | `Round` |  | 없으면 모든 회차 |

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `rounds` | `Object[]` |  | 회차별 요약 |
| `rounds[].round` | `Round` |  | 회차 |
| `rounds[].submittedTeamCount` | `Integer` |  | 제출한 팀 수 |
| `rounds[].teamCount` | `Integer` |  | 전체 팀 수 |
| `teams` | `Object[]` |  | 팀별 제출 상태 |
| `teams[].teamId` | `Long` |  | 팀 |
| `teams[].name` | `String` |  | 팀 이름 |
| `teams[].submissions` | `Object[]` |  | 회차별 상태 |
| `teams[].submissions[].round` | `Round` |  | 회차 |
| `teams[].submissions[].status` | `SubmissionStatus` |  | 제출 상태 |
| `teams[].submissions[].lastSavedAt` | `DateTime` | O | 마지막 저장 시각 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `CONTEST-001` | 404 | 찾을 수 없는 대회예요 | 없는 대회, 남의 대회 |

- 중간 점검 내용은 주최자가 볼 수 없습니다. 최종 제출 내용은 제출 마감 후 JUDGE-02에서 봅니다.

## 10. 피드백

이 장에서 같이 쓰는 형식을 먼저 적고, 그다음 API를 적었습니다.

### ReadLink

AI가 읽은 링크.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `submissionLinkId` | `Long` |  | 링크 |
| `name` | `String` | O | 링크 이름 |
| `url` | `String` |  | 주소 |
| `readStatus` | `ReadStatus` |  | 읽기 결과 |

### Improvement

고칠 점.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `point` | `String` |  | 고칠 점 |
| `how` | `String` |  | 구체적인 방법 1~2문장 |

### FEEDBACK-01 중간 피드백 조회

`GET /api/v1/teams/{teamId}/feedbacks/{round}`

권한: 팀원 · MVP · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 경로 | `round` | `String` | O | `mid1` / `mid2` |

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `round` | `Round` |  | `MID1` 또는 `MID2` |
| `submitted` | `Boolean` |  | 이 회차를 제출했는지 |
| `status` | `FeedbackStatus` | O | 생성 상태. 제출하지 않았거나 회차 마감 전이면 null |
| `generatedAt` | `DateTime` | O | 생성 시각 |
| `parts` | `Object[]` |  | 그 회차에 링크를 낸 파트. 완료 전이면 빈 배열 |
| `parts[].part` | `Part` |  | 파트 |
| `parts[].status` | `FeedbackPartStatus` |  | 완료 / 읽을 수 있는 링크 없음 |
| `parts[].strengths` | `String[]` |  | 잘 되고 있는 점 1~2개 |
| `parts[].improvements` | `Improvement[]` |  | 최종 제출 전에 고칠 점 2~3개 |
| `parts[].nextAction` | `String` | O | 가장 먼저 할 일 |
| `parts[].readLinks` | `ReadLink[]` |  | 읽은 링크 목록 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `TEAM-001` | 404 | 찾을 수 없는 팀이에요* | 없는 팀, 내가 속하지 않은 팀 |
| `SUB-009` | 404 | 이 대회에 없는 회차예요* | 대회에 없는 회차 |

- 완료된 피드백을 처음 열면 열람 기록을 저장합니다. 참여 내역의 '다음 할 일'에 씁니다.
- 주최자는 볼 수 없습니다. 중도 포기한 사람은 포기하기 전에 받은 피드백만 볼 수 있습니다.

### FEEDBACK-02 최종 리포트 조회

`GET /api/v1/teams/{teamId}/report`

권한: 팀원(결과 발표 후), 주최자(검토용) · MVP · 성공 200

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `status` | `FeedbackStatus` |  | 생성 상태. `NO_DATA`는 자료 부족 |
| `generatedAt` | `DateTime` | O | 생성 시각 |
| `criteria` | `Object[]` |  | 팀 공통 평가 (평가 기준 순서) |
| `criteria[].name` | `String` |  | 기준 이름 |
| `criteria[].evidence` | `String` |  | 근거 2~4문장 |
| `serviceSummary` | `Object` | O | 서비스 총평. 완료 전이면 null |
| `serviceSummary.strengths` | `String[]` |  | 잘한 점 2~3개 |
| `serviceSummary.improvements` | `Improvement[]` |  | 개선할 점 2~3개 |
| `parts` | `Object[]` |  | 파트별 피드백 |
| `parts[].part` | `Part` |  | 파트 |
| `parts[].strengths` | `String[]` |  | 잘한 점 1~2개. 읽을 수 있는 링크가 없으면 빈 배열 |
| `parts[].improvements` | `Improvement[]` |  | 개선할 점 1~2개 |
| `parts[].readLinks` | `ReadLink[]` |  | 읽은 링크 목록 |
| `changes` | `Object[]` |  | 중간 대비 변화. 중간 피드백이 없으면 빈 배열 |
| `changes[].point` | `String` |  | 중간 피드백의 고칠 점 |
| `changes[].result` | `ChangeResult` |  | 반영됨 / 일부 반영 / 반영 안 됨 |
| `changes[].evidence` | `String` |  | 근거 1문장 |
| `nextChallenges` | `Object[]` |  | 다음 도전 1~2개 |
| `nextChallenges[].text` | `String` |  | 문장 |
| `nextChallenges[].contestId` | `Long` | O | 추천 대회. 대회 추천이 아니면 null |
| `nextChallenges[].contestName` | `String` | O | 추천 대회 이름 |
| `awardName` | `String` | O | 우리 팀 수상명. 수상하지 않았거나 결과 발표 전이면 null |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `TEAM-001` | 404 | 찾을 수 없는 팀이에요* | 없는 팀, 내가 속하지 않은 팀 |
| `FEEDBACK-001` | 403 | 결과 발표 후에 볼 수 있어요* | 팀원이 결과 발표 전에 요청함 |
| `FEEDBACK-002` | 404 | 최종 제출을 하지 않아 리포트가 없어요* | 최종 제출을 하지 않은 팀 |

- 팀원이 처음 열면 열람 기록을 저장합니다. 주최자는 제출 마감 후 검토용으로 볼 수 있습니다. AI 채점 대회는 잘한 점·개선할 점·다음 도전을 체크포인트 판정에서 만듭니다.
- AI가 만드는 JSON의 키(`service_summary`, `contest_id`)와 값(`not_applied`)은 snake_case입니다. 응답으로 내보낼 때 규약에 맞게 바꿉니다.

### FEEDBACK-03 만족도 별점 입력

`POST /api/v1/contests/{contestId}/rating`

권한: 팀원(결과 발표 후) · MVP · 성공 204

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `score` | `Integer` | O | 1~5 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `CONTEST-001` | 404 | 찾을 수 없는 대회예요 | 없는 대회 |
| `FEEDBACK-001` | 403 | 결과 발표 후에 볼 수 있어요* | 아직 리포트가 공개되지 않음 |
| `FEEDBACK-002` | 404 | 최종 제출을 하지 않아 리포트가 없어요* | 최종 제출을 하지 않은 팀 |
| `FEEDBACK-003` | 409 | 이미 별점을 남겼어요* | 이미 입력함 |

- 한 번 입력하면 고칠 수 없습니다.

## 11. 심사·수상

이 장에서 같이 쓰는 형식을 먼저 적고, 그다음 API를 적었습니다.

### AwardInfo

수상 결정 상태.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `resultType` | `AwardResultType` | O | 아직 정하지 않았으면 null |
| `confirmed` | `Boolean` |  | 확정했는지 |
| `confirmedAt` | `DateTime` | O | 확정 시각 |
| `awards` | `Object[]` |  | 수상 항목 (표시 순서) |
| `awards[].awardCategoryId` | `Long` |  | 수상 항목 |
| `awards[].name` | `String` |  | 수상명 |
| `awards[].sortOrder` | `Integer` |  | 순서 |
| `awards[].teams` | `Object[]` |  | 수상 팀 |
| `awards[].teams[].teamId` | `Long` |  | 팀 |
| `awards[].teams[].name` | `String` |  | 팀 이름 |

### JUDGE-01 심사 목록

`GET /api/v1/contests/{contestId}/judging/teams`

권한: 주최자(심사 중) · MVP · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 쿼리 | `sort` | `JudgeSort` |  | 기본값 `TEAM_NAME` |

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `teams` | `Object[]` |  | 최종 제출한 팀 |
| `teams[].teamId` | `Long` |  | 팀 |
| `teams[].name` | `String` |  | 팀 이름 |
| `teams[].members` | `Object[]` |  | 팀원 |
| `teams[].members[].nickname` | `String` |  | 닉네임 |
| `teams[].members[].part` | `Part` |  | 참가 파트 |
| `teams[].departures` | `Departure[]` |  | 진행 중 이탈한 인원 |
| `teams[].lastSavedAt` | `DateTime` |  | 최종 저장 시각 |
| `teams[].reportStatus` | `FeedbackStatus` |  | 리포트 생성 상태 |
| `teams[].reviewedAt` | `DateTime` | O | 리포트 검토 시각. 검토 전이면 null |
| `teams[].totalScore` | `Integer` | O | 심사 점수 합계. 입력하지 않았으면 null |
| `teams[].aiTotalScore` | `BigDecimal` | O | 확장. AI 채점 총점 (참고용) |
| `excludedTeams` | `Object[]` |  | 심사 대상이 아닌 팀 |
| `excludedTeams[].teamId` | `Long` |  | 팀 |
| `excludedTeams[].name` | `String` |  | 팀 이름 |
| `excludedTeams[].reason` | `ExcludeReason` |  | 최종 미제출 / 팀 포기 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `CONTEST-001` | 404 | 찾을 수 없는 대회예요 | 없는 대회, 남의 대회 |
| `JUDGE-001` | 409 | 심사 기간이 아니에요* | 제출 마감 전 |

- 심사 중에 쓰고, 결과 발표 후에는 조회만 할 수 있습니다.

### JUDGE-02 심사 화면 (제출물·이탈 기록)

`GET /api/v1/contests/{contestId}/judging/teams/{teamId}`

권한: 주최자 · MVP · 성공 200

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `teamId` | `Long` |  | 팀 |
| `name` | `String` |  | 팀 이름 |
| `outputType` | `OutputType` |  | 결과물 형태 |
| `summary` | `String` |  | 한 줄 소개 |
| `serviceLink` | `String` | O | 서비스 링크. 결과물 형태가 `NONE`이면 null |
| `serviceLinkStatus` | `LinkCheckStatus` | O | 접속 확인 결과 |
| `usageGuide` | `String` | O | 사용 안내 |
| `partLinks` | `Object[]` | O | 파트별 산출물 링크. 결과물 형태가 `NONE`인 대회만, 그 외 null |
| `partLinks[].part` | `Part` |  | 파트 |
| `partLinks[].name` | `String` | O | 링크 이름 |
| `partLinks[].url` | `String` |  | 주소 |
| `departures` | `Departure[]` |  | 진행 중 이탈한 인원 |
| `criteria` | `Criterion[]` |  | 평가 기준 |
| `criteria[].score` | `Integer` | O | 저장한 심사 점수 |
| `criteria[].aiLevel` | `Integer` | O | 확장. AI 참고 단계 0~4 |
| `criteria[].aiRationale` | `String` | O | 확장. AI 판단 근거 |
| `memo` | `String` | O | 저장한 심사 메모 |
| `totalScore` | `Integer` | O | 심사 점수 합계 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `CONTEST-001` | 404 | 찾을 수 없는 대회예요 | 없는 대회, 남의 대회 |
| `TEAM-001` | 404 | 찾을 수 없는 팀이에요* | 이 대회에 없는 팀 |
| `JUDGE-001` | 409 | 심사 기간이 아니에요* | 제출 마감 전 |
| `JUDGE-002` | 409 | 최종 제출한 팀만 심사할 수 있어요* | 최종 제출하지 않은 팀 |

- 확장 단계에서 AI 채점 대회는 AI 참고 단계와 근거를 함께 보여 줍니다. 참여 기록은 ANALYSIS-03으로 봅니다.
- 저장한 점수와 메모를 다시 불러올 API가 설계에 없어 이 응답에 넣었습니다.

### JUDGE-03 심사 점수·메모 저장

`PUT /api/v1/contests/{contestId}/judging/teams/{teamId}/score`

권한: 주최자 · MVP · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `scores` | `Object[]` | O | 입력한 기준만 보내도 됨 |
| 본문 | `scores[].criterionId` | `Long` | O | 평가 기준 |
| 본문 | `scores[].score` | `Integer` | O | 0 ~ 그 기준의 배점 |
| 본문 | `memo` | `String` |  | 최대 500자 |

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `totalScore` | `Integer` |  | 서버가 계산한 합계 (최대 100) |
| `updatedAt` | `DateTime` |  | 저장 시각 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `CONTEST-001` | 404 | 찾을 수 없는 대회예요 | 없는 대회, 남의 대회 |
| `TEAM-001` | 404 | 찾을 수 없는 팀이에요* | 이 대회에 없는 팀 |
| `JUDGE-001` | 409 | 심사 기간이 아니에요* | 심사 중이 아님 |
| `JUDGE-002` | 409 | 최종 제출한 팀만 심사할 수 있어요* | 최종 제출하지 않은 팀 |

- 결과 발표 전까지 고칠 수 있습니다.
- 보낸 내용으로 전체를 바꿉니다. 참가자에게는 공개하지 않습니다.

### JUDGE-04 최종 리포트 검토 완료 표시

`POST /api/v1/contests/{contestId}/judging/teams/{teamId}/report-review`

권한: 주최자 · MVP · 성공 200

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `reviewedAt` | `DateTime` |  | 검토 시각 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `CONTEST-001` | 404 | 찾을 수 없는 대회예요 | 없는 대회, 남의 대회 |
| `TEAM-001` | 404 | 찾을 수 없는 팀이에요* | 이 대회에 없는 팀 |
| `JUDGE-001` | 409 | 심사 기간이 아니에요* | 심사 중이 아님 |
| `JUDGE-003` | 409 | 리포트가 만들어진 뒤 검토할 수 있어요* | 리포트 생성이 끝나지 않음 |

- 리포트 내용은 고치거나 다시 만들 수 없습니다. 내용은 FEEDBACK-02로 봅니다.

### JUDGE-05 수상 항목·팀 조회

`GET /api/v1/contests/{contestId}/awards`

권한: 주최자 · MVP · 성공 200

응답 본문은 `AwardInfo`입니다.

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `CONTEST-001` | 404 | 찾을 수 없는 대회예요 | 없는 대회, 남의 대회 |
| `JUDGE-001` | 409 | 심사 기간이 아니에요* | 제출 마감 전 |

### JUDGE-06 수상 임시 저장

`PUT /api/v1/contests/{contestId}/awards`

권한: 주최자 · MVP · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `noAward` | `Boolean` | O | 수상 없음으로 할지 |
| 본문 | `awards` | `Object[]` |  | 최대 5개. 배열 순서가 표시 순서. `noAward`가 true면 보내지 않음 |
| 본문 | `awards[].name` | `String` | O | 수상명 1~20자. 대회 안에서 중복 불가 |
| 본문 | `awards[].teamIds` | `Long[]` | O | 수상 팀 1~5개 |

응답 본문은 `AwardInfo`입니다.

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `CONTEST-001` | 404 | 찾을 수 없는 대회예요 | 없는 대회, 남의 대회 |
| `JUDGE-001` | 409 | 심사 기간이 아니에요* | 제출 마감 전 |
| `JUDGE-007` | 409 | 결과 발표 후에는 수상을 바꿀 수 없어요* | 결과 발표 일시 이후 |
| `JUDGE-004` | 400 | 같은 이름의 수상 항목이 있어요* | 수상명이 겹침 |
| `JUDGE-005` | 400 | 최종 제출한 팀만 수상할 수 있어요* | 최종 제출하지 않았거나 포기한 팀 |
| `JUDGE-006` | 400 | 한 팀은 수상 항목 1개에만 넣을 수 있어요* | 한 팀을 두 항목에 넣음 |

- 수상 항목과 팀 수를 정하는 방식이 Figma와 다릅니다(Q4).

### JUDGE-07 수상 확정

`POST /api/v1/contests/{contestId}/awards/confirm`

권한: 주최자 · MVP · 성공 200

응답 본문은 `AwardInfo`입니다.

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `CONTEST-001` | 404 | 찾을 수 없는 대회예요 | 없는 대회, 남의 대회 |
| `JUDGE-001` | 409 | 심사 기간이 아니에요* | 제출 마감 전 |
| `JUDGE-007` | 409 | 결과 발표 후에는 수상을 바꿀 수 없어요* | 결과 발표 일시 이후 |
| `JUDGE-008` | 400 | 수상 항목을 추가하거나 수상 없음을 선택해주세요* | 저장한 수상 항목이 없고 수상 없음도 고르지 않음 |

- 발표 일시 전까지 확정한 내용을 고칠 수 있습니다. 발표 시각과 겹치면 서버가 요청을 받은 시각으로 판정합니다.

## 12. 외부 연동 (확장)

이 장에서 같이 쓰는 형식을 먼저 적고, 그다음 API를 적었습니다.

### AccountLinkInfo

연동 계정.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `provider` | `Provider` |  | 연동 서비스 |
| `login` | `String` |  | GitHub 아이디 / Figma 이름 |
| `status` | `AccountLinkStatus` |  | 연결 상태 |
| `linkedAt` | `DateTime` |  | 연결 시각 |

### RepositoryInfo

연동한 저장소.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `repoInstallationId` | `Long` |  | 저장소 연동 |
| `repoId` | `Long` |  | GitHub 저장소 ID |
| `repoFullName` | `String` |  | `owner/repo` |
| `status` | `InstallationStatus` |  | App 설치 상태 |
| `installedAt` | `DateTime` |  | 설치 시각 |

### INTEG-01 내 연동 계정 목록

`GET /api/v1/users/me/account-links`

권한: 로그인 · 확장 · 성공 200

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `items` | `AccountLinkInfo[]` |  | 연동한 계정. 없으면 빈 배열 |

### INTEG-02 계정 연동 시작 (OAuth 인가 페이지로 이동)

`GET /api/v1/integrations/{provider}/authorize`

권한: 로그인 · 확장 · 성공 302

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 경로 | `provider` | `String` | O | `github` / `figma` |

- 응답 본문 없이 `Location` 헤더의 OAuth 인가 페이지로 이동합니다. `state`로 위조 요청을 막습니다.

### INTEG-03 OAuth 콜백 (계정 연결)

`GET /api/v1/integrations/{provider}/callback`

권한: 로그인 · 확장 · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 경로 | `provider` | `String` | O | `github` / `figma` |
| 쿼리 | `code` | `String` | O | OAuth 인가 코드 |
| 쿼리 | `state` | `String` | O | INTEG-02에서 만든 값 |

응답 본문은 `AccountLinkInfo`입니다.

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `INTEG-001` | 409 | 다른 사용자에게 연결된 계정이에요* | 다른 사용자에게 연결된 외부 계정 |
| `INTEG-002` | 400 | 계정을 연결하지 못했어요. 다시 시도해주세요* | `state`가 다르거나 토큰을 받지 못함 |

- 받은 토큰은 암호화해서 저장합니다.
- 브라우저가 직접 여는 주소라 JSON이 그대로 보입니다. 프론트 주소가 정해지면 302 이동으로 바꾸는 것이 좋습니다(Q9).

### INTEG-04 계정 연동 해제

`DELETE /api/v1/users/me/account-links/{provider}`

권한: 로그인 · 확장 · 성공 204

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 경로 | `provider` | `String` | O | `github` / `figma` |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `INTEG-003` | 404 | 연결된 계정이 없어요* | 연결된 계정이 없음 |

- 이미 계산한 참여 기록은 그대로 둡니다.

### INTEG-05 팀 저장소 연동 상태

`GET /api/v1/teams/{teamId}/repositories`

권한: 팀원, 주최자 · 확장 · 성공 200

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `repositories` | `RepositoryInfo[]` |  | 연동한 저장소 |
| `members` | `Object[]` |  | 팀원별 연결 상태 |
| `members[].userId` | `Long` |  | 팀원 |
| `members[].nickname` | `String` |  | 닉네임 |
| `members[].githubLinked` | `Boolean` |  | GitHub 계정을 연결했는지 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `TEAM-001` | 404 | 찾을 수 없는 팀이에요* | 없는 팀, 볼 권한이 없는 팀 |

- 계정을 연결하지 않은 팀원은 참여 기록이 '미연결'로 표시됩니다.

### INTEG-06 저장소 연동 등록 (App 설치 후 저장소 선택)

`POST /api/v1/teams/{teamId}/repositories`

권한: 팀장 · 확장 · 성공 201

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `installationId` | `Long` | O | GitHub App 설치 ID |
| 본문 | `repoId` | `Long` | O | GitHub 저장소 ID |

응답 본문은 `RepositoryInfo`입니다.

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `TEAM-001` | 404 | 찾을 수 없는 팀이에요* | 없는 팀 |
| `INTEG-004` | 403 | 본인이 설치한 GitHub App만 등록할 수 있어요* | 요청한 사람이 설치한 App이 아님 |
| `INTEG-005` | 409 | 이미 연동한 저장소예요* | 이 팀에 이미 연동한 저장소 |

- 진행 중에도 등록할 수 있습니다.

### INTEG-07 GitHub App 웹훅 수신 (push, installation)

`POST /api/v1/webhooks/github`

권한: GitHub 서명 검증 · 확장 · 성공 200

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `INTEG-006` | 401 | 서명이 맞지 않아요* | `X-Hub-Signature-256` 서명이 맞지 않음 |

- 본문은 GitHub 웹훅 형식(`push`, `installation`)을 그대로 받습니다. `X-GitHub-Delivery` 헤더 값(`deliveryId`)으로 중복을 무시하고, 바로 200을 응답한 뒤 비동기로 처리합니다. 응답 본문은 없습니다.

## 13. 산출물 분석 (확장)

이 장에서 같이 쓰는 형식을 먼저 적고, 그다음 API를 적었습니다.

### ContributionInfo

팀원 1명의 활동 집계. 점수가 아니라 참여 사실.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `userId` | `Long` | O | 팀원. 계정을 연결하지 않은 작성자면 null |
| `nickname` | `String` | O | 닉네임. `userId`가 null이면 null |
| `externalLogin` | `String` |  | 외부 계정 이름 |
| `commitCount` | `Integer` |  | 커밋 수 |
| `additions` | `Integer` |  | 추가한 줄 수 |
| `deletions` | `Integer` |  | 삭제한 줄 수 |
| `activeDays` | `Integer` |  | 활동 일수 |
| `prCount` | `Integer` |  | PR 수 |
| `reviewCount` | `Integer` |  | 리뷰 수 |
| `designVersionCount` | `Integer` |  | 피그마 버전 수 |
| `excludedNote` | `String` | O | 집계에서 뺀 내용과 이유 |

### SnapshotInfo

회차 마감 시각의 산출물 스냅샷.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `snapshotId` | `Long` |  | 스냅샷 |
| `submissionLinkId` | `Long` |  | 제출 링크 |
| `sourceType` | `SnapshotSourceType` |  | 자료 종류 |
| `sourceRef` | `String` |  | `owner/repo`, 피그마 파일 키, 문서 ID |
| `versionRef` | `String` | O | 커밋 SHA, 피그마 버전 ID |
| `status` | `SnapshotStatus` |  | 수집 상태 |
| `capturedAt` | `DateTime` | O | 수집 시각 |

### MetricInfo

규칙으로 계산한 지표.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `metricKey` | `String` |  | 지표 키. 예: `figma.component_ratio` |
| `value` | `BigDecimal` |  | 값 |
| `unit` | `String` | O | `ratio` / `count` / `bool` |
| `detail` | `Object` | O | 계산 근거. 지표마다 형식이 다름 |

### ANALYSIS-01 팀원별 참여 기록

`GET /api/v1/teams/{teamId}/contributions`

권한: 팀원, 주최자 · 확장 · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 쿼리 | `round` | `Round` |  | 없으면 모든 회차 |

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `items` | `Object[]` |  | 회차별 기록 |
| `items[].round` | `Round` |  | 회차 |
| `items[].periodStartAt` | `DateTime` |  | 집계 시작 |
| `items[].periodEndAt` | `DateTime` |  | 집계 끝 (회차 마감) |
| `items[].members` | `ContributionInfo[]` |  | 팀원별 활동 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `TEAM-001` | 404 | 찾을 수 없는 팀이에요* | 없는 팀, 볼 권한이 없는 팀 |

- 점수가 아니라 참여 사실로만 표시합니다.

### ANALYSIS-02 산출물 규칙 지표

`GET /api/v1/teams/{teamId}/metrics`

권한: 팀원, 주최자 · 확장 · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 쿼리 | `round` | `Round` | O | 회차 |

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `items` | `SnapshotInfo[]` |  | 스냅샷. 아래 항목이 더 있음 |
| `items[].metrics` | `MetricInfo[]` |  | 지표 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `TEAM-001` | 404 | 찾을 수 없는 팀이에요* | 없는 팀, 볼 권한이 없는 팀 |
| `ANALYSIS-001` | 404 | 아직 수집된 산출물이 없어요* | 아직 수집된 스냅샷이 없음 |

### ANALYSIS-03 대회 전체 참여 기록

`GET /api/v1/contests/{contestId}/manage/contributions`

권한: 주최자 · 확장 · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 쿼리 | `round` | `Round` | O | 회차 |
| 쿼리 | `part` | `Part` |  | 없으면 전체 |

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `teams` | `Object[]` |  | 팀별 요약 |
| `teams[].teamId` | `Long` |  | 팀 |
| `teams[].name` | `String` |  | 팀 이름 |
| `teams[].members` | `ContributionInfo[]` |  | 팀원별 활동 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `CONTEST-001` | 404 | 찾을 수 없는 대회예요 | 없는 대회, 남의 대회 |

### ANALYSIS-04 스냅샷 다시 수집

`POST /api/v1/admin/teams/{teamId}/snapshots/{round}/recapture`

권한: 운영자 · 확장 · 성공 202

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 경로 | `round` | `String` | O | `mid1` / `mid2` / `final` |

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `items` | `SnapshotInfo[]` |  | 다시 수집하는 스냅샷 (`PENDING`) |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `TEAM-001` | 404 | 찾을 수 없는 팀이에요* | 없는 팀 |
| `ANALYSIS-002` | 409 | 수집에 실패한 산출물만 다시 수집할 수 있어요* | 수집에 실패한 스냅샷이 없음 |

- 회차 마감 시각의 버전(커밋 SHA, 피그마 버전)으로 다시 읽습니다.

## 14. AI 채점 (확장)

이 장에서 같이 쓰는 형식을 먼저 적고, 그다음 API를 적었습니다.

### RubricDetail

대회 루브릭.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `rubricId` | `Long` |  | 루브릭 |
| `status` | `RubricStatus` |  | 초안 / 확정 / 잠금 |
| `version` | `Integer` |  | 확정할 때마다 1 늘어나는 번호. 동시 수정 확인용이 아님 |
| `confirmedAt` | `DateTime` | O | 확정 시각 |
| `lockedAt` | `DateTime` | O | 잠긴 시각 (모집 시작) |
| `criteria` | `Object[]` |  | 평가 기준별 루브릭 |
| `criteria[].criterionId` | `Long` |  | 평가 기준 |
| `criteria[].name` | `String` |  | 기준 이름 |
| `criteria[].maxScore` | `Integer` |  | 배점 |
| `criteria[].checkpoints` | `Checkpoint[]` |  | 체크포인트 2~4개 |
| `criteria[].levels` | `Level[]` |  | 0~4단계 |

### Checkpoint

체크포인트.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `code` | `String` |  | `C1`, `C2` … |
| `text` | `String` |  | 관찰할 수 있는 문장, 최대 200자 |
| `judgeType` | `CheckpointJudge` |  | 서버 규칙 / AI / 둘 다 |
| `ruleKey` | `String` | O | 지표 키. 서버 규칙이면 필수 |
| `ruleThreshold` | `String` | O | 예: `>= 0.7` |
| `evidenceSources` | `String[]` |  | `GITHUB`, `FIGMA`, `DOCS`, `SUMMARY` 중 1개 이상 |
| `source` | `RubricSource` |  | 기본 루브릭 / AI 초안 / 주최자 작성 |
| `sortOrder` | `Integer` |  | 순서 |

### Level

단계.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `level` | `Integer` |  | 0 판단 불가 / 1 미흡 / 2 부분 / 3 충분 / 4 탁월 |
| `descriptor` | `String` |  | 단계 설명, 최대 300자 |
| `conditionExpr` | `String` |  | 체크포인트 조건. 예: `C1=MET AND COUNT(C2,C3 = MET) >= 1` |

### SCORE-01 기본 루브릭 목록

`GET /api/v1/rubric-templates`

권한: 로그인 · 확장 · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 쿼리 | `part` | `Part` |  | 이 파트에 쓸 수 있는 루브릭만 |

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `items` | `Object[]` |  | 기본 루브릭 |
| `items[].templateId` | `Long` |  | 기본 루브릭 |
| `items[].code` | `String` |  | 예: `PLANNING`, `UX_DESIGN` |
| `items[].name` | `String` |  | 이름 |
| `items[].description` | `String` |  | 설명 |
| `items[].applicableParts` | `Part[]` |  | 쓸 수 있는 파트 |
| `items[].checkpoints` | `Checkpoint[]` |  | 체크포인트 |
| `items[].levels` | `Level[]` |  | 단계 |

### SCORE-02 루브릭 초안 생성 (템플릿 + AI)

`POST /api/v1/contests/{contestId}/rubric/draft`

권한: 주최자 · 확장 · 성공 202

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `criteria` | `Object[]` |  | 기준별로 쓸 기본 루브릭. 없으면 서버가 고름 |
| 본문 | `criteria[].criterionId` | `Long` | O | 평가 기준 |
| 본문 | `criteria[].templateCode` | `String` |  | 기본 루브릭 코드 |

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `status` | `RubricStatus` |  | `DRAFT` |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `CONTEST-001` | 404 | 찾을 수 없는 대회예요 | 없는 대회, 남의 대회 |
| `SCORE-002` | 409 | 모집이 시작돼 루브릭을 바꿀 수 없어요* | 모집이 시작됨 |

- 접수만 하고 바로 응답합니다. 초안이 만들어지면 주최자에게 메일을 보냅니다. 평가 기준이 바뀌면 다시 만들어야 합니다.

### SCORE-03 루브릭 조회

`GET /api/v1/contests/{contestId}/rubric`

권한: 주최자(초안), 모두(확정 후) · 확장 · 성공 200

응답 본문은 `RubricDetail`입니다.

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `CONTEST-001` | 404 | 찾을 수 없는 대회예요 | 없는 대회 |
| `SCORE-001` | 404 | 아직 루브릭이 없어요* | 루브릭이 없음, 주최자가 아닌 사람이 확정 전 루브릭을 요청함 |

- 참가자에게는 확정된 루브릭만 보입니다.

### SCORE-04 루브릭 수정

`PUT /api/v1/contests/{contestId}/rubric`

권한: 주최자 · 확장 · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `criteria` | `Object[]` | O | 평가 기준별 루브릭. 보낸 내용으로 전체를 바꿈 |
| 본문 | `criteria[].criterionId` | `Long` | O | 평가 기준 |
| 본문 | `criteria[].checkpoints` | `Checkpoint[]` | O | 2~4개. `source`는 보내지 않음 |
| 본문 | `criteria[].levels` | `Level[]` | O | 0~4단계 모두 |

응답 본문은 `RubricDetail`입니다. 아래 항목이 더 있습니다.

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `validationErrors` | `FieldMessage[]` |  | 확정할 때 걸리는 항목 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `CONTEST-001` | 404 | 찾을 수 없는 대회예요 | 없는 대회, 남의 대회 |
| `SCORE-001` | 404 | 아직 루브릭이 없어요* | 루브릭이 없음 |
| `SCORE-002` | 409 | 모집이 시작돼 루브릭을 바꿀 수 없어요* | 모집이 시작됨 |

- `ruleKey`에는 서버가 계산하는 지표 키만 쓸 수 있습니다.

### SCORE-05 루브릭 확정

`POST /api/v1/contests/{contestId}/rubric/confirm`

권한: 주최자 · 확장 · 성공 200

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `status` | `RubricStatus` |  | `CONFIRMED` |
| `version` | `Integer` |  | 확정 번호 |
| `confirmedAt` | `DateTime` |  | 확정 시각 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `CONTEST-001` | 404 | 찾을 수 없는 대회예요 | 없는 대회, 남의 대회 |
| `SCORE-001` | 404 | 아직 루브릭이 없어요* | 루브릭이 없음 |
| `SCORE-002` | 409 | 모집이 시작돼 루브릭을 바꿀 수 없어요* | 모집이 시작됨 |
| `SCORE-003` | 400 | 루브릭에 채우지 않은 항목이 있어요* | 체크포인트나 단계가 빠짐. `fieldErrors`에 항목을 담음 |

- 모집이 시작되면 `LOCKED`가 됩니다.

### SCORE-06 AI 채점 결과 목록

`GET /api/v1/contests/{contestId}/scores`

권한: 주최자 · 확장 · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 쿼리 | `round` | `Round` |  | 기본값 `FINAL` |
| 쿼리 | `reviewStatus` | `ScoreReviewStatus` |  | 없으면 전체 |

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `teams` | `Object[]` |  | 팀별 결과 |
| `teams[].teamId` | `Long` |  | 팀 |
| `teams[].name` | `String` |  | 팀 이름 |
| `teams[].status` | `ScoreRunStatus` |  | 채점 상태 |
| `teams[].aiTotalScore` | `BigDecimal` | O | AI 총점 0~100 (참고용). 끝나지 않았으면 null |
| `teams[].judgeTotalScore` | `Integer` | O | 주최자 심사 점수 합계 |
| `teams[].reviewNeededCount` | `Integer` |  | 검토가 필요한 기준 수 |
| `teams[].items` | `Object[]` |  | 기준별 결과 |
| `teams[].items[].criterionId` | `Long` |  | 평가 기준 |
| `teams[].items[].name` | `String` |  | 기준 이름 |
| `teams[].items[].level` | `Integer` | O | 단계 0~4 |
| `teams[].items[].withheld` | `Boolean` |  | 판단 불가로 점수를 보류했는지 |
| `teams[].items[].reviewStatus` | `ScoreReviewStatus` |  | 검토 상태 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `CONTEST-001` | 404 | 찾을 수 없는 대회예요 | 없는 대회, 남의 대회 |

- AI 점수는 심사 참고용입니다.

### SCORE-07 팀 채점 상세

`GET /api/v1/contests/{contestId}/scores/teams/{teamId}`

권한: 주최자 · 확장 · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 쿼리 | `round` | `Round` |  | 기본값 `FINAL` |

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `scoreRunId` | `Long` |  | 채점 실행 |
| `status` | `ScoreRunStatus` |  | 채점 상태 |
| `rubricVersion` | `Integer` |  | 채점에 쓴 루브릭 번호 |
| `aiTotalScore` | `BigDecimal` | O | AI 총점 (참고용) |
| `items` | `Object[]` |  | 기준별 채점 |
| `items[].scoreItemId` | `Long` |  | 채점 항목 |
| `items[].criterionId` | `Long` |  | 평가 기준 |
| `items[].name` | `String` |  | 기준 이름 |
| `items[].maxScore` | `Integer` |  | 배점 |
| `items[].level` | `Integer` | O | 단계 0~4 |
| `items[].aiScore` | `BigDecimal` | O | 배점 × 단계 ÷ 4 |
| `items[].withheld` | `Boolean` |  | 점수를 보류했는지 |
| `items[].confidence` | `Confidence` |  | AI 판정 신뢰도 |
| `items[].rationale` | `String` | O | 판단 근거 |
| `items[].runLevels` | `Integer[]` |  | 실행별 단계. 예: `[3, 3, 2]` |
| `items[].reviewStatus` | `ScoreReviewStatus` |  | 검토 상태 |
| `items[].checkpoints` | `Object[]` |  | 체크포인트 판정 |
| `items[].checkpoints[].code` | `String` |  | 체크포인트 코드 |
| `items[].checkpoints[].text` | `String` |  | 체크포인트 문장 |
| `items[].checkpoints[].result` | `CheckpointResult` |  | 충족 / 일부 / 미충족 / 확인 불가 |
| `items[].checkpoints[].verified` | `Boolean` |  | 근거가 스냅샷에 있는지 서버가 확인한 결과 |
| `items[].checkpoints[].evidence` | `Object[]` |  | 근거 |
| `items[].checkpoints[].evidence[].source` | `String` |  | 자료 종류 |
| `items[].checkpoints[].evidence[].location` | `String` |  | 위치 |
| `items[].checkpoints[].evidence[].note` | `String` |  | 설명 |
| `items[].reviews` | `Object[]` |  | 검토 이력 |
| `items[].reviews[].action` | `ReviewAction` |  | 확인 / 조정 |
| `items[].reviews[].beforeLevel` | `Integer` | O | 바꾸기 전 단계 |
| `items[].reviews[].afterLevel` | `Integer` | O | 바꾼 단계 |
| `items[].reviews[].reason` | `String` | O | 조정 사유 |
| `items[].reviews[].reviewedAt` | `DateTime` |  | 검토 시각 |
| `contributions` | `ContributionInfo[]` |  | 팀원별 참여 기록 |
| `metrics` | `MetricInfo[]` |  | 규칙 지표 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `CONTEST-001` | 404 | 찾을 수 없는 대회예요 | 없는 대회, 남의 대회 |
| `TEAM-001` | 404 | 찾을 수 없는 팀이에요* | 이 대회에 없는 팀 |
| `SCORE-004` | 404 | 아직 채점 결과가 없어요* | 채점 결과가 없음 |

### SCORE-08 채점 검토 (확인·조정)

`POST /api/v1/score-items/{scoreItemId}/review`

권한: 주최자 · 확장 · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 본문 | `action` | `ReviewAction` | O | 확인 / 조정 |
| 본문 | `afterLevel` | `Integer` |  | 0~4. 조정이면 필수 |
| 본문 | `reason` | `String` |  | 최대 300자. 조정이면 필수 |

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `scoreItemId` | `Long` |  | 채점 항목 |
| `level` | `Integer` | O | 검토 후 단계 |
| `aiScore` | `BigDecimal` | O | 다시 계산한 점수 |
| `reviewStatus` | `ScoreReviewStatus` |  | `CONFIRMED` 또는 `ADJUSTED` |
| `reviewedAt` | `DateTime` |  | 검토 시각 |
| `aiTotalScore` | `BigDecimal` | O | 다시 계산한 총점 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `SCORE-004` | 404 | 아직 채점 결과가 없어요* | 없는 채점 항목, 남의 대회 |
| `SCORE-005` | 409 | 결과 발표 후에는 점수를 조정할 수 없어요* | 결과 발표 일시 이후 |

### SCORE-09 우리 팀 채점 결과

`GET /api/v1/teams/{teamId}/score`

권한: 팀원 (결과 발표 후, 공개 범위 = 참가자) · 확장 2차 · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 쿼리 | `round` | `Round` |  | 기본값 `FINAL` |

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `criteria` | `Object[]` |  | 기준별 결과. 숫자 점수는 넣지 않음 |
| `criteria[].name` | `String` |  | 기준 이름 |
| `criteria[].level` | `Integer` | O | 단계 1~4. 판단 불가면 null |
| `criteria[].descriptor` | `String` | O | 단계 설명 |
| `criteria[].metCheckpoints` | `Object[]` |  | 충족한 체크포인트 |
| `criteria[].metCheckpoints[].text` | `String` |  | 체크포인트 문장 |
| `criteria[].metCheckpoints[].evidence` | `String[]` |  | 근거 |

**오류**

| 코드 | 상태 | 문구 | 언제 |
|---|---|---|---|
| `TEAM-001` | 404 | 찾을 수 없는 팀이에요* | 없는 팀, 내가 속하지 않은 팀 |
| `FEEDBACK-001` | 403 | 결과 발표 후에 볼 수 있어요* | 결과 발표 전 |
| `SCORE-006` | 403 | 채점 결과를 공개하지 않는 대회예요* | 공개 범위가 `HOST_ONLY`인 대회 |
| `SCORE-004` | 404 | 아직 채점 결과가 없어요* | 채점 결과가 없음 |

- 공개 정책은 정하지 않았습니다(Q10).

### SCORE-10 채점 보정 지표

`GET /api/v1/admin/scoring/calibration`

권한: 운영자 · 확장 · 성공 200

**요청**

| 위치 | 이름 | 타입 | 필수 | 설명 |
|---|---|---|---|---|
| 쿼리 | `contestId` | `Long` |  | 없으면 전체 대회 |
| 쿼리 | `criterionId` | `Long` |  | 없으면 전체 기준 |

**응답**

| 필드 | 타입 | null | 설명 |
|---|---|---|---|
| `items` | `Object[]` |  | 기준별 지표 |
| `items[].contestId` | `Long` |  | 대회 |
| `items[].criterionId` | `Long` |  | 평가 기준 |
| `items[].criterionName` | `String` |  | 기준 이름 |
| `items[].sampleCount` | `Integer` |  | 주최자 점수가 있는 팀 수 |
| `items[].exactAgreement` | `BigDecimal` |  | 단계가 같은 비율 0~1 |
| `items[].adjacentAgreement` | `BigDecimal` |  | 단계 차이가 1 이하인 비율 0~1 |
| `items[].computedAt` | `DateTime` |  | 계산 시각 |

- 운영자 인증 방식은 정하지 않았습니다(Q2).

## 15. Enum

이 문서의 요청·응답에 나오는 값입니다. **새로 만든 것**은 엑셀의 Enum 시트에 없던 화면용 값이라 확정이 필요합니다.

### 엑셀에 있는 것

| 이름 | 값과 뜻 |
|---|---|
| `Part` | `PLANNING` 기획, `DESIGN` 디자인, `FRONTEND` 프론트엔드, `SERVER` 서버, `APP` 앱(iOS·Android) |
| `ContestStatus` | `DRAFT` 준비 중, `SCHEDULED` 모집 예정, `RECRUITING` 모집 중, `IN_PROGRESS` 진행 중, `JUDGING` 심사 중, `ENDED` 종료, `CANCELED` 취소됨 |
| `TemplateType` | `HACKATHON` 해커톤, `MINI_HACKATHON` 미니 해커톤, `IDEATHON` 아이디어톤, `REDESIGN_CHALLENGE` 리디자인 챌린지 |
| `TopicCategory` | `EDUCATION` 교육·학교, `LIFESTYLE` 생활·편의, `CAREER` 커리어·취업, `FINANCE` 금융·경제, `HEALTH` 건강·운동, `SOCIAL` 환경·사회, `CULTURE` 문화·여가, `FREE` 자유 주제 |
| `OutputType` | `WEB` 웹, `APP` 앱, `WEB_OR_APP` 웹·앱 무관, `NONE` 서비스 없음 |
| `Division` | `BEGINNER` 초보자, `OPEN` 오픈 |
| `Visibility` | `PUBLIC` 전체 공개, `INVITE_CODE` 초대 코드 |
| `HostType` | `INDIVIDUAL` 개인, `ORGANIZATION` 단체 |
| `ApplyType` | `SOLO` 혼자 신청, `TEAM` 팀으로 신청 |
| `ApplicationStatus` | `WAITING_MATCH` 매칭 대기, `IN_TEAM` 팀 소속, `CANCELED` 취소, `WITHDRAWN` 중도 포기, `TEAM_FORFEITED` 팀 포기 |
| `JoinType` | `LEADER` 팀장(만든 사람), `INVITE` 초대 수락, `MATCH` 매칭 |
| `WithdrawReason` | `SCHEDULE` 일정 문제, `TEAM_ISSUE` 팀 내 문제, `ETC` 기타 |
| `TeamCreateType` | `DIRECT` 팀으로 신청, `MATCHED` 매칭으로 생성 |
| `TeamStatus` | `ACTIVE` 정상, `FORFEITED` 팀 포기, `CANCELED` 해체·최소 인원 미달 |
| `ForfeitReason` | `MEMBER_LEFT` 팀원 이탈, `SCHEDULE` 일정 문제, `ETC` 기타 |
| `InvitationStatus` | `PENDING` 대기, `ACCEPTED` 수락, `DECLINED` 거절, `CANCELED` 취소, `EXPIRED` 만료 |
| `Round` | `MID1` 중간 점검 1, `MID2` 중간 점검 2, `FINAL` 최종 |
| `SubmissionStatus` | `NOT_SUBMITTED` 미제출, `SUBMITTED` 제출 완료 |
| `LinkCheckStatus` | `OK` 접속 확인, `FAIL` 실패, `UNCHECKED` 확인 안 됨 |
| `LinkType` | `GITHUB` GitHub 저장소, `GOOGLE_DOCS` Google 문서, `GOOGLE_SHEETS` Google 시트, `GOOGLE_SLIDES` Google 슬라이드, `FIGMA` Figma, `OTHER` 기타(AI가 읽지 않음) |
| `FeedbackStatus` | `GENERATING` 생성 중, `COMPLETED` 완료, `FAILED` 실패, `NO_DATA` 자료 부족 |
| `FeedbackPartStatus` | `COMPLETED` 완료, `NO_READABLE_LINK` 읽을 수 있는 링크 없음 |
| `ReadStatus` | `READ` 읽음, `PRIVATE` 비공개, `ERROR` 오류, `NOT_TARGET` 대상 아님 |
| `AwardResultType` | `AWARDED` 수상, `NO_AWARD` 수상 없음(확정), `HOST_UNCONFIRMED` 주최자 미확정 |
| `StepStatus` | `PENDING` 대기, `RUNNING` 실행 중, `DONE` 완료, `FAILED` 실패 |
| `ScoreVisibility` | `HOST_ONLY` 주최자만, `PARTICIPANTS` 참가자에게 기준별 단계 공개 |
| `Provider` | `GITHUB` GitHub, `FIGMA` Figma |
| `AccountLinkStatus` | `ACTIVE` 정상, `EXPIRED` 재인증 필요, `REVOKED` 해제 |
| `InstallationStatus` | `ACTIVE` 정상, `SUSPENDED` 일시 중지, `REMOVED` 제거 |
| `SnapshotSourceType` | `GITHUB_REPO` GitHub 저장소, `FIGMA_FILE` Figma 파일, `GOOGLE_DOC` Google 문서, `GOOGLE_SHEET` Google 시트, `GOOGLE_SLIDE` Google 슬라이드 |
| `SnapshotStatus` | `PENDING` 대기, `CAPTURED` 수집 완료, `PRIVATE` 비공개, `ERROR` 오류 |
| `RubricStatus` | `DRAFT` 초안, `CONFIRMED` 확정, `LOCKED` 잠금(모집 시작 후) |
| `CheckpointJudge` | `RULE` 서버 규칙, `AI` AI, `RULE_AI` 둘 다 |
| `RubricSource` | `TEMPLATE` 기본 루브릭, `AI_DRAFT` AI 초안, `HOST` 주최자 작성 |
| `ScoreRunStatus` | `PENDING` 대기, `RUNNING` 실행 중, `DONE` 완료, `FAILED` 실패, `NEEDS_REVIEW` 검토 필요 |
| `Confidence` | `HIGH` 높음, `MEDIUM` 보통, `LOW` 낮음 |
| `ScoreReviewStatus` | `NONE` 검토 불필요, `NEEDED` 검토 필요, `CONFIRMED` 확인, `ADJUSTED` 조정 |
| `ReviewAction` | `CONFIRM` 확인, `ADJUST` 조정 |

### 새로 만든 것

| 이름 | 값과 뜻 |
|---|---|
| `ContestStatusFilter` | `ALL` 전체, `RECRUITING` 모집 중(모집 예정 포함), `IN_PROGRESS` 진행 중(심사 중 포함), `ENDED` 종료 |
| `ContestSort` | `RECOMMENDED` 추천순, `LATEST` 최신순, `CLOSING_SOON` 마감 임박순, `POPULAR` 인기순 |
| `BookmarkSort` | `BOOKMARKED` 찜한 순, `CLOSING_SOON` 마감 임박순 |
| `HostedContestTab` | `DRAFT` 작성 중, `ACTIVE` 운영 중, `ENDED` 종료, `CANCELED` 취소됨 |
| `HostTodo` | `CONTINUE_DRAFT` 이어서 작성, `REVIEW_REPORT` 리포트 검토, `DECIDE_AWARD` 수상 결정, `ANNOUNCE_SOON` 결과 발표 D-1 |
| `ScheduleType` | `RECRUIT_START` 모집 시작, `RECRUIT_END` 모집 마감, `MID_CHECK1_END` 중간 점검 1 마감, `MID_CHECK2_END` 중간 점검 2 마감, `SUBMIT_END` 제출 마감, `RESULT_ANNOUNCE` 결과 발표 |
| `MatchingState` | `MATCHING` 팀 매칭 중, `FAILED` 매칭 실패(복구 중) |
| `ParticipationTab` | `ACTIVE` 참가 중, `ENDED` 종료, `GIVEN_UP` 포기·취소 |
| `NextActionType` | `WAIT_MATCH` 매칭 대기, `SUBMIT` 제출하기, `VIEW_FEEDBACK` 중간 피드백 확인, `VIEW_REPORT` 리포트 확인, `RATE_REPORT` 별점 남기기 |
| `LinkCheckKind` | `SERVICE` 서비스 링크, `PART` 파트별 산출물 링크 |
| `ChangeResult` | `APPLIED` 반영됨, `PARTIAL` 일부 반영, `NOT_APPLIED` 반영 안 됨 |
| `JudgeSort` | `TEAM_NAME` 팀 이름순, `LAST_SAVED` 최종 저장 시각순, `TOTAL_SCORE` 심사 점수 합계순 |
| `ExcludeReason` | `NOT_SUBMITTED` 최종 미제출, `FORFEITED` 팀 포기 |
| `CheckpointResult` | `MET` 충족, `PARTIAL` 일부, `NOT_MET` 미충족, `UNKNOWN` 확인 불가 |

## 16. 오류 코드 모음

`{패키지}ErrorCode` Enum의 이름과 번호로 쓸 제안입니다. 문구 끝의 `*`는 기능정의서에 없는 문구입니다.

| 코드 | 상태 | 이름 | 문구 |
|---|---|---|---|
| `AUTH-001` | 401 | `LOGIN_FAILED` | 이메일 또는 비밀번호가 맞지 않아요 |
| `AUTH-002` | 429 | `LOGIN_LOCKED` | 로그인 시도가 너무 많아요. 10분 후 다시 시도해주세요 |
| `AUTH-003` | 409 | `EMAIL_ALREADY_REGISTERED` | 이미 가입된 이메일이에요 |
| `AUTH-004` | 409 | `REJOIN_RESTRICTED` | 탈퇴 후 30일이 지나야 다시 가입할 수 있어요 |
| `AUTH-005` | 429 | `MAIL_RESEND_TOO_SOON` | 60초 후에 다시 보낼 수 있어요* |
| `AUTH-006` | 429 | `MAIL_DAILY_LIMIT_EXCEEDED` | 오늘은 더 보낼 수 없어요. 내일 다시 시도해주세요 |
| `AUTH-007` | 503 | `MAIL_SEND_FAILED` | 메일을 보내지 못했어요. 잠시 후 다시 시도해주세요 |
| `AUTH-008` | 429 | `CODE_ATTEMPT_EXCEEDED` | 인증 시도 횟수를 넘었어요. 코드를 다시 받아주세요 |
| `AUTH-009` | 400 | `CODE_MISMATCH` | 인증 코드가 맞지 않아요 |
| `AUTH-010` | 400 | `CODE_EXPIRED` | 인증 시간이 지났어요. 코드를 다시 받아주세요 |
| `AUTH-011` | 400 | `VERIFICATION_EXPIRED` | 인증이 만료되었어요. 이메일 인증을 다시 해주세요 |
| `AUTH-012` | 400 | `REQUIRED_TERMS_NOT_AGREED` | 필수 약관에 모두 동의해주세요* |
| `AUTH-013` | 400 | `RESET_LINK_INVALID` | 링크가 만료되었어요. 다시 요청해주세요 |
| `USER-001` | 403 | `PROFILE_REQUIRED` | 프로필을 먼저 설정해주세요 |
| `USER-002` | 400 | `NICKNAME_BANNED` | 사용할 수 없는 닉네임이에요 |
| `USER-003` | 409 | `NICKNAME_DUPLICATED` | 이미 사용 중인 닉네임이에요 |
| `USER-004` | 409 | `NICKNAME_CHANGE_TOO_SOON` | M월 D일부터 바꿀 수 있어요 |
| `USER-005` | 409 | `PROFILE_ALREADY_COMPLETED` | 이미 프로필을 설정했어요* |
| `USER-006` | 400 | `CURRENT_PASSWORD_MISMATCH` | 현재 비밀번호가 맞지 않아요 |
| `USER-007` | 409 | `WITHDRAW_BLOCKED_BY_PARTICIPATION` | 참가 중인 대회가 끝난 뒤 탈퇴할 수 있어요 |
| `USER-008` | 409 | `WITHDRAW_BLOCKED_BY_HOSTING` | 운영 중인 대회가 끝난 뒤 탈퇴할 수 있어요 |
| `CONTEST-001` | 404 | `CONTEST_NOT_FOUND` | 찾을 수 없는 대회예요 |
| `CONTEST-002` | 409 | `CONTEST_NOT_DRAFT` | 작성 중인 대회만 할 수 있어요* |
| `CONTEST-003` | 409 | `CONTEST_NOT_RECRUITING` | 모집 기간이 아니에요 |
| `CONTEST-004` | 409 | `BOOKMARK_LIMIT_EXCEEDED` | 찜은 100개까지 할 수 있어요 |
| `CONTEST-005` | 400 | `INVITE_CODE_MISMATCH` | 코드를 다시 확인해주세요 |
| `CONTEST-006` | 429 | `INVITE_CODE_LOCKED` | 입력 횟수를 넘었어요. 10분 후 다시 시도해주세요 |
| `CONTEST-007` | 409 | `DRAFT_LIMIT_EXCEEDED` | 작성 중인 대회는 5개까지 둘 수 있어요 |
| `CONTEST-008` | 409 | `ACTIVE_CONTEST_LIMIT_EXCEEDED` | 동시에 운영할 수 있는 대회는 3개까지예요 |
| `CONTEST-009` | 403 | `PUBLISH_RESTRICTED` | 수상을 정하지 않고 끝난 대회가 있어 M월 D일까지 새 대회를 게시할 수 없어요 |
| `CONTEST-010` | 409 | `FIELD_NOT_EDITABLE` | 대회가 시작돼 이 항목은 바꿀 수 없어요 |
| `CONTEST-011` | 409 | `CONTEST_CANCEL_NOT_ALLOWED` | 모집이 끝난 대회는 취소할 수 없어요* |
| `CONTEST-012` | 429 | `NOTICE_DAILY_LIMIT_EXCEEDED` | 공지는 하루 3회까지 보낼 수 있어요* |
| `CONTEST-013` | 409 | `NOTICE_NOT_ALLOWED` | 종료되거나 취소된 대회에는 공지를 쓸 수 없어요* |
| `CONTEST-014` | 409 | `RUBRIC_NOT_CONFIRMED` | 루브릭을 확정해야 게시할 수 있어요* |
| `APPLY-001` | 403 | `OWN_CONTEST` | 내가 연 대회에는 신청할 수 없어요 |
| `APPLY-002` | 403 | `APPLY_RESTRICTED` | 신청 제한 중이에요 (M월 D일 HH:MM까지) |
| `APPLY-003` | 403 | `INVITE_CODE_REQUIRED` | 초대 코드를 먼저 입력해주세요 |
| `APPLY-004` | 409 | `ALREADY_APPLIED` | 이미 신청한 대회예요 |
| `APPLY-005` | 403 | `DIVISION_NOT_ELIGIBLE` | 초보자 부문은 참가 경험 2회 이하만 신청할 수 있어요 |
| `APPLY-006` | 409 | `REAPPLY_BLOCKED` | 이 대회는 더 이상 신청할 수 없어요 |
| `APPLY-007` | 409 | `CAPACITY_FULL` | 정원이 마감되었어요 |
| `APPLY-008` | 400 | `PART_NOT_RECRUITED` | 이 대회가 모집하지 않는 파트예요 |
| `APPLY-009` | 404 | `APPLICATION_NOT_FOUND` | 이 대회에 신청한 내역이 없어요* |
| `APPLY-010` | 409 | `APPLICATION_CANCEL_NOT_ALLOWED` | 대회가 시작된 후에는 취소할 수 없어요 |
| `APPLY-011` | 409 | `WITHDRAW_NOT_ALLOWED` | 제출 마감 후에는 포기할 수 없어요 |
| `APPLY-012` | 409 | `PART_CHANGE_NOT_ALLOWED` | 지금은 참가 파트를 바꿀 수 없어요* |
| `APPLY-013` | 409 | `WITHDRAW_BEFORE_START` | 대회가 시작되기 전이에요. 팀 나가기를 이용해주세요* |
| `TEAM-001` | 404 | `TEAM_NOT_FOUND` | 찾을 수 없는 팀이에요* |
| `TEAM-002` | 409 | `TEAM_NAME_DUPLICATED` | 이 대회에 같은 이름의 팀이 있어요 |
| `TEAM-003` | 409 | `TEAM_FULL` | 팀 인원이 가득 찼어요 |
| `TEAM-004` | 409 | `ALREADY_TEAM_MEMBER` | 이미 우리 팀이에요 |
| `TEAM-005` | 409 | `ALREADY_INVITED` | 이미 초대한 사람이에요 |
| `TEAM-006` | 409 | `HOST_NOT_INVITABLE` | 주최자는 초대할 수 없어요 |
| `TEAM-007` | 409 | `INVITEE_ALREADY_APPLIED` | 이미 이 대회에 참가 중인 사람이에요 |
| `TEAM-008` | 404 | `INVITATION_NOT_FOUND` | 찾을 수 없는 초대예요* |
| `TEAM-009` | 409 | `INVITATION_NOT_PENDING` | 이미 처리된 초대예요* |
| `TEAM-010` | 409 | `ALREADY_PARTICIPATING` | 이미 이 대회에 참가 중이에요 |
| `TEAM-011` | 409 | `TEAM_MEMBER_LOCKED` | 모집이 마감된 뒤에는 팀원을 바꿀 수 없어요* |
| `TEAM-012` | 409 | `LEADER_CANNOT_LEAVE` | 팀장은 나갈 수 없어요. 팀을 없애려면 신청을 취소해주세요* |
| `TEAM-013` | 409 | `FORFEIT_NOT_ALLOWED` | 진행 중인 대회에서만 팀을 포기할 수 있어요* |
| `TEAM-014` | 409 | `TEAM_EDIT_NOT_ALLOWED` | 지금은 팀 정보를 바꿀 수 없어요* |
| `TEAM-015` | 409 | `MATCHING_RERUN_NOT_ALLOWED` | 다시 실행할 매칭이 없어요* |
| `SUB-001` | 403 | `PARTICIPATION_GIVEN_UP` | 포기한 대회에는 제출할 수 없어요 |
| `SUB-002` | 409 | `NOT_SUBMISSION_PERIOD` | 제출 기간이 아니에요 |
| `SUB-003` | 409 | `ROUND_CLOSED` | 이 회차는 마감되었어요 |
| `SUB-004` | 400 | `LINK_DUPLICATED` | 이미 추가한 링크예요 |
| `SUB-005` | 400 | `LINK_REQUIRED` | 링크를 1개 이상 추가해주세요 |
| `SUB-006` | 400 | `PART_LINK_REQUIRED` | 기획 링크를 1개 이상 추가해주세요 |
| `SUB-007` | 400 | `PART_NOT_IN_TEAM` | 우리 팀에 없는 파트예요* |
| `SUB-008` | 400 | `SERVICE_LINK_REQUIRED` | 서비스 링크를 입력해주세요* |
| `SUB-009` | 404 | `ROUND_NOT_FOUND` | 이 대회에 없는 회차예요* |
| `SUB-010` | 409 | `SAVE_IN_PROGRESS` | 저장하고 있어요. 잠시 후 다시 시도해주세요* |
| `FEEDBACK-001` | 403 | `REPORT_NOT_OPENED` | 결과 발표 후에 볼 수 있어요* |
| `FEEDBACK-002` | 404 | `REPORT_NOT_FOUND` | 최종 제출을 하지 않아 리포트가 없어요* |
| `FEEDBACK-003` | 409 | `ALREADY_RATED` | 이미 별점을 남겼어요* |
| `JUDGE-001` | 409 | `NOT_JUDGING_PERIOD` | 심사 기간이 아니에요* |
| `JUDGE-002` | 409 | `TEAM_NOT_JUDGEABLE` | 최종 제출한 팀만 심사할 수 있어요* |
| `JUDGE-003` | 409 | `REPORT_NOT_READY` | 리포트가 만들어진 뒤 검토할 수 있어요* |
| `JUDGE-004` | 400 | `AWARD_NAME_DUPLICATED` | 같은 이름의 수상 항목이 있어요* |
| `JUDGE-005` | 400 | `AWARD_TEAM_NOT_ELIGIBLE` | 최종 제출한 팀만 수상할 수 있어요* |
| `JUDGE-006` | 400 | `AWARD_TEAM_DUPLICATED` | 한 팀은 수상 항목 1개에만 넣을 수 있어요* |
| `JUDGE-007` | 409 | `AWARD_CLOSED` | 결과 발표 후에는 수상을 바꿀 수 없어요* |
| `JUDGE-008` | 400 | `AWARD_EMPTY` | 수상 항목을 추가하거나 수상 없음을 선택해주세요* |
| `INTEG-001` | 409 | `EXTERNAL_ACCOUNT_IN_USE` | 다른 사용자에게 연결된 계정이에요* |
| `INTEG-002` | 400 | `OAUTH_FAILED` | 계정을 연결하지 못했어요. 다시 시도해주세요* |
| `INTEG-003` | 404 | `ACCOUNT_LINK_NOT_FOUND` | 연결된 계정이 없어요* |
| `INTEG-004` | 403 | `INSTALLATION_NOT_OWNED` | 본인이 설치한 GitHub App만 등록할 수 있어요* |
| `INTEG-005` | 409 | `REPOSITORY_ALREADY_LINKED` | 이미 연동한 저장소예요* |
| `INTEG-006` | 401 | `WEBHOOK_SIGNATURE_INVALID` | 서명이 맞지 않아요* |
| `ANALYSIS-001` | 404 | `SNAPSHOT_NOT_FOUND` | 아직 수집된 산출물이 없어요* |
| `ANALYSIS-002` | 409 | `RECAPTURE_NOT_ALLOWED` | 수집에 실패한 산출물만 다시 수집할 수 있어요* |
| `SCORE-001` | 404 | `RUBRIC_NOT_FOUND` | 아직 루브릭이 없어요* |
| `SCORE-002` | 409 | `RUBRIC_LOCKED` | 모집이 시작돼 루브릭을 바꿀 수 없어요* |
| `SCORE-003` | 400 | `RUBRIC_INCOMPLETE` | 루브릭에 채우지 않은 항목이 있어요* |
| `SCORE-004` | 404 | `SCORE_NOT_FOUND` | 아직 채점 결과가 없어요* |
| `SCORE-005` | 409 | `SCORE_REVIEW_CLOSED` | 결과 발표 후에는 점수를 조정할 수 없어요* |
| `SCORE-006` | 403 | `SCORE_NOT_PUBLIC` | 채점 결과를 공개하지 않는 대회예요* |

## 부록 A. 설계와 다르게 적은 부분

패키지별 API·엔티티 엑셀의 항목을 옮기면서 이름이나 구조를 바꾼 곳입니다. 확정하면 엑셀도 같이 고쳐야 합니다.

| API | 엑셀 | 이 문서 | 이유 |
|---|---|---|---|
| USER-06 | `changedAt` | `agreedAt` | 엔티티 필드 이름과 맞춤 |
| USER-10 | 주최자 정보만 | `hostProfile`과 `metrics`로 나눔 | 기능정의서 F-10-01에 자동 지표 조회가 있음 |
| CONTEST-01 | `totalCount` | `myContestCount` | 무엇의 개수인지 드러나게 함 |
| CONTEST-02 | `topic` 필터 | `topicCategory` | 엔티티에서 `topic`은 주제 한 줄, 필터는 주제 분야 |
| CONTEST-09 | `templateId` | `templateType` | 템플릿이 테이블이 아니라 Enum |
| CONTEST-14 | 탭 3개 (종료·취소를 묶음) | 탭 4개 | 기능정의서 F-08-01이 4개 |
| APPLY-06 | `filter` | `tab` | CONTEST-14와 같은 이름을 씀 |
| SUB-02 | 409에 최신 제출물을 함께 응답 | 오류만 응답하고 SUB-01로 다시 조회 | 오류 본문 형식을 하나로 유지 |
| SUB-04 | 바뀐 항목 | 없음 | 내용을 저장하지 않아 알 수 없음 |
| FEEDBACK-01 | `status`에 '미제출' | `submitted` 추가 | `FeedbackStatus`에 미제출이 없음 |
| JUDGE-02 | 제출물과 이탈 기록 | 저장한 점수·메모 추가 | 다시 불러올 API가 없음 |
| SCORE-10 | `criterion` | `criterionId` | 이름 규칙(`~Id`)에 맞춤 |

협업 규약 6.4의 예시에는 `CONTEST-003`의 문구가 '모집 기간이 끝나 신청할 수 없어요.'로 적혀 있습니다. 이 문서는 기능정의서의 '모집 기간이 아니에요'를 따랐습니다. 모집 시작 전에도 나오는 오류이기 때문입니다.

## 부록 B. 정해야 할 것

| 번호 | 내용 | 영향을 받는 API |
|---|---|---|
| Q1 | 로그인 상태를 세션 쿠키로 줄지 토큰으로 줄지. 토큰이면 AUTH-01·AUTH-06 응답에 토큰 필드가 생김 | 로그인이 필요한 모든 API |
| Q2 | 운영자를 어떻게 확인할지. 엔티티에 운영자 역할이 없음 | TEAM-13, ANALYSIS-04, SCORE-10 |
| Q3 | 중간 피드백을 마감 때 자동으로 만들지, Figma처럼 요청할 때 만들지. 이 문서는 기능정의서(자동)를 따름 (Figma 대조 A-1) | SUB-01, SUB-02, SUB-05, FEEDBACK-01 |
| Q4 | 수상 항목을 주최자가 자유롭게 정할지, Figma처럼 정해진 세 가지로 할지. 이 문서는 기능정의서(자유)를 따름 (Figma 대조 A-2) | JUDGE-05, JUDGE-06 |
| Q5 | 찜을 토글 하나로 둘지 PUT/DELETE로 나눌지. 토글은 같은 요청이 두 번 가면 결과가 뒤집힘 | CONTEST-04 |
| Q6 | 미니 해커톤과 리디자인 챌린지 템플릿의 기본값 | CONTEST-08 |
| Q7 | 오류 번호와 `*` 표시 문구 확정 | 모든 API |
| Q8 | 링크 확인에 팀을 받을지, 로그인한 사용자면 모두 허용할지. 지금 경로로는 팀원인지 알 수 없음 | SUB-03 |
| Q9 | OAuth 콜백을 JSON으로 끝낼지, 프론트 화면으로 이동시킬지 | INTEG-03 |
| Q10 | 채점 결과를 참가자에게 공개할지 | SCORE-09 |
| Q11 | 관심 파트를 고른 뒤 다시 비울 수 있게 할지. PATCH에서 `null`은 '그대로 둠'이라 지금은 비울 수 없음 | USER-04 |
