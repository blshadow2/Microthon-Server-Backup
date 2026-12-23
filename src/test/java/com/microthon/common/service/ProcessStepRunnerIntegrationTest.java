package com.microthon.common.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.microthon.TestcontainersConfiguration;
import com.microthon.common.provided.ProcessScheduler;
import com.microthon.common.provided.ProcessStepContext;
import com.microthon.common.provided.ProcessStepHandler;
import com.microthon.common.provided.ProcessStepReader;
import com.microthon.common.provided.ProcessStepSummary;
import com.microthon.common.provided.ProcessType;
import com.microthon.common.provided.StepStatus;
import com.microthon.common.repository.ProcessStepRepository;
import com.microthon.global.type.Round;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.OptionalInt;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import java.util.function.Consumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Testcontainers;

/** 예약과 실행 테스트 (MySQL 사용) */
@Import({TestcontainersConfiguration.class, ProcessStepRunnerIntegrationTest.TestConfig.class})
@SpringBootTest(properties = "microthon.common.process-check-interval=1h")
@Testcontainers(disabledWithoutDocker = true)
class ProcessStepRunnerIntegrationTest {

  private static final LocalDateTime BASE_AT = LocalDateTime.of(2027, 1, 5, 18, 0);
  private static final Long CONTEST_ID = 1L;

  @Autowired private ProcessScheduler scheduler;
  @Autowired private ProcessStepReader reader;
  @Autowired private ProcessStepRunner runner;
  @Autowired private ProcessStepService service;
  @Autowired private ProcessStepRepository repository;
  @Autowired private TransactionTemplate transaction;
  @Autowired private JdbcTemplate jdbc;
  @Autowired private MovableClock clock;
  @Autowired private Recorder recorder;

  @BeforeEach
  void setUp() {
    repository.deleteAll();
    recorder.reset();
    clock.moveTo(BASE_AT.minusDays(3));
  }

  // 순서와 재실행

  @Test
  @DisplayName("시각이 되기 전에는 실행하지 않고, 되면 단계 번호 순서대로 한 번씩 실행한다")
  void runsStepsInOrder() {
    scheduler.schedule(ProcessType.SUBMIT_DEADLINE, CONTEST_ID, null, BASE_AT);

    clock.moveTo(BASE_AT.minusSeconds(1));
    run();
    assertThat(recorder.calls).isEmpty();

    clock.moveTo(BASE_AT);
    run();
    run();
    assertThat(recorder.calls).containsExactly("submit-1", "submit-2", "submit-3");
    assertThat(recorder.lastContext).isEqualTo(new ProcessStepContext(CONTEST_ID, null, BASE_AT));
    assertThat(statuses()).containsOnly(StepStatus.DONE);
  }

  @Test
  @DisplayName("서버가 오래 꺼져 있었어도 지난 단계를 실행한다")
  void runsMissedSteps() {
    scheduler.schedule(ProcessType.SUBMIT_DEADLINE, CONTEST_ID, null, BASE_AT);
    clock.moveTo(BASE_AT.plusHours(7));
    run();
    assertThat(statuses()).containsOnly(StepStatus.DONE);
  }

  @Test
  @DisplayName("실패하면 뒤 단계를 멈추고, 5분 뒤 실패한 단계부터 다시 실행한다")
  void retriesFromFailedStep() {
    scheduler.schedule(ProcessType.SUBMIT_DEADLINE, CONTEST_ID, null, BASE_AT);
    recorder.failWhen("submit-2");

    clock.moveTo(BASE_AT);
    run();
    assertThat(statuses()).containsExactly(StepStatus.DONE, StepStatus.FAILED, StepStatus.PENDING);
    assertThat(
            jdbc.queryForObject(
                "select error_message from process_step where step_no = 2", String.class))
        .contains("submit-2 실패");

    recorder.failWhen(null);
    clock.moveTo(BASE_AT.plusMinutes(4));
    run();
    assertThat(recorder.calls).containsExactly("submit-1", "submit-2");

    clock.moveTo(BASE_AT.plusMinutes(5));
    run();
    assertThat(recorder.calls).containsExactly("submit-1", "submit-2", "submit-2", "submit-3");
    assertThat(statuses()).containsOnly(StepStatus.DONE);
  }

