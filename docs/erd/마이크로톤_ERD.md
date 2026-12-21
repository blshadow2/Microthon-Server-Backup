# 마이크로톤 ERD

- 표기: `||--o{` 1 : N (부모 필수) · `|o--o{` 1 : N (FK가 NULL 허용) · `||--o|` 1 : 1 · 관계 이름은 FK 속성
- 속성 설명의 `NULL` = 비어 있을 수 있음, `게시 시 필수` = 작성 중에는 비어 있어도 되고 게시할 때 필수
- 팀원은 별도 엔티티 없이 `Application`(신청 상태 = 팀 소속, teamId)으로 표현
- [확장] = 참여 기록·디자인 지표·루브릭 채점 (integration·analysis·scoring). 기능정의서의 'AI 채점 보류' 정책 변경 필요
- 원본: Micriothon 기능정의서.xlsx / 속성 상세·규칙은 `마이크로톤_기능별_구현계획.xlsx` 참고 (예상안, 서버 파트 확정 필요)

## 목차

- [전체 관계도](#전체-관계도)
- [확장 한눈에 보기 (연동·분석·채점)](#확장-한눈에-보기-연동분석채점)
- [auth · 인증](#auth--인증)
- [user · 사용자](#user--사용자)
- [contest · 대회](#contest--대회)
- [application · 참가 신청](#application--참가-신청)
- [team · 팀·매칭](#team--팀매칭)
- [submission · 결과물 제출](#submission--결과물-제출)
- [feedback · AI 피드백·리포트](#feedback--ai-피드백리포트)
- [integration · 외부 연동](#integration--외부-연동)
- [analysis · 산출물 분석](#analysis--산출물-분석)
- [scoring · 루브릭 채점](#scoring--루브릭-채점)
- [judging · 심사·결과](#judging--심사결과)
- [notification · 알림](#notification--알림)
- [common · 공통](#common--공통)

## 전체 관계도

엔티티 53개, FK 관계 84개. 키(PK·FK) 속성만 표시. User를 가리키는 FK 24개 중 선은 핵심 4개(Contest.hostId, Application.userId, Team.leaderId, HostProfile.userId)만 그리고 나머지는 FK 속성으로 표시. 모든 관계선은 패키지별 ERD에 있음

```mermaid
%%{init: {"er": {"layoutDirection": "LR"}}}%%
erDiagram
    EmailVerification {
        BIGINT id PK
    }
    MailSendQuota {
        BIGINT id PK
    }
    PasswordResetToken {
        BIGINT id PK
        BIGINT userId FK
    }
    LoginSession {
        BIGINT id PK
        BIGINT userId FK
    }
    User {
        BIGINT id PK
    }
    TermsAgreement {
        BIGINT id PK
        BIGINT userId FK, UK
    }
    HostProfile {
        BIGINT userId PK, FK
    }
    UserRestriction {
        BIGINT id PK
        BIGINT userId FK
        BIGINT causeContestId FK
    }
    Contest {
        BIGINT id PK
        BIGINT hostId FK
    }
    ContestPart {
        BIGINT id PK
        BIGINT contestId FK, UK
    }
    EvaluationCriterion {
        BIGINT id PK
        BIGINT contestId FK
    }
    Bookmark {
        BIGINT id PK
        BIGINT userId FK, UK
        BIGINT contestId FK
    }
    InviteCodeAccess {
        BIGINT id PK
        BIGINT userId FK, UK
        BIGINT contestId FK
    }
    ContestNotice {
        BIGINT id PK
        BIGINT contestId FK
    }
    Application {
        BIGINT id PK
        BIGINT contestId FK
        BIGINT userId FK
        BIGINT teamId FK
    }
    ApplicationCancelCount {
        BIGINT id PK
        BIGINT userId FK, UK
        BIGINT contestId FK
    }
    ParticipationResult {
        BIGINT id PK
        BIGINT userId FK, UK
        BIGINT contestId FK
    }
    Team {
        BIGINT id PK
        BIGINT contestId FK
        BIGINT leaderId FK
    }
    TeamInvitation {
        BIGINT id PK
        BIGINT teamId FK
        BIGINT inviterId FK
        BIGINT inviteeId FK
    }
    MatchingSlot {
        BIGINT id PK
        BIGINT teamId FK
    }
    TeamDeparture {
        BIGINT id PK
        BIGINT teamId FK
        BIGINT userId FK
    }
    Submission {
        BIGINT id PK
        BIGINT contestId FK
        BIGINT teamId FK, UK
        BIGINT lastSavedByUserId FK
    }
    SubmissionLink {
        BIGINT id PK
        BIGINT submissionId FK
    }
    SubmissionHistory {
        BIGINT id PK
        BIGINT submissionId FK
        BIGINT savedByUserId FK
    }
    Feedback {
        BIGINT id PK
        BIGINT contestId FK
        BIGINT teamId FK, UK
        BIGINT scoreRunId FK
    }
    FeedbackPart {
        BIGINT id PK
        BIGINT feedbackId FK, UK
    }
    LinkReadResult {
        BIGINT id PK
        BIGINT feedbackId FK
        BIGINT submissionLinkId FK
    }
    AiUsage {
        BIGINT contestId PK, FK
    }
    Rating {
        BIGINT id PK
        BIGINT contestId FK, UK
        BIGINT userId FK
    }
    FeedbackView {
        BIGINT id PK
        BIGINT userId FK, UK
        BIGINT contestId FK
    }
    AccountLink {
        BIGINT id PK
        BIGINT userId FK, UK
    }
    RepoInstallation {
        BIGINT id PK
        BIGINT teamId FK, UK
        BIGINT installedByUserId FK
    }
    PushEvent {
        BIGINT id PK
        BIGINT repoInstallationId FK
    }
    ArtifactSnapshot {
        BIGINT id PK
        BIGINT contestId FK
        BIGINT teamId FK, UK
        BIGINT submissionLinkId FK
    }
    ContributionStat {
        BIGINT id PK
        BIGINT snapshotId FK, UK
        BIGINT userId FK
    }
    ArtifactMetric {
        BIGINT id PK
        BIGINT snapshotId FK, UK
    }
    RubricTemplate {
        BIGINT id PK
    }
    Rubric {
        BIGINT id PK
        BIGINT contestId FK, UK
    }
    RubricCheckpoint {
        BIGINT id PK
        BIGINT rubricId FK
        BIGINT criterionId FK, UK
        BIGINT templateId FK
    }
    RubricLevel {
        BIGINT id PK
        BIGINT rubricId FK
        BIGINT criterionId FK, UK
    }
    ScoreRun {
        BIGINT id PK
        BIGINT contestId FK
        BIGINT teamId FK
        BIGINT rubricId FK
    }
    ScoreItem {
        BIGINT id PK
        BIGINT scoreRunId FK, UK
        BIGINT criterionId FK
    }
    ScoreReview {
        BIGINT id PK
        BIGINT scoreItemId FK
        BIGINT reviewerId FK
    }
    ScoreCalibration {
        BIGINT id PK
        BIGINT contestId FK, UK
        BIGINT criterionId FK
    }
    JudgeScore {
        BIGINT id PK
        BIGINT contestId FK, UK
        BIGINT teamId FK
    }
    JudgeScoreItem {
        BIGINT id PK
        BIGINT judgeScoreId FK, UK
        BIGINT criterionId FK
    }
    ReportReview {
        BIGINT id PK
        BIGINT contestId FK, UK
        BIGINT teamId FK
    }
    AwardCategory {
        BIGINT id PK
        BIGINT contestId FK
    }
    AwardTeam {
        BIGINT id PK
        BIGINT awardCategoryId FK, UK
        BIGINT teamId FK
    }
    AwardResult {
        BIGINT contestId PK, FK
    }
    EmailLog {
        BIGINT id PK
        BIGINT recipientUserId FK
        BIGINT contestId FK
    }
    ProcessStep {
        BIGINT id PK
        BIGINT contestId FK
    }
    BannedWord {
        BIGINT id PK
    }
    User ||--o| HostProfile : "userId"
    User ||--o{ Contest : "hostId"
    User ||--o{ Application : "userId"
    User ||--o{ Team : "leaderId"
    Contest ||--o{ UserRestriction : "causeContestId"
    Contest ||--o{ ContestPart : "contestId"
    Contest ||--o{ EvaluationCriterion : "contestId"
    Contest ||--o{ Bookmark : "contestId"
    Contest ||--o{ InviteCodeAccess : "contestId"
    Contest ||--o{ ContestNotice : "contestId"
    Contest ||--o{ Application : "contestId"
    Contest ||--o{ ApplicationCancelCount : "contestId"
    Contest ||--o{ ParticipationResult : "contestId"
    Contest ||--o{ Team : "contestId"
    Contest ||--o{ Submission : "contestId"
    Contest ||--o{ Feedback : "contestId"
    Contest ||--o| AiUsage : "contestId"
    Contest ||--o{ Rating : "contestId"
    Contest ||--o{ FeedbackView : "contestId"
    Contest ||--o{ ArtifactSnapshot : "contestId"
    Contest ||--o| Rubric : "contestId"
    Contest ||--o{ ScoreRun : "contestId"
    Contest ||--o{ ScoreCalibration : "contestId"
    Contest ||--o{ JudgeScore : "contestId"
    Contest ||--o{ ReportReview : "contestId"
    Contest ||--o{ AwardCategory : "contestId"
    Contest ||--o| AwardResult : "contestId"
    Contest |o--o{ EmailLog : "contestId"
    Contest ||--o{ ProcessStep : "contestId"
    EvaluationCriterion ||--o{ RubricCheckpoint : "criterionId"
    EvaluationCriterion ||--o{ RubricLevel : "criterionId"
    EvaluationCriterion ||--o{ ScoreItem : "criterionId"
    EvaluationCriterion ||--o{ ScoreCalibration : "criterionId"
    EvaluationCriterion ||--o{ JudgeScoreItem : "criterionId"
    Team |o--o{ Application : "teamId"
    Team ||--o{ TeamInvitation : "teamId"
    Team ||--o{ MatchingSlot : "teamId"
    Team ||--o{ TeamDeparture : "teamId"
    Team ||--o{ Submission : "teamId"
    Team ||--o{ Feedback : "teamId"
    Team ||--o{ RepoInstallation : "teamId"
    Team ||--o{ ArtifactSnapshot : "teamId"
    Team ||--o{ ScoreRun : "teamId"
    Team ||--o| JudgeScore : "teamId"
    Team ||--o| ReportReview : "teamId"
    Team ||--o{ AwardTeam : "teamId"
    Submission ||--o{ SubmissionLink : "submissionId"
    Submission ||--o{ SubmissionHistory : "submissionId"
    SubmissionLink ||--o{ LinkReadResult : "submissionLinkId"
    SubmissionLink ||--o{ ArtifactSnapshot : "submissionLinkId"
    Feedback ||--o{ FeedbackPart : "feedbackId"
    Feedback ||--o{ LinkReadResult : "feedbackId"
    RepoInstallation ||--o{ PushEvent : "repoInstallationId"
    ArtifactSnapshot ||--o{ ContributionStat : "snapshotId"
    ArtifactSnapshot ||--o{ ArtifactMetric : "snapshotId"
    RubricTemplate |o--o{ RubricCheckpoint : "templateId"
    Rubric ||--o{ RubricCheckpoint : "rubricId"
    Rubric ||--o{ RubricLevel : "rubricId"
    Rubric ||--o{ ScoreRun : "rubricId"
    ScoreRun |o--o{ Feedback : "scoreRunId"
    ScoreRun ||--o{ ScoreItem : "scoreRunId"
    ScoreItem ||--o{ ScoreReview : "scoreItemId"
    JudgeScore ||--o{ JudgeScoreItem : "judgeScoreId"
    AwardCategory ||--o{ AwardTeam : "awardCategoryId"
```

## 확장 한눈에 보기 (연동·분석·채점)

새로 추가한 integration·analysis·scoring 패키지와 기존 엔티티의 연결. 기존 엔티티는 PK만 표시

```mermaid
%%{init: {"er": {"layoutDirection": "LR"}}}%%
erDiagram
    AccountLink {
        BIGINT id PK
        BIGINT userId FK, UK
    }
    RepoInstallation {
        BIGINT id PK
        BIGINT teamId FK, UK
        BIGINT installedByUserId FK
    }
    PushEvent {
        BIGINT id PK
        BIGINT repoInstallationId FK
    }
    ArtifactSnapshot {
        BIGINT id PK
        BIGINT contestId FK
        BIGINT teamId FK, UK
        BIGINT submissionLinkId FK
    }
    ContributionStat {
        BIGINT id PK
        BIGINT snapshotId FK, UK
        BIGINT userId FK
    }
    ArtifactMetric {
        BIGINT id PK
        BIGINT snapshotId FK, UK
    }
    RubricTemplate {
        BIGINT id PK
    }
    Rubric {
        BIGINT id PK
        BIGINT contestId FK, UK
    }
    RubricCheckpoint {
        BIGINT id PK
        BIGINT rubricId FK
        BIGINT criterionId FK, UK
        BIGINT templateId FK
    }
    RubricLevel {
        BIGINT id PK
        BIGINT rubricId FK
        BIGINT criterionId FK, UK
    }
    ScoreRun {
        BIGINT id PK
        BIGINT contestId FK
        BIGINT teamId FK
        BIGINT rubricId FK
    }
    ScoreItem {
        BIGINT id PK
        BIGINT scoreRunId FK, UK
        BIGINT criterionId FK
    }
    ScoreReview {
        BIGINT id PK
        BIGINT scoreItemId FK
        BIGINT reviewerId FK
    }
    ScoreCalibration {
        BIGINT id PK
        BIGINT contestId FK, UK
        BIGINT criterionId FK
    }
    User {
        BIGINT id PK "사용자 (user 패키지)"
    }
    Contest {
        BIGINT id PK "대회 (contest 패키지)"
    }
    EvaluationCriterion {
        BIGINT id PK "평가 기준 (contest 패키지)"
    }
    Team {
        BIGINT id PK "팀 (team 패키지)"
    }
    SubmissionLink {
        BIGINT id PK "제출 링크 (submission 패키지)"
    }
    User ||--o{ AccountLink : "userId"
    User |o--o{ RepoInstallation : "installedByUserId"
    User |o--o{ ContributionStat : "userId"
    User ||--o{ ScoreReview : "reviewerId"
    Contest ||--o{ ArtifactSnapshot : "contestId"
    Contest ||--o| Rubric : "contestId"
    Contest ||--o{ ScoreRun : "contestId"
    Contest ||--o{ ScoreCalibration : "contestId"
    EvaluationCriterion ||--o{ RubricCheckpoint : "criterionId"
    EvaluationCriterion ||--o{ RubricLevel : "criterionId"
    EvaluationCriterion ||--o{ ScoreItem : "criterionId"
    EvaluationCriterion ||--o{ ScoreCalibration : "criterionId"
    Team ||--o{ RepoInstallation : "teamId"
    Team ||--o{ ArtifactSnapshot : "teamId"
    Team ||--o{ ScoreRun : "teamId"
    SubmissionLink ||--o{ ArtifactSnapshot : "submissionLinkId"
    RepoInstallation ||--o{ PushEvent : "repoInstallationId"
    ArtifactSnapshot ||--o{ ContributionStat : "snapshotId"
    ArtifactSnapshot ||--o{ ArtifactMetric : "snapshotId"
    RubricTemplate |o--o{ RubricCheckpoint : "templateId"
    Rubric ||--o{ RubricCheckpoint : "rubricId"
    Rubric ||--o{ RubricLevel : "rubricId"
    Rubric ||--o{ ScoreRun : "rubricId"
    ScoreRun ||--o{ ScoreItem : "scoreRunId"
    ScoreItem ||--o{ ScoreReview : "scoreItemId"
    Feedback {
        BIGINT id PK "피드백·리포트 (feedback 패키지)"
        BIGINT scoreRunId FK "채점 실행 · NULL"
    }
    ScoreRun |o--o{ Feedback : "scoreRunId"
```

## auth · 인증

로그인·로그아웃, 로그인 유지, 회원가입 이메일 인증, 비밀번호 재설정, 연속 실패 잠금. 이 패키지가 참조하는 다른 패키지 엔티티는 PK만 표시

```mermaid
erDiagram
    EmailVerification {
        BIGINT id PK "ID"
        VARCHAR(64) email "이메일"
        CHAR(6) code "인증 코드"
        DATETIME issuedAt "발급 시각"
        DATETIME expiresAt "만료 시각"
        INT failedCount "틀린 횟수"
        BOOLEAN invalidated "무효 여부"
        DATETIME verifiedAt "인증 완료 시각 · NULL"
        DATETIME verifiedExpiresAt "인증 완료 유효 시각 · NULL"
    }
    MailSendQuota {
        BIGINT id PK "ID"
        VARCHAR(64) email UK "이메일"
        ENUM(MailPurpose) purpose "용도"
        DATE sendDate "날짜"
        INT sendCount "당일 발송 횟수"
        DATETIME lastSentAt "마지막 발송 시각"
    }
    PasswordResetToken {
        BIGINT id PK "ID"
        BIGINT userId FK "사용자"
        VARCHAR(64) email "이메일"
        VARCHAR(64) tokenHash UK "링크 토큰 해시"
        DATETIME issuedAt "발급 시각"
        DATETIME expiresAt "만료 시각"
        DATETIME usedAt "사용 시각 · NULL"
        BOOLEAN invalidated "무효 여부"
    }
    LoginSession {
        BIGINT id PK "ID"
        BIGINT userId FK "사용자"
        VARCHAR(64) tokenHash UK "세션·토큰 해시"
        BOOLEAN keepLoggedIn "로그인 유지"
        DATETIME lastAccessedAt "마지막 접속 시각"
        DATETIME expiresAt "만료 시각"
        VARCHAR(255) userAgent "기기 정보 · NULL"
        DATETIME createdAt "로그인 시각"
        DATETIME revokedAt "만료 처리 시각 · NULL"
    }
    User {
        BIGINT id PK "사용자 (user 패키지)"
    }
    User ||--o{ PasswordResetToken : "userId"
    User ||--o{ LoginSession : "userId"
```

## user · 사용자

계정·프로필, 약관 동의, 주최자 정보, 참가·완주 기록 조회, 신청·게시 제한, 회원 탈퇴. 이 패키지가 참조하는 다른 패키지 엔티티는 PK만 표시

```mermaid
erDiagram
    User {
        BIGINT id PK "ID"
        VARCHAR(64) email UK "이메일"
        VARCHAR(100) passwordHash "비밀번호 해시"
        ENUM(UserStatus) status "계정 상태"
        VARCHAR(12) nickname UK "닉네임 · NULL"
        DATETIME nicknameChangedAt "닉네임 변경 시각 · NULL"
        INT experienceLevel "경험 수준 · NULL"
        ENUM(Part) interestPart "관심 파트 · NULL"
        VARCHAR(50) bio "한 줄 소개 · NULL"
        BOOLEAN profileCompleted "프로필 설정 완료"
        INT loginFailCount "연속 로그인 실패 횟수"
        DATETIME loginLockedUntil "로그인 차단 해제 시각 · NULL"
        DATETIME passwordChangedAt "비밀번호 변경 시각 · NULL"
        DATETIME profileUpdatedAt "프로필 수정 시각 · NULL"
        DATETIME createdAt "가입 시각"
        DATETIME withdrawnAt "탈퇴 시각 · NULL"
    }
    TermsAgreement {
        BIGINT id PK "ID"
        BIGINT userId FK, UK "사용자"
        ENUM(TermsType) termsType "약관 종류"
        BOOLEAN agreed "동의 여부"
        DATETIME agreedAt "동의·변경 시각"
    }
    HostProfile {
        BIGINT userId PK, FK "사용자"
        ENUM(HostType) hostType "주최 유형"
        VARCHAR(30) orgName "단체명 · NULL"
        VARCHAR(100) intro "한 줄 소개 · NULL"
        VARCHAR(500) link "외부 링크 · NULL"
        DATETIME createdAt "입력 시각"
        DATETIME updatedAt "수정 시각"
    }
    UserRestriction {
        BIGINT id PK "ID"
        BIGINT userId FK "사용자"
        ENUM(RestrictionType) type "제한 종류"
        DATETIME startedAt "시작 시각"
        DATETIME endsAt "끝나는 시각"
        BIGINT causeContestId FK "원인 대회"
    }
    Contest {
        BIGINT id PK "대회 (contest 패키지)"
    }
    User ||--o{ TermsAgreement : "userId"
    User ||--o| HostProfile : "userId"
    User ||--o{ UserRestriction : "userId"
    Contest ||--o{ UserRestriction : "causeContestId"
```

## contest · 대회

대회 조회(홈·목록·상세), 찜, 초대 코드, 개설(템플릿·작성·게시), 운영(수정·취소·공지), 상태 전환. 이 패키지가 참조하는 다른 패키지 엔티티는 PK만 표시

```mermaid
erDiagram
    Contest {
        BIGINT id PK "ID"
        BIGINT hostId FK "주최자"
        ENUM(ContestStatus) status "대회 상태"
        ENUM(TemplateType) templateType "템플릿 · NULL"
        VARCHAR(50) name "대회 이름 · 게시 시 필수"
        VARCHAR(50) topic "대회 주제 · 게시 시 필수"
        ENUM(TopicCategory) topicCategory "주제 분야 · 게시 시 필수"
        ENUM(OutputType) outputType "결과물 형태 · 게시 시 필수"
        TEXT intro "대회 소개 · NULL"
        VARCHAR(500) submissionNotice "제출 시 유의사항 · NULL"
        ENUM(Division) division "부문 · 게시 시 필수"
        INT maxParticipants "최대 참가 인원 · 게시 시 필수"
        INT teamMaxSize "팀 최대 인원 · 게시 시 필수"
        INT teamMinSize "팀 최소 인원 · 게시 시 필수"
        ENUM(Visibility) visibility "공개 범위 · 게시 시 필수"
        CHAR(6) inviteCode UK "초대 코드 · NULL"
        BOOLEAN startOnPublish "게시 즉시 모집 시작"
        DATETIME recruitStartAt "모집 시작 · 게시 시 필수"
        DATETIME recruitEndAt "모집 마감 (= 대회 시작) · 게시 시 필수"
        INT midCheckCount "중간 점검 횟수"
        DATETIME midCheck1EndAt "중간 점검 1 마감 · NULL"
        DATETIME midCheck2EndAt "중간 점검 2 마감 · NULL"
        DATETIME submitEndAt "제출 마감 · 게시 시 필수"
        DATETIME resultAnnounceAt "결과 발표 일시 · 게시 시 필수"
        INT applicantCount "신청 인원"
        DATETIME publishedAt "게시 시각 · NULL"
        DATETIME lastEditedAt "게시 후 마지막 수정 시각 · NULL"
        ENUM(ContestCancelType) cancelType "취소 유형 · NULL"
        VARCHAR(200) cancelReason "취소 사유 · NULL"
        DATETIME canceledAt "취소 시각 · NULL"
        BOOLEAN aiScoringEnabled "AI 채점 사용"
        ENUM(ScoreVisibility) scoreVisibility "점수 공개 범위"
        DATETIME createdAt "생성 시각"
        DATETIME updatedAt "수정 시각"
    }
    ContestPart {
        BIGINT id PK "ID"
        BIGINT contestId FK, UK "대회"
        ENUM(Part) part "파트"
        INT recruitCount "파트별 모집 인원 · NULL"
    }
    EvaluationCriterion {
        BIGINT id PK "ID"
        BIGINT contestId FK "대회"
        VARCHAR(20) name "기준 이름"
        VARCHAR(200) description "설명"
        INT maxScore "배점"
        INT sortOrder "순서"
    }
    Bookmark {
        BIGINT id PK "ID"
        BIGINT userId FK, UK "사용자"
        BIGINT contestId FK "대회"
        DATETIME createdAt "찜한 시각"
    }
    InviteCodeAccess {
        BIGINT id PK "ID"
        BIGINT userId FK, UK "사용자"
        BIGINT contestId FK "대회"
        DATETIME passedAt "통과 시각 · NULL"
        INT failCount "연속 오류 횟수"
        DATETIME lockedUntil "차단 해제 시각 · NULL"
    }
    ContestNotice {
        BIGINT id PK "ID"
        BIGINT contestId FK "대회"
        VARCHAR(500) content "공지 내용"
        DATETIME createdAt "작성 시각"
    }
    User {
        BIGINT id PK "사용자 (user 패키지)"
    }
    User ||--o{ Contest : "hostId"
    User ||--o{ Bookmark : "userId"
    User ||--o{ InviteCodeAccess : "userId"
    Contest ||--o{ ContestPart : "contestId"
    Contest ||--o{ EvaluationCriterion : "contestId"
    Contest ||--o{ Bookmark : "contestId"
    Contest ||--o{ InviteCodeAccess : "contestId"
    Contest ||--o{ ContestNotice : "contestId"
```

## application · 참가 신청

혼자 신청, 신청 내역·파트 변경·취소, 중도 포기, 완주 판정, 참여 내역, 신청자 표. 이 패키지가 참조하는 다른 패키지 엔티티는 PK만 표시

```mermaid
erDiagram
    Application {
        BIGINT id PK "ID"
        BIGINT contestId FK "대회"
        BIGINT userId FK "사용자"
        ENUM(ApplyType) applyType "신청 방식"
        ENUM(Part) part "참가 파트"
        ENUM(ApplicationStatus) status "신청 상태"
        BIGINT teamId FK "팀 · NULL"
        ENUM(JoinType) joinType "합류 방식 · NULL"
        DATETIME joinedAt "합류 시각 · NULL"
        INT experienceLevelAtApply "신청 시 경험 수준"
        DATETIME appliedAt "신청 시각"
        DATETIME partChangedAt "파트 변경 시각 · NULL"
        BOOLEAN departurePartChangeUsed "이탈 팀 파트 변경 사용"
        ENUM(ApplicationCancelType) cancelType "취소 유형 · NULL"
        DATETIME canceledAt "취소 시각 · NULL"
        ENUM(WithdrawReason) withdrawReason "중도 포기 사유 · NULL"
        DATETIME withdrawnAt "중도 포기 시각 · NULL"
    }
    ApplicationCancelCount {
        BIGINT id PK "ID"
        BIGINT userId FK, UK "사용자"
        BIGINT contestId FK "대회"
        INT selfCancelCount "직접 취소 횟수"
    }
    ParticipationResult {
        BIGINT id PK "ID"
        BIGINT userId FK, UK "사용자"
        BIGINT contestId FK "대회"
        ENUM(ParticipationResultType) result "결과"
        ENUM(NotCompletedReason) notCompletedReason "미완주 사유 · NULL"
        DATETIME decidedAt "판정 시각"
    }
    User {
        BIGINT id PK "사용자 (user 패키지)"
    }
    Contest {
        BIGINT id PK "대회 (contest 패키지)"
    }
    Team {
        BIGINT id PK "팀 (team 패키지)"
    }
    User ||--o{ Application : "userId"
    User ||--o{ ApplicationCancelCount : "userId"
    User ||--o{ ParticipationResult : "userId"
    Contest ||--o{ Application : "contestId"
    Contest ||--o{ ApplicationCancelCount : "contestId"
    Contest ||--o{ ParticipationResult : "contestId"
    Team |o--o{ Application : "teamId"
```

## team · 팀·매칭

팀 만들기, 초대, 매칭 자리, 팀원 변경, 팀 포기, 팀 매칭 알고리즘, 팀 현황. 이 패키지가 참조하는 다른 패키지 엔티티는 PK만 표시

```mermaid
erDiagram
    Team {
        BIGINT id PK "ID"
        BIGINT contestId FK "대회"
        VARCHAR(20) name UK "팀 이름"
        BIGINT leaderId FK "팀장"
        ENUM(TeamCreateType) createType "생성 방식"
        ENUM(TeamStatus) status "팀 상태"
        VARCHAR(200) contactLink "팀 연락 링크 · NULL"
        ENUM(ForfeitReason) forfeitReason "팀 포기 사유 · NULL"
        DATETIME forfeitedAt "팀 포기 시각 · NULL"
        DATETIME createdAt "만든 시각"
    }
    TeamInvitation {
        BIGINT id PK "ID"
        BIGINT teamId FK "팀"
        BIGINT inviterId FK "보낸 사람"
        BIGINT inviteeId FK "받는 사람"
        ENUM(InvitationStatus) status "초대 상태"
        DATETIME sentAt "보낸 시각"
        DATETIME respondedAt "처리 시각 · NULL"
    }
    MatchingSlot {
        BIGINT id PK "ID"
        BIGINT teamId FK "팀"
        ENUM(Part) part "파트"
        INT count "인원"
        INT sortOrder "순서"
        INT filledCount "채운 인원"
    }
    TeamDeparture {
        BIGINT id PK "ID"
        BIGINT teamId FK "팀"
        BIGINT userId FK "사용자"
        ENUM(Part) part "파트"
        DATETIME departedAt "이탈 시각"
    }
    User {
        BIGINT id PK "사용자 (user 패키지)"
    }
    Contest {
        BIGINT id PK "대회 (contest 패키지)"
    }
    User ||--o{ Team : "leaderId"
    User ||--o{ TeamInvitation : "inviteeId"
    User ||--o{ TeamInvitation : "inviterId"
    User ||--o{ TeamDeparture : "userId"
    Contest ||--o{ Team : "contestId"
    Team ||--o{ TeamInvitation : "teamId"
    Team ||--o{ MatchingSlot : "teamId"
    Team ||--o{ TeamDeparture : "teamId"
```

## submission · 결과물 제출

회차별 제출물 저장·수정(버전), 링크 확인, 수정 기록, 제출 현황. 이 패키지가 참조하는 다른 패키지 엔티티는 PK만 표시

```mermaid
erDiagram
    Submission {
        BIGINT id PK "ID"
        BIGINT contestId FK "대회"
        BIGINT teamId FK, UK "팀"
        ENUM(Round) round "회차"
        ENUM(SubmissionStatus) status "제출 상태"
        VARCHAR(500) serviceLink "서비스 링크 · NULL"
        ENUM(LinkCheckStatus) serviceLinkStatus "서비스 링크 확인 결과 · NULL"
        DATETIME serviceLinkCheckedAt "서비스 링크 확인 시각 · NULL"
        VARCHAR(300) usageGuide "사용 안내 · NULL"
        VARCHAR(300) summary "한 줄 소개 · NULL"
        DATETIME firstSubmittedAt "처음 제출 시각 · NULL"
        DATETIME lastSavedAt "마지막 저장 시각 · NULL"
        BIGINT lastSavedByUserId FK "마지막 저장한 사람 · NULL"
        INT version "버전 번호"
        DATETIME lockedAt "잠금 시각 · NULL"
    }
    SubmissionLink {
        BIGINT id PK "ID"
        BIGINT submissionId FK "제출물"
        ENUM(Part) part "파트"
        VARCHAR(500) url "주소"
        VARCHAR(30) name "링크 이름 · NULL"
        ENUM(LinkType) linkType "링크 종류"
        BOOLEAN aiReadable "AI 읽기 가능 여부 · NULL"
        DATETIME checkedAt "확인 시각 · NULL"
        INT sortOrder "순서"
    }
    SubmissionHistory {
        BIGINT id PK "ID"
        BIGINT submissionId FK "제출물"
        DATETIME savedAt "저장 시각"
        BIGINT savedByUserId FK "저장한 사람"
    }
    User {
        BIGINT id PK "사용자 (user 패키지)"
    }
    Contest {
        BIGINT id PK "대회 (contest 패키지)"
    }
    Team {
        BIGINT id PK "팀 (team 패키지)"
    }
    User |o--o{ Submission : "lastSavedByUserId"
    User ||--o{ SubmissionHistory : "savedByUserId"
    Contest ||--o{ Submission : "contestId"
    Team ||--o{ Submission : "teamId"
    Submission ||--o{ SubmissionLink : "submissionId"
    Submission ||--o{ SubmissionHistory : "submissionId"
```

## feedback · AI 피드백·리포트

중간 피드백, 최종 리포트, 링크 내용 읽기, AI 생성·재시도·사용량, 별점, 열람 기록. 이 패키지가 참조하는 다른 패키지 엔티티는 PK만 표시

```mermaid
erDiagram
    Feedback {
        BIGINT id PK "ID"
        BIGINT contestId FK "대회"
        BIGINT teamId FK, UK "팀"
        ENUM(Round) round "회차"
        ENUM(FeedbackStatus) status "생성 상태"
        JSON resultJson "최종 리포트 원본 · NULL"
        BIGINT scoreRunId FK "채점 실행 · NULL"
        VARCHAR(50) model "AI 모델 이름·버전 · NULL"
        INT attemptCount "시도 횟수"
        DATETIME requestedAt "생성 요청 시각"
        DATETIME generatedAt "생성 시각 · NULL"
    }
    FeedbackPart {
        BIGINT id PK "ID"
        BIGINT feedbackId FK, UK "피드백"
        ENUM(Part) part "파트"
        ENUM(FeedbackPartStatus) status "상태"
        JSON resultJson "피드백 원본 · NULL"
    }
    LinkReadResult {
        BIGINT id PK "ID"
        BIGINT feedbackId FK "피드백"
        BIGINT submissionLinkId FK "제출 링크"
        ENUM(ReadStatus) readStatus "읽기 결과"
        INT readLength "읽은 분량 · NULL"
        DATETIME readAt "읽은 시각"
    }
    AiUsage {
        BIGINT contestId PK, FK "대회"
        INT generateCount "생성 횟수"
        INT failCount "실패 횟수"
        BIGINT inputTokens "입력 사용량"
        BIGINT outputTokens "출력 사용량"
        DATETIME updatedAt "갱신 시각"
    }
    Rating {
        BIGINT id PK "ID"
        BIGINT contestId FK, UK "대회"
        BIGINT userId FK "사용자"
        INT score "별점"
        DATETIME createdAt "입력 시각"
    }
    FeedbackView {
        BIGINT id PK "ID"
        BIGINT userId FK, UK "사용자"
        BIGINT contestId FK "대회"
        ENUM(Round) viewType "종류"
        DATETIME firstViewedAt "처음 연 시각"
    }
    User {
        BIGINT id PK "사용자 (user 패키지)"
    }
    Contest {
        BIGINT id PK "대회 (contest 패키지)"
    }
    Team {
        BIGINT id PK "팀 (team 패키지)"
    }
    SubmissionLink {
        BIGINT id PK "제출 링크 (submission 패키지)"
    }
    ScoreRun {
        BIGINT id PK "채점 실행 (scoring 패키지)"
    }
    User ||--o{ Rating : "userId"
    User ||--o{ FeedbackView : "userId"
    Contest ||--o{ Feedback : "contestId"
    Contest ||--o| AiUsage : "contestId"
    Contest ||--o{ Rating : "contestId"
    Contest ||--o{ FeedbackView : "contestId"
    Team ||--o{ Feedback : "teamId"
    SubmissionLink ||--o{ LinkReadResult : "submissionLinkId"
    Feedback ||--o{ FeedbackPart : "feedbackId"
    Feedback ||--o{ LinkReadResult : "feedbackId"
    ScoreRun |o--o{ Feedback : "scoreRunId"
```

## integration · 외부 연동

[확장] GitHub·Figma 계정 연결(OAuth), GitHub App 저장소 연동, push 웹훅 수신. 이 패키지가 참조하는 다른 패키지 엔티티는 PK만 표시

```mermaid
erDiagram
    AccountLink {
        BIGINT id PK "ID"
        BIGINT userId FK, UK "사용자"
        ENUM(Provider) provider "서비스"
        VARCHAR(64) externalId UK "외부 사용자 ID"
        VARCHAR(100) login "외부 로그인 이름"
        VARCHAR(2000) accessTokenEnc "액세스 토큰(암호화) · NULL"
        VARCHAR(2000) refreshTokenEnc "갱신 토큰(암호화) · NULL"
        DATETIME tokenExpiresAt "토큰 만료 시각 · NULL"
        ENUM(AccountLinkStatus) status "상태"
        DATETIME linkedAt "연결 시각"
        DATETIME updatedAt "수정 시각"
    }
    RepoInstallation {
        BIGINT id PK "ID"
        BIGINT teamId FK, UK "팀"
        BIGINT installationId "App 설치 ID"
        BIGINT repoId "저장소 ID"
        VARCHAR(200) repoFullName "저장소 이름"
        ENUM(InstallationStatus) status "상태"
        BIGINT installedByUserId FK "등록한 사람 · NULL"
        DATETIME installedAt "등록 시각"
        DATETIME removedAt "해제 시각 · NULL"
    }
    PushEvent {
        BIGINT id PK "ID"
        BIGINT repoInstallationId FK "저장소 연동"
        VARCHAR(64) deliveryId UK "웹훅 전달 ID"
        VARCHAR(255) ref "브랜치"
        CHAR(40) beforeSha "이전 커밋"
        CHAR(40) afterSha "이후 커밋"
        VARCHAR(100) pusherLogin "push한 계정"
        INT commitCount "커밋 수"
        BOOLEAN forced "강제 push"
        DATETIME receivedAt "받은 시각"
    }
    User {
        BIGINT id PK "사용자 (user 패키지)"
    }
    Team {
        BIGINT id PK "팀 (team 패키지)"
    }
    User ||--o{ AccountLink : "userId"
    User |o--o{ RepoInstallation : "installedByUserId"
    Team ||--o{ RepoInstallation : "teamId"
    RepoInstallation ||--o{ PushEvent : "repoInstallationId"
```

## analysis · 산출물 분석

[확장] 회차 마감 스냅샷, 팀원별 참여 기록, 코드·디자인 규칙 지표. 이 패키지가 참조하는 다른 패키지 엔티티는 PK만 표시

```mermaid
erDiagram
    ArtifactSnapshot {
        BIGINT id PK "ID"
        BIGINT contestId FK "대회"
        BIGINT teamId FK, UK "팀"
        ENUM(Round) round "회차"
        BIGINT submissionLinkId FK "제출 링크"
        ENUM(SnapshotSourceType) sourceType "자료 종류"
        VARCHAR(200) sourceRef "자료 식별자"
        VARCHAR(100) versionRef "버전 · NULL"
        ENUM(SnapshotStatus) status "수집 상태"
        VARCHAR(500) storagePath "보관 위치 · NULL"
        INT contentSize "분량 · NULL"
        DATETIME capturedAt "수집 시각 · NULL"
    }
    ContributionStat {
        BIGINT id PK "ID"
        BIGINT snapshotId FK, UK "스냅샷"
        BIGINT userId FK "사용자 · NULL"
        VARCHAR(100) externalLogin "외부 계정"
        DATETIME periodStartAt "집계 시작"
        DATETIME periodEndAt "집계 끝"
        INT commitCount "커밋 수"
        INT additions "추가 줄 수"
        INT deletions "삭제 줄 수"
        INT activeDays "활동한 날 수"
        INT prCount "PR 수"
        INT reviewCount "리뷰 수"
        INT designVersionCount "디자인 수정 횟수"
        VARCHAR(300) excludedNote "제외 설명 · NULL"
    }
    ArtifactMetric {
        BIGINT id PK "ID"
        BIGINT snapshotId FK, UK "스냅샷"
        VARCHAR(50) metricKey "지표 키"
        DECIMAL value "값"
        VARCHAR(20) unit "단위 · NULL"
        JSON detailJson "계산 근거 · NULL"
        DATETIME computedAt "계산 시각"
    }
    User {
        BIGINT id PK "사용자 (user 패키지)"
    }
    Contest {
        BIGINT id PK "대회 (contest 패키지)"
    }
    Team {
        BIGINT id PK "팀 (team 패키지)"
    }
    SubmissionLink {
        BIGINT id PK "제출 링크 (submission 패키지)"
    }
    User |o--o{ ContributionStat : "userId"
    Contest ||--o{ ArtifactSnapshot : "contestId"
    Team ||--o{ ArtifactSnapshot : "teamId"
    SubmissionLink ||--o{ ArtifactSnapshot : "submissionLinkId"
    ArtifactSnapshot ||--o{ ContributionStat : "snapshotId"
    ArtifactSnapshot ||--o{ ArtifactMetric : "snapshotId"
```

## scoring · 루브릭 채점

[확장] 기본 루브릭, 대회 루브릭 작성·확정, AI 채점, 주최자 검토, 보정. 이 패키지가 참조하는 다른 패키지 엔티티는 PK만 표시

```mermaid
erDiagram
    RubricTemplate {
        BIGINT id PK "ID"
        VARCHAR(50) code UK "템플릿 코드"
        VARCHAR(20) name "기준 이름"
        VARCHAR(200) description "설명"
        VARCHAR(100) applicableParts "적용 파트"
        JSON contentJson "체크포인트·단계 기본값"
        INT version "버전"
        BOOLEAN active "사용 여부"
    }
    Rubric {
        BIGINT id PK "ID"
        BIGINT contestId FK, UK "대회"
        ENUM(RubricStatus) status "상태"
        INT version "버전"
        VARCHAR(50) draftModel "초안 생성 모델 · NULL"
        DATETIME confirmedAt "확정 시각 · NULL"
        DATETIME lockedAt "잠금 시각 · NULL"
        DATETIME updatedAt "수정 시각"
    }
    RubricCheckpoint {
        BIGINT id PK "ID"
        BIGINT rubricId FK "루브릭"
        BIGINT criterionId FK, UK "평가 기준"
        VARCHAR(10) code "코드"
        VARCHAR(200) text "체크포인트 문장"
        ENUM(CheckpointJudge) judgeType "판정 주체"
        VARCHAR(50) ruleKey "지표 키 · NULL"
        VARCHAR(50) ruleThreshold "기준값 · NULL"
        VARCHAR(100) evidenceSources "근거 자료"
        ENUM(RubricSource) source "출처"
        BIGINT templateId FK "기본 루브릭 · NULL"
        INT sortOrder "순서"
    }
    RubricLevel {
        BIGINT id PK "ID"
        BIGINT rubricId FK "루브릭"
        BIGINT criterionId FK, UK "평가 기준"
        INT level "단계"
        VARCHAR(300) descriptor "기술문"
        VARCHAR(200) conditionExpr "체크포인트 조건"
    }
    ScoreRun {
        BIGINT id PK "ID"
        BIGINT contestId FK "대회"
        BIGINT teamId FK "팀"
        ENUM(Round) round "회차"
        BIGINT rubricId FK "루브릭"
        INT rubricVersion "루브릭 버전"
        VARCHAR(50) model "AI 모델"
        VARCHAR(20) promptVersion "프롬프트 버전"
        ENUM(ScoreRunStatus) status "상태"
        DECIMAL aiTotalScore "총점 · NULL"
        DATETIME startedAt "시작 시각"
        DATETIME finishedAt "끝난 시각 · NULL"
    }
    ScoreItem {
        BIGINT id PK "ID"
        BIGINT scoreRunId FK, UK "채점 실행"
        BIGINT criterionId FK "평가 기준"
        INT level "단계 · NULL"
        DECIMAL aiScore "점수 · NULL"
        JSON checkpointJson "체크포인트 판정"
        JSON runLevelsJson "실행별 단계"
        VARCHAR(500) rationale "판단 이유 · NULL"
        ENUM(Confidence) confidence "신뢰도"
        BOOLEAN withheld "보류"
        ENUM(ScoreReviewStatus) reviewStatus "검토 상태"
    }
    ScoreReview {
        BIGINT id PK "ID"
        BIGINT scoreItemId FK "기준별 채점"
        BIGINT reviewerId FK "검토한 사람"
        ENUM(ReviewAction) action "처리"
        INT beforeLevel "조정 전 단계 · NULL"
        INT afterLevel "조정 후 단계 · NULL"
        VARCHAR(300) reason "사유 · NULL"
        DATETIME reviewedAt "검토 시각"
    }
    ScoreCalibration {
        BIGINT id PK "ID"
        BIGINT contestId FK, UK "대회"
        BIGINT criterionId FK "평가 기준"
        INT sampleCount "표본 수"
        DECIMAL exactAgreement "정확 일치율"
        DECIMAL adjacentAgreement "1단계 이내 일치율"
        DATETIME computedAt "계산 시각"
    }
    User {
        BIGINT id PK "사용자 (user 패키지)"
    }
    Contest {
        BIGINT id PK "대회 (contest 패키지)"
    }
    EvaluationCriterion {
        BIGINT id PK "평가 기준 (contest 패키지)"
    }
    Team {
        BIGINT id PK "팀 (team 패키지)"
    }
    User ||--o{ ScoreReview : "reviewerId"
    Contest ||--o| Rubric : "contestId"
    Contest ||--o{ ScoreRun : "contestId"
    Contest ||--o{ ScoreCalibration : "contestId"
    EvaluationCriterion ||--o{ RubricCheckpoint : "criterionId"
    EvaluationCriterion ||--o{ RubricLevel : "criterionId"
    EvaluationCriterion ||--o{ ScoreItem : "criterionId"
    EvaluationCriterion ||--o{ ScoreCalibration : "criterionId"
    Team ||--o{ ScoreRun : "teamId"
    RubricTemplate |o--o{ RubricCheckpoint : "templateId"
    Rubric ||--o{ RubricCheckpoint : "rubricId"
    Rubric ||--o{ RubricLevel : "rubricId"
    Rubric ||--o{ ScoreRun : "rubricId"
    ScoreRun ||--o{ ScoreItem : "scoreRunId"
    ScoreItem ||--o{ ScoreReview : "scoreItemId"
```

## judging · 심사·결과

심사 목록·점수·메모, 리포트 검토, 수상 항목·팀 지정·확정, 결과 발표. 이 패키지가 참조하는 다른 패키지 엔티티는 PK만 표시

```mermaid
erDiagram
    JudgeScore {
        BIGINT id PK "ID"
        BIGINT contestId FK, UK "대회"
        BIGINT teamId FK "팀"
        INT totalScore "합계"
        VARCHAR(500) memo "심사 메모 · NULL"
        DATETIME updatedAt "마지막 수정 시각"
    }
    JudgeScoreItem {
        BIGINT id PK "ID"
        BIGINT judgeScoreId FK, UK "심사 점수"
        BIGINT criterionId FK "평가 기준"
        INT score "점수"
    }
    ReportReview {
        BIGINT id PK "ID"
        BIGINT contestId FK, UK "대회"
        BIGINT teamId FK "팀"
        DATETIME reviewedAt "검토 시각"
    }
    AwardCategory {
        BIGINT id PK "ID"
        BIGINT contestId FK "대회"
        VARCHAR(20) name "수상명"
        INT teamCount "수상 팀 수"
        INT sortOrder "순서"
    }
    AwardTeam {
        BIGINT id PK "ID"
        BIGINT awardCategoryId FK, UK "수상 항목"
        BIGINT teamId FK "팀"
    }
    AwardResult {
        BIGINT contestId PK, FK "대회"
        ENUM(AwardResultType) resultType "결과 유형 · NULL"
        BOOLEAN confirmed "확정 여부"
        DATETIME confirmedAt "확정 시각 · NULL"
        DATETIME announcedAt "발표 처리 시각 · NULL"
    }
    Contest {
        BIGINT id PK "대회 (contest 패키지)"
    }
    EvaluationCriterion {
        BIGINT id PK "평가 기준 (contest 패키지)"
    }
    Team {
        BIGINT id PK "팀 (team 패키지)"
    }
    Contest ||--o{ JudgeScore : "contestId"
    Contest ||--o{ ReportReview : "contestId"
    Contest ||--o{ AwardCategory : "contestId"
    Contest ||--o| AwardResult : "contestId"
    EvaluationCriterion ||--o{ JudgeScoreItem : "criterionId"
    Team ||--o| JudgeScore : "teamId"
    Team ||--o| ReportReview : "teamId"
    Team ||--o{ AwardTeam : "teamId"
    JudgeScore ||--o{ JudgeScoreItem : "judgeScoreId"
    AwardCategory ||--o{ AwardTeam : "awardCategoryId"
```

## notification · 알림

이메일 알림 발송, 중복 방지, 실패 재시도, 발송 기록. 이 패키지가 참조하는 다른 패키지 엔티티는 PK만 표시

```mermaid
erDiagram
    EmailLog {
        BIGINT id PK "ID"
        BIGINT recipientUserId FK "받는 사람 · NULL"
        VARCHAR(64) recipientEmail "받는 이메일"
        ENUM(NotificationType) type "알림 종류"
        BIGINT contestId FK "대회 · NULL"
        VARCHAR(200) dedupKey UK "중복 방지 키"
        DATETIME sentAt "보낸 시각"
        BOOLEAN succeeded "성공 여부"
        INT retryCount "재시도 횟수"
    }
    User {
        BIGINT id PK "사용자 (user 패키지)"
    }
    Contest {
        BIGINT id PK "대회 (contest 패키지)"
    }
    User |o--o{ EmailLog : "recipientUserId"
    Contest |o--o{ EmailLog : "contestId"
```

## common · 공통

처리 단계 기록(처리 누락 방지), 금칙어, 공통 코드, 요청 제한, 외부 주소 접속 보안. 이 패키지가 참조하는 다른 패키지 엔티티는 PK만 표시

```mermaid
erDiagram
    ProcessStep {
        BIGINT id PK "ID"
        ENUM(ProcessType) processType UK "처리 종류"
        BIGINT contestId FK "대회"
        ENUM(Round) round "회차 · NULL"
        INT stepNo "단계 번호"
        ENUM(StepStatus) status "상태"
        DATETIME scheduledAt "예정 시각"
        INT attemptCount "시도 횟수"
        DATETIME lastAttemptAt "마지막 시도 시각 · NULL"
        VARCHAR(500) errorMessage "오류 내용 · NULL"
    }
    BannedWord {
        BIGINT id PK "ID"
        VARCHAR(50) word UK "단어"
        DATETIME createdAt "등록 시각"
    }
    Contest {
        BIGINT id PK "대회 (contest 패키지)"
    }
    Contest ||--o{ ProcessStep : "contestId"
```
