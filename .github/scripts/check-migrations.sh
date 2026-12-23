#!/usr/bin/env bash
# Flyway 마이그레이션 검사 (협업 규약 5.7)
#   1. 파일 이름: V{yyyyMMddHHmm}__{패키지}_{내용}.sql
#   2. 같은 버전이 두 개 있으면 안 됨
#   3. main에 있는 파일은 고치거나 지우면 안 됨
#   4. 새 파일의 버전은 main의 마지막 파일보다 커야 함
# 사용법: bash .github/scripts/check-migrations.sh origin/main
set -euo pipefail

base="${1:?비교할 브랜치를 넣어 주세요. 예: origin/main}"
dir="src/main/resources/db/migration"
name_rule='^V20[0-9]{2}(0[1-9]|1[0-2])(0[1-9]|[12][0-9]|3[01])([01][0-9]|2[0-3])[0-5][0-9]__(common|user|notification|auth|contest|application|team|submission|feedback|judging)_[a-z0-9_]+\.sql$'
failed=0

fail() {
  echo "::error::$1"
  failed=1
}

version_of() {
  local name="${1##*/}"
  echo "${name%%__*}"
}

# 비교할 브랜치가 없으면 여기에서 멈춤 (검사 없이 통과하지 않도록)
git rev-parse --verify --quiet "$base^{commit}" >/dev/null || {
  echo "::error::비교할 브랜치를 찾을 수 없습니다: $base"
  exit 1
}

all_files=$(git -c core.quotepath=false ls-tree -r --name-only HEAD -- "$dir/")
base_files=$(git -c core.quotepath=false ls-tree -r --name-only "$base" -- "$dir/")

while IFS= read -r file; do
  [[ -z "$file" || "$file" == */.gitkeep ]] && continue
  name="${file#"$dir"/}"
  [[ "$name" =~ $name_rule ]] || fail "마이그레이션 이름이 규칙과 다릅니다: $name (예: V202701051030__contest_add_notice.sql)"
done <<<"$all_files"

versions=$(while IFS= read -r file; do [[ "$file" == *.sql ]] && version_of "$file"; done <<<"$all_files" || true)
while IFS= read -r version; do
  [[ -n "$version" ]] && fail "같은 버전의 마이그레이션이 두 개 이상입니다: $version"
done < <(sort <<<"$versions" | uniq -d)

last=$(while IFS= read -r file; do [[ "$file" == *.sql ]] && version_of "$file"; done <<<"$base_files" | sort | tail -n 1 || true)

# main에서 갈라진 뒤 이 브랜치가 바꾼 것만 봄
while IFS=$'\t' read -r status file; do
  [[ -z "${file:-}" || "$file" != *.sql ]] && continue
  if [[ "$status" != A ]]; then
    fail "main에 있는 마이그레이션은 고치거나 지울 수 없습니다. 새 파일로 올려 주세요: ${file##*/}"
  elif [[ -n "$last" && ! "$(version_of "$file")" > "$last" ]]; then
    fail "main의 마지막 버전($last)보다 이르거나 같습니다. 지금 시각으로 이름을 바꿔 주세요: ${file##*/}"
  fi
done < <(git -c core.quotepath=false diff --no-renames --name-status "$base...HEAD" -- "$dir/")

if [[ "$failed" -eq 0 ]]; then
  echo "마이그레이션 검사 통과"
fi
exit "$failed"