  @Test
  @DisplayName("예외가 아닌 심각한 오류도 실패로 기록하고 재시도한다")
  void recordsError() {
    scheduler.schedule(ProcessType.MID_DEADLINE, CONTEST_ID, Round.MID1, BASE_AT);
    recorder.onCall(name -> {
      throw new OutOfMemoryError("메모리 부족");
    });
    clock.moveTo(BASE_AT);
    run();
    assertThat(statuses()).containsExactly(StepStatus.FAILED);

    recorder.reset();
    clock.moveTo(BASE_AT.plusMinutes(5));
    run();
    assertThat(statuses()).containsExactly(StepStatus.DONE);
  }

  @Test
  @DisplayName("3번 재시도해도 실패하면 한 번만 알리고 멈추며, 사람이 다시 실행할 수 있다")
  void stopsAfterRetries() {
    scheduler.schedule(ProcessType.SUBMIT_DEADLINE, CONTEST_ID, null, BASE_AT);
    recorder.failWhen("submit-1");
    for (int i = 0; i < 8; i++) {
      clock.moveTo(BASE_AT.plusMinutes(5L * i));
      assertThat(scheduler.retry(ProcessType.SUBMIT_DEADLINE, CONTEST_ID, null)).isEqualTo(i == 4);
      if (i == 4) {
        break;
      }
      run();
    }
    assertThat(recorder.calls).hasSize(4).containsOnly("submit-1");
    assertThat(recorder.exhausted).containsExactly("submit-1");

    recorder.failWhen(null);
    run();
    assertThat(statuses()).containsOnly(StepStatus.DONE);
  }

  @Test
  @DisplayName("모두 실패한 뒤에는 저절로 다시 실행하지 않는다")
  void doesNotRunExhaustedStep() {
    scheduler.schedule(ProcessType.SUBMIT_DEADLINE, CONTEST_ID, null, BASE_AT);
    recorder.failWhen("submit-1");
    for (int i = 0; i < 8; i++) {
      clock.moveTo(BASE_AT.plusMinutes(5L * i));
      run();
    }
    assertThat(recorder.calls).hasSize(4);
    assertThat(recorder.exhausted).hasSize(1);
  }

  @Test
  @DisplayName("회차가 있는 처리도 그 회차만 다시 실행한다")
  void retriesOneRound() {
    scheduler.schedule(ProcessType.MID_DEADLINE, CONTEST_ID, Round.MID1, BASE_AT);
    scheduler.schedule(ProcessType.MID_DEADLINE, CONTEST_ID, Round.MID2, BASE_AT.plusDays(1));
    jdbc.update(
        "update process_step set status = 'FAILED', attempt_count = 4, last_attempt_at = now()");

    assertThat(scheduler.retry(ProcessType.MID_DEADLINE, CONTEST_ID, Round.MID2)).isTrue();
    assertThat(statuses()).containsExactly(StepStatus.FAILED, StepStatus.PENDING);
  }

  // 중복 실행과 멈춘 단계

  @Test
  @DisplayName("동시에 시작해도 한 곳만 성공한다")
  void startsOnlyOnce() {
    scheduler.schedule(ProcessType.MID_DEADLINE, CONTEST_ID, Round.MID1, BASE_AT);
    clock.moveTo(BASE_AT);
    Long stepId = repository.findAll().getFirst().getId();

    CyclicBarrier barrier = new CyclicBarrier(8);
    List<CompletableFuture<OptionalInt>> attempts = new ArrayList<>();
    for (int i = 0; i < 8; i++) {
      attempts.add(
          CompletableFuture.supplyAsync(
              () -> {
                await(barrier);
                return service.start(stepId);
              },
              task -> new Thread(task).start()));
    }
    assertThat(attempts.stream().map(CompletableFuture::join).filter(OptionalInt::isPresent))
        .containsExactly(OptionalInt.of(1));
  }

