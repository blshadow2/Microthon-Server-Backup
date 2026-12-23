# Flyway 사용법

Flyway는 DB 테이블을 만들고 바꾸는 SQL 파일을 순서대로 한 번씩 실행하는 도구입니다. 어떤 파일을 실행했는지 DB에 기록해서, 모든 팀원과 서버의 테이블을 똑같이 맞춥니다.

## 1. 동작 방식

앱이나 DB를 쓰는 테스트를 시작하면 자동으로 실행됩니다. 따로 실행할 명령은 없습니다.

1. Flyway가 `src/main/resources/db/migration`의 SQL 중 아직 실행하지 않은 것을 버전 순서대로 실행합니다.
2. 실행한 파일을 `flyway_schema_history` 테이블에 기록합니다.
3. JPA가 엔티티와 테이블이 맞는지 검사합니다(`ddl-auto: validate`). 다르면 앱이 시작되지 않습니다.

JPA는 테이블을 만들지 않습니다. **엔티티를 만들거나 바꾸면 SQL 파일도 함께 만들어야 합니다.**

## 2. 파일 만들기

위치는 `src/main/resources/db/migration`, 이름은 아래 형식입니다.

```
V{연월일시분}__{패키지}_{내용}.sql

V202701051030__contest_create_contest.sql
V202701061420__contest_add_notice.sql
```

- 시각은 파일을 만드는 지금 시각 12자리입니다. PowerShell에서 `Get-Date -Format yyyyMMddHHmm`으로 구합니다.
- 시각 뒤의 밑줄은 **두 개**입니다.
- 패키지 이름은 `common`, `user`, `notification`, `auth`, `contest`, `application`, `team`, `submission`, `feedback`, `judging` 중 하나입니다.
- 내용은 영어 소문자, 숫자, 밑줄만 씁니다.

## 3. 작업 순서

1. 엔티티를 만들거나 바꿉니다.
2. 같은 내용의 SQL 파일을 새로 만듭니다.
3. Docker를 켜고 `./gradlew bootRun`이나 `./gradlew build`를 실행해 오류가 없는지 봅니다. Docker가 꺼져 있으면 DB 테스트를 건너뛰어 확인되지 않습니다.
4. 엔티티와 SQL을 같은 PR에 올립니다.

## 4. SQL 예시

### 테이블 만들기

```sql
CREATE TABLE contest (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    host_user_id BIGINT      NOT NULL,
    name         VARCHAR(50) NOT NULL,
    status       VARCHAR(30) NOT NULL,
    created_at   DATETIME    NOT NULL,
    updated_at   DATETIME    NOT NULL,
    PRIMARY KEY (id),
    KEY idx_contest_status (status)
);
```

| Java | SQL |
|---|---|
| `Long` | `BIGINT` |
| `int`, `Integer` | `INT` |
| `String` | `VARCHAR(길이)`, `TEXT` |
| `boolean` | `BOOLEAN` |
| `LocalDateTime` | `DATETIME` |
| `LocalDate` | `DATE` |
| Enum | `VARCHAR(30)` |

필드 이름 `hostUserId`는 컬럼 이름 `host_user_id`가 됩니다. 인덱스와 유니크 이름은 [협업 규약 5.6](마이크로톤_서버_협업규약.md)을 따릅니다.

### 테이블 바꾸기

```sql
-- 컬럼 추가
ALTER TABLE contest ADD COLUMN notice VARCHAR(500) NULL;

-- 이미 데이터가 있는 테이블에 필수 컬럼 추가: 기본값을 함께 적음
ALTER TABLE contest ADD COLUMN view_count INT NOT NULL DEFAULT 0;

-- 컬럼 이름 바꾸기
ALTER TABLE contest RENAME COLUMN notice TO announcement;

-- 인덱스 추가
CREATE INDEX idx_contest_host_user_id ON contest (host_user_id);
```

실제 예시는 [`common_create_process_step.sql`](../src/main/resources/db/migration/V202612240017__common_create_process_step.sql)에 있습니다.

## 5. 지킬 것

- **main에 합친 파일은 고치거나 지우지 않습니다.** 주석만 고쳐도 다른 사람의 앱이 시작되지 않습니다. 바꿀 내용은 새 파일로 만듭니다.
- **자기 패키지의 테이블만 바꿉니다.**
- **한 파일에는 한 가지 변경만 넣습니다.** MySQL은 테이블 변경을 되돌리지 못해서, 중간에 실패하면 앞부분만 적용된 채 남습니다.
- **main에 합치기 전에 버전을 확인합니다.** 내 파일의 시각이 main의 마지막 파일보다 이르면 지금 시각으로 이름을 바꿉니다.

파일 이름, 같은 버전, 이른 버전, main 파일 수정은 PR을 열면 CI가 검사합니다. 미리 확인하려면 Git Bash에서 커밋한 뒤 실행합니다.

```bash
bash .github/scripts/check-migrations.sh origin/main
```

## 6. 로컬 DB 보기와 초기화

저장소 폴더에서 실행합니다. 실행한 파일의 기록을 보려면 로컬 앱을 켠 상태에서 아래 명령을 씁니다.

```powershell
docker compose exec mysql mysql -umicrothon -pmicrothon microthon -e "SELECT version, description, installed_on, success FROM flyway_schema_history ORDER BY installed_rank"
```

로컬 DB를 지우고 처음부터 다시 만들려면 앱을 끄고 아래 명령을 실행한 뒤 `bootRun`을 다시 실행합니다. **로컬에 넣은 데이터가 모두 지워집니다.**

```powershell
docker compose down -v
```

## 7. 자주 나는 오류

| 오류 문구 | 원인 | 해결 |
|---|---|---|
| `Migration checksum mismatch` | 이미 실행한 파일을 고침 | main에 있는 파일이면 고친 것을 되돌리고 새 파일을 만듦. 아직 내 브랜치에만 있는 파일이면 로컬 DB 초기화 |
| `Detected resolved migration not applied to database` | 이미 실행한 파일보다 이른 버전이 새로 들어옴 | 내 파일이면 지금 시각으로 이름을 바꿈. main에서 받은 파일이면 로컬 DB 초기화 |
| `Detected applied migration not resolved locally` | 실행한 파일이 없어짐. 브랜치를 바꿀 때 자주 생김 | 로컬 DB 초기화 |
| `Found more than one migration with version` | 같은 버전의 파일이 두 개 | 내 파일의 시각을 바꿈 |
| `Failed to execute script` | SQL이 틀림 | 아래에 함께 나오는 `Message`를 보고 고친 뒤 로컬 DB 초기화 |
| `Detected failed migration to version` | 전에 실패한 기록이 남음 | 로컬 DB 초기화 |
| `Schema validation: missing column [...]` | 엔티티에는 있는데 테이블에 컬럼이 없음 | 컬럼을 추가하는 SQL 파일을 만듦 |
| `Found non-empty schema(s) ... but no schema history table` | Flyway 없이 만든 테이블이 이미 있음 | 로컬 DB 초기화 |

로컬 DB 초기화는 6장의 `docker compose down -v`입니다. **운영 서버에서는 쓰지 않습니다.** 운영 서버에서 오류가 나면 DB를 바꾸지 말고 팀에 먼저 알립니다.
