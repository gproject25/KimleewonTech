# 작업 지침서

---

## 프로젝트 개요

- Spring Boot / Java 17 기반 REST API 서버
- 모든 명세는 `docs/` 에 있다 (API: `docs/api/`, 테스트: `docs/test/`)
- 폴더별 역할은 `docs/README.md` 를 본다

## 절대 하면 안 되는 일

- main, release, develop 브랜치에 직접 커밋/push 하지 않는다
- `.env`, `application-prod.yml`, `application.yml`, `application-local.yml` 을 수정하거나 읽지 않는다
- 설정값이 필요하면 yml을 읽지 말고 테스트에서 직접 값을 주입한다 (ReflectionTestUtils 등)
- `git push --force` 를 사용하지 않는다
- 테스트 작업 중 `src/main/` 코드를 수정하지 않는다 (버그로 보이면 PR에 보고)
- 기존 기능을 임의로 삭제하거나 변경하지 않는다

## 작업 전

- 작업할 문서 폴더의 `README.md`(작성 지침서)를 먼저 읽는다
    - API 명세: `docs/api/README.md`
    - 테스트: `docs/test/README.md`
- develop 기준으로 작업 브랜치를 만든다: `test/<이슈번호>-agent-<기능명>`
    - 예) `test/151-agent-getAllProducts`

## 작업 중

- 문서/코드 형식은 각 폴더 `README.md` 의 규칙과 템플릿을 그대로 따른다
- 요구사항이 모호하면 추측하지 말고 "결정 필요" 항목으로 남긴다
- 테스트 위치: `src/testagent/java/com/kimleewontech/...` (main과 같은 패키지)
- 테스트 실행: `./gradlew testagent --tests "*클래스명"`

## 작업 후

- 커밋 메시지 형식: `유형: 작업 요약 (#이슈번호)`
    - 예시) `test: 상품 전체 조회 API 테스트 (#151)`

- push 후 `gh pr create` 로 PR을 올린다. **base는 develop**
- PR 본문은 템플릿을 따른다
    - 테스트 에이전트: `.github/pull_request_template_testagent.md`
- PR 본문은 파일을 만들지 말고 `gh pr create ... --body-file - <<'EOF'` 형식으로 전달한다
- PR 리뷰를 반영하면 각 리뷰 코멘트에 반영 내용과 커밋을 답글로 남긴다 