  @Test
  @DisplayName("10분 넘게 실행 중이면 다시 실행하고, 늦게 끝난 앞 시도의 결과는 버린다")
  void restartsStuckStep() {
    scheduler.schedule(ProcessType.MID_DEADLINE, CONTEST_ID, Round.MID1, BASE_AT);
    clock.moveTo(BASE_AT);
    Long stepId = repository.findAll().getFirst().getId();
    int oldAttempt = service.start(stepId).orElseThrow();

    clock.moveTo(BASE_AT.plusMinutes(9));
    run();
    assertThat(recorder.calls).isEmpty();

    clock.moveTo(BASE_AT.plusMinutes(10));
    int newAttempt = service.start(stepId).orElseThrow();
    service.fail(stepId, oldAttempt, "늦게 끝남");
    assertThat(statuses()).containsExactly(StepStatus.RUNNING);
    service.complete(stepId, newAttempt);
    assertThat(statuses()).containsExactly(StepStatus.DONE);
  }

  @Test
  @DisplayName("실행할 때마다 멈추는 단계는 4번에서 끝내고 알린다")
  void failsAbandonedStep() {
    scheduler.schedule(ProcessType.MID_DEADLINE, CONTEST_ID, Round.MID1, BASE_AT);
    Long stepId = repository.findAll().getFirst().getId();
    for (int i = 0; i < 4; i++) {
      clock.moveTo(BASE_AT.plusMinutes(10L * i));
      assertThat(service.start(stepId)).hasValue(i + 1);
    }
    clock.moveTo(BASE_AT.plusMinutes(40));
    run();
    run();
    assertThat(statuses()).containsExactly(StepStatus.FAILED);
    assertThat(recorder.calls).isEmpty();
    assertThat(recorder.exhausted).containsExactly("mid-1");
  }

  // 등록, 변경, 취소

  @Test
  @DisplayName("두 번 등록해도 하나만 남고, 같은 회차는 DB도 중복을 막는다")
  void schedulesOnce() {
    scheduler.schedule(ProcessType.SUBMIT_DEADLINE, CONTEST_ID, null, BASE_AT);
    scheduler.schedule(ProcessType.SUBMIT_DEADLINE, CONTEST_ID, null, BASE_AT.plusDays(1));
    assertThat(reader.getSteps(CONTEST_ID))
        .hasSize(3)
        .allMatch(step -> step.scheduledAt().equals(BASE_AT));

    scheduler.schedule(ProcessType.MID_DEADLINE, CONTEST_ID, Round.MID1, BASE_AT);
    assertThatThrownBy(() ->
            jdbc.update(
                "insert into process_step"
                    + " (process_type, contest_id, round, step_no, status, scheduled_at, attempt_count)"
                    + " values ('MID_DEADLINE', 1, 'MID1', 1, 'PENDING', now(), 0)"))
        .hasMessageContaining("Duplicate");
  }

  @Test
  @DisplayName("부른 쪽이 롤백하면 예약도 사라진다")
  void rollsBackWithCaller() {
    transaction.executeWithoutResult(status -> {
      scheduler.schedule(ProcessType.SUBMIT_DEADLINE, CONTEST_ID, null, BASE_AT);
      status.setRollbackOnly();
    });
    assertThat(reader.getSteps(CONTEST_ID)).isEmpty();
  }

  @Test
  @DisplayName("여러 대회를 동시에 게시해도 서로 막지 않는다")
  void schedulesManyContestsAtOnce() {
    CyclicBarrier barrier = new CyclicBarrier(6);
    List<CompletableFuture<Void>> publishes = new ArrayList<>();
    for (long contestId = 1; contestId <= 6; contestId++) {
      long id = contestId;
      publishes.add(
          CompletableFuture.runAsync(
              () ->
                  transaction.executeWithoutResult(status -> {
                    reader.getSteps(id);
                    await(barrier);
                    scheduler.schedule(ProcessType.SUBMIT_DEADLINE, id, null, BASE_AT);
                    scheduler.schedule(ProcessType.MID_DEADLINE, id, Round.MID1, BASE_AT);
                  }),
              task -> new Thread(task).start()));
    }
    publishes.forEach(CompletableFuture::join);
    assertThat(repository.count()).isEqualTo(24);
  }

