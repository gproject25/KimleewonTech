# 테스트 코드 작성 지침서

## 작업 순서

### 계획 (test-planner)

1. `src/testagent/` 에 같은 클래스의 테스트가 있으면 그 파일에 추가한다.
2. 이슈의 "정책 / 기대 동작" 과 `docs/api/` 를 기대 동작의 기준으로 삼는다. (코드와 다르면 ⚠️)
3. 이슈의 "대상 메서드"(없으면 모든 public 메서드)마다 케이스 표를 작성한다. 불명확하면 ❓ 결정 필요.

### 검토 (사람)

4. 사람이 표를 검토하고 ❓ / ⚠️ 에 답한다.

### 작성 (test-writer)

5. 승인된 표대로 작성하고 `./gradlew testagent --tests "*클래스명"` 으로 실행한다.
6. 실패하면 테스트만 고친다. main 버그로 보이면 `@Disabled("사유")` 후 PR에 보고한다.

## 규칙

- 위치: `src/testagent/java/com/kimleewontech/...` (main과 같은 패키지)
- 파일명: `대상클래스명Test`. `src/test` 에 같은 이름이 있으면 `대상클래스명AgentTest`
- Service: Mockito 단위 테스트 / Controller: `@WebMvcTest` + `@MockitoBean`
- Spring Boot 4: `@MockBean` X -> `@MockitoBean`
- 테스트 DB 없음: `@SpringBootTest`, `@DataJpaTest` X
- 외부 연동(PortOne, S3)은 Mock
- `@DisplayName` 은 한글 "~하면 ~한다", BDDMockito(`given` / `then().should()`) 사용
- 예외는 타입과 에러 코드까지 검증한다
- record, setter 사용 X. `ReflectionTestUtils` 는 id, createdAt, updatedAt 에만
- 시간은 UTC 기준으로 작성한다 (`LocalDateTime` 비교·고정값 포함)
- 승인된 계획에 없는 케이스는 추가하지 않는다

## 케이스 표 형식

| # | DisplayName           | 결과                |
|---|-----------------------|-------------------|
| 1 | 상품 상태를 SOLDOUT으로 변경한다 | status = SOLDOUT  |
| 2 | 존재하지 않는 상품이면 예외가 발생한다 | PRODUCT_NOT_FOUND |