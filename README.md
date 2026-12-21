# 마이크로톤 서버

대회·해커톤 운영 플랫폼 마이크로톤의 서버입니다. 협업 규칙은 [서버 협업 규약](docs/마이크로톤_서버_협업규약.md)을 따릅니다.

## 버전

| 항목 | 버전 | 정하는 곳 |
|---|---|---|
| Java | 25 (LTS) | `gradle/libs.versions.toml` |
| Spring Boot | 4.2.1 | `gradle/libs.versions.toml` |
| Gradle | 9.9.4 | `gradle/wrapper/gradle-wrapper.properties` |
| MySQL | 8.4 (LTS) | `compose.yaml`, `TestcontainersConfiguration` |
| springdoc-openapi | 3.3.0 | `gradle/libs.versions.toml` |
| ArchUnit | 1.5.1 | `gradle/libs.versions.toml` |
| Spotless / google-java-format | 8.12.0 / 2.0.0 | `gradle/libs.versions.toml` |
| Checkstyle | 14.5.0 | `gradle/libs.versions.toml` |

JPA, Flyway, MySQL 드라이버, Lombok, Testcontainers, JUnit 버전은 Spring Boot가 관리합니다. 버전은 위 파일에서만 바꾸고, 바꿀 때는 2명 이상이 승인합니다.

## 준비

- JDK 25. 없으면 Gradle이 처음 빌드할 때 자동으로 내려받습니다.
- Docker Desktop. 로컬 MySQL과 테스트용 MySQL을 띄울 때 씁니다.
- IntelliJ IDEA에서 Lombok 플러그인과 annotation processing을 켭니다.

## 명령

```
./gradlew bootRun        # 로컬 실행 (compose.yaml의 MySQL을 자동으로 띄움)
./gradlew build          # 컴파일, 테스트, 형식·이름 검사
./gradlew spotlessApply  # 코드 형식 자동 정리 (커밋 전에 실행)
```

Windows PowerShell에서는 `./gradlew` 대신 `.\gradlew`를 씁니다.

Docker가 꺼져 있으면 DB를 쓰는 테스트는 건너뜁니다. CI에서는 Docker를 켜고 모든 테스트를 돌립니다.

## 폴더

```
src/main/java/com/microthon/   패키지별 코드 (협업 규약 3장)
src/main/resources/db/migration/   Flyway 마이그레이션 (V{yyyyMMddHHmm}__{패키지}_{내용}.sql)
config/checkstyle/              이름 규칙 검사 설정
docs/                           기능 정의, 구현 계획, ERD, 협업 규약
```