  @Test
  @DisplayName("일정을 바꾸면 끝나지 않은 단계의 시각만 바뀐다")
  void reschedulesWaitingSteps() {
    scheduler.schedule(ProcessType.SUBMIT_DEADLINE, CONTEST_ID, null, BASE_AT);
    jdbc.update("update process_step set status = 'DONE' where step_no = 1");
    scheduler.reschedule(ProcessType.SUBMIT_DEADLINE, CONTEST_ID, null, BASE_AT.plusDays(1));
    assertThat(reader.getSteps(CONTEST_ID))
        .extracting(ProcessStepSummary::scheduledAt)
        .containsExactly(BASE_AT, BASE_AT.plusDays(1), BASE_AT.plusDays(1));
  }

  @Test
  @DisplayName("대회를 취소하는 단계는 완료가 되고 남은 단계는 실행하지 않는다")
  void cancelsRestOfSteps() {
    scheduler.schedule(ProcessType.SUBMIT_DEADLINE, CONTEST_ID, null, BASE_AT);
    scheduler.schedule(ProcessType.MID_DEADLINE, CONTEST_ID, Round.MID2, BASE_AT.plusDays(9));
    recorder.onCall(name -> {
      if (name.equals("submit-2")) {
        scheduler.cancelAll(CONTEST_ID);
      }
    });
    clock.moveTo(BASE_AT);
    run();
    assertThat(recorder.calls).containsExactly("submit-1", "submit-2");
    assertThat(statuses())
        .containsExactly(
            StepStatus.CANCELED, StepStatus.DONE, StepStatus.DONE, StepStatus.CANCELED);
  }

  @Test
  @DisplayName("실행하는 동안 대회가 취소되면 실패해도 재시도하지 않는다")
  void doesNotRetryCanceledStep() {
    scheduler.schedule(ProcessType.MID_DEADLINE, CONTEST_ID, Round.MID1, BASE_AT);
    recorder.onCall(name -> {
      scheduler.cancelAll(CONTEST_ID);
      throw new IllegalStateException("취소된 대회");
    });
    clock.moveTo(BASE_AT);
    run();
    clock.moveTo(BASE_AT.plusMinutes(5));
    run();
    assertThat(recorder.calls).hasSize(1);
    assertThat(statuses()).containsExactly(StepStatus.CANCELED);
  }

  // 마감 전 알림

  @Test
  @DisplayName("마감 전 알림은 정한 만큼 먼저, 서로 기다리지 않고 실행한다")
  void runsReminders() {
    scheduler.schedule(ProcessType.DEADLINE_REMINDER, CONTEST_ID, Round.MID1, BASE_AT);
    recorder.failWhen("reminder-1");
    clock.moveTo(BASE_AT.minusHours(24));
    run();
    clock.moveTo(BASE_AT.minusHours(1));
    run();
    assertThat(recorder.calls).containsExactly("reminder-1", "reminder-1", "reminder-2");
    assertThat(recorder.lastContext)
        .isEqualTo(new ProcessStepContext(CONTEST_ID, Round.MID1, BASE_AT));
  }

  @Test
  @DisplayName("마감이 지났으면 알림을 보내지 않고 끝낸다")
  void skipsLateReminders() {
    scheduler.schedule(ProcessType.DEADLINE_REMINDER, CONTEST_ID, Round.MID1, BASE_AT);
    service.start(repository.findAll().getFirst().getId());
    clock.moveTo(BASE_AT);
    run();
    assertThat(recorder.calls).isEmpty();
    assertThat(statuses()).containsOnly(StepStatus.CANCELED);
    assertThat(service.searchRunnableGroups()).isEmpty();
  }

  @Test
  @DisplayName("보낼 시각이 이미 지난 알림은 등록하지 않고, 일정을 미루면 다시 넣는다")
  void schedulesOnlyFutureReminders() {
    clock.moveTo(BASE_AT.minusHours(10));
    scheduler.schedule(ProcessType.DEADLINE_REMINDER, CONTEST_ID, Round.MID1, BASE_AT);
    assertThat(stepNos()).containsExactly(2);

    scheduler.reschedule(
        ProcessType.DEADLINE_REMINDER, CONTEST_ID, Round.MID1, BASE_AT.plusDays(2));
    assertThat(stepNos()).containsExactly(1, 2);

    scheduler.reschedule(ProcessType.DEADLINE_REMINDER, CONTEST_ID, Round.MID1, BASE_AT);
    assertThat(stepNos()).containsExactly(2);
  }

  private void run() {
    runner.runDueGroups().join();
  }

  private List<StepStatus> statuses() {
    return reader.getSteps(CONTEST_ID).stream().map(ProcessStepSummary::status).toList();
  }

  private List<Integer> stepNos() {
    return reader.getSteps(CONTEST_ID).stream().map(ProcessStepSummary::stepNo).toList();
  }

  private static void await(CyclicBarrier barrier) {
    try {
      barrier.await();
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  static class Recorder {
    final List<String> calls = Collections.synchronizedList(new ArrayList<>());
    final List<String> exhausted = Collections.synchronizedList(new ArrayList<>());
    volatile ProcessStepContext lastContext;
    private volatile Consumer<String> action = name -> {};

    void reset() {
      calls.clear();
      exhausted.clear();
      action = name -> {};
    }

    void onCall(Consumer<String> newAction) {
      action = newAction;
    }

    void failWhen(String failing) {
      action =
          name -> {
            if (name.equals(failing)) {
              throw new IllegalStateException(name + " 실패");
            }
          };
    }
  }

  static class MovableClock extends Clock {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private volatile Instant now = Instant.now();

    void moveTo(LocalDateTime time) {
      now = time.atZone(SEOUL).toInstant();
    }

    @Override
    public ZoneId getZone() {
      return SEOUL;
    }

    @Override
    public Clock withZone(ZoneId zone) {
      return Clock.fixed(now, zone);
    }

    @Override
    public Instant instant() {
      return now;
    }
  }

  record TestHandler(
      Recorder recorder,
      String name,
      ProcessType processType,
      int stepNo,
      Duration beforeBase,
      boolean independent)
      implements ProcessStepHandler {

    @Override
    public void handle(ProcessStepContext context) {
      recorder.calls.add(name);
      recorder.lastContext = context;
      recorder.action.accept(name);
    }

    @Override
    public void onRetryExhausted(ProcessStepContext context) {
      recorder.exhausted.add(name);
    }
  }

  @TestConfiguration
  static class TestConfig {

    @Bean
    @Primary
    MovableClock movableClock() {
      return new MovableClock();
    }

    @Bean
    Recorder recorder() {
      return new Recorder();
    }

    @Bean
    ProcessStepHandler submit2(Recorder recorder) {
      return inOrder(recorder, "submit-2", ProcessType.SUBMIT_DEADLINE, 2);
    }

    @Bean
    ProcessStepHandler submit1(Recorder recorder) {
      return inOrder(recorder, "submit-1", ProcessType.SUBMIT_DEADLINE, 1);
    }

    @Bean
    ProcessStepHandler submit3(Recorder recorder) {
      return inOrder(recorder, "submit-3", ProcessType.SUBMIT_DEADLINE, 3);
    }

    @Bean
    ProcessStepHandler mid1(Recorder recorder) {
      return inOrder(recorder, "mid-1", ProcessType.MID_DEADLINE, 1);
    }

    @Bean
    ProcessStepHandler reminder1(Recorder recorder) {
      return reminder(recorder, "reminder-1", 1, Duration.ofHours(24));
    }

    @Bean
    ProcessStepHandler reminder2(Recorder recorder) {
      return reminder(recorder, "reminder-2", 2, Duration.ofHours(1));
    }

    private static ProcessStepHandler inOrder(
        Recorder recorder, String name, ProcessType processType, int stepNo) {
      return new TestHandler(recorder, name, processType, stepNo, Duration.ZERO, false);
    }

    private static ProcessStepHandler reminder(
        Recorder recorder, String name, int stepNo, Duration beforeBase) {
      return new TestHandler(
          recorder, name, ProcessType.DEADLINE_REMINDER, stepNo, beforeBase, true);
    }
  }
}
