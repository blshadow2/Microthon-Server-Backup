package com.microthon.common.entity;

import com.microthon.common.provided.ProcessType;
import com.microthon.common.provided.StepStatus;
import com.microthon.global.type.Round;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 처리 단계 기록. 서버를 다시 켜도 어디까지 했는지 알 수 있게 단계마다 상태를 남깁니다. */
@Entity
@Table(name = "process_step")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProcessStep {

  /** 처음 1번과 재시도 3번 */
  public static final int MAX_ATTEMPT_COUNT = 4;

  public static final Duration RETRY_INTERVAL = Duration.ofMinutes(5);

  /** 이보다 오래 '실행 중'이면 서버가 꺼지는 등으로 멈춘 것으로 봅니다. */
  public static final Duration RUNNING_TIMEOUT = Duration.ofMinutes(10);

  private static final int ERROR_MESSAGE_LENGTH = 500;

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30)
  private ProcessType processType;

  @Column(nullable = false)
  private Long contestId;

  @Enumerated(EnumType.STRING)
  @Column(length = 30)
  private Round round;

  @Column(nullable = false)
  private int stepNo;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30)
  private StepStatus status;

  @Column(nullable = false)
  private LocalDateTime scheduledAt;

  @Column(nullable = false)
  private int attemptCount;

  private LocalDateTime lastAttemptAt;

  @Column(length = ERROR_MESSAGE_LENGTH)
  private String errorMessage;

  public static ProcessStep create(
      ProcessType processType, Long contestId, Round round, int stepNo, LocalDateTime scheduledAt) {
    ProcessStep step = new ProcessStep();
    step.processType = processType;
    step.contestId = contestId;
    step.round = round;
    step.stepNo = stepNo;
    step.status = StepStatus.PENDING;
    step.scheduledAt = scheduledAt;
    return step;
  }

  /** 아직 실행하지 않았거나 실패한 단계. 일정 변경은 이 단계에만 적용합니다. */
  public boolean isWaiting() {
    return status == StepStatus.PENDING || status == StepStatus.FAILED;
  }

  /** 재시도까지 모두 실패해 사람이 다시 실행해야 하는 단계 */
  public boolean isExhausted() {
    return status == StepStatus.FAILED && attemptCount >= MAX_ATTEMPT_COUNT;
  }

  /** 마지막 시도가 끝나지 않고 멈춘 단계. 더 실행하지 않고 실패로 바꿔야 합니다. */
  public boolean isAbandoned(LocalDateTime now) {
    return isStuck(now) && attemptCount >= MAX_ATTEMPT_COUNT;
  }

  public boolean isRunnable(LocalDateTime now) {
    return switch (status) {
      case PENDING -> !scheduledAt.isAfter(now);
      case FAILED ->
          attemptCount < MAX_ATTEMPT_COUNT && !lastAttemptAt.plus(RETRY_INTERVAL).isAfter(now);
      case RUNNING -> attemptCount < MAX_ATTEMPT_COUNT && isStuck(now);
      case DONE, CANCELED -> false;
    };
  }

  public void start(LocalDateTime now) {
    status = StepStatus.RUNNING;
    attemptCount++;
    lastAttemptAt = now;
    errorMessage = null;
  }

  /** 대회를 취소하는 단계는 실행 중에 자기 자신도 CANCELED가 되므로, 끝까지 성공했으면 DONE으로 바꿉니다. */
  public void complete(int attempt) {
    if (isAttempt(attempt) && (status == StepStatus.RUNNING || status == StepStatus.CANCELED)) {
      status = StepStatus.DONE;
    }
  }

  /** 실행하는 동안 대회가 취소되었으면 CANCELED로 두어 재시도하지 않습니다. */
  public void fail(int attempt, String message) {
    if (isAttempt(attempt) && status == StepStatus.RUNNING) {
      status = StepStatus.FAILED;
      errorMessage = truncate(message);
    }
  }

  public void cancel() {
    if (status != StepStatus.DONE) {
      status = StepStatus.CANCELED;
    }
  }

  public void reschedule(LocalDateTime newScheduledAt) {
    reset();
    scheduledAt = newScheduledAt;
  }

  /** 처음부터 다시 시도하게 합니다. */
  public void reset() {
    status = StepStatus.PENDING;
    attemptCount = 0;
    errorMessage = null;
  }

  private boolean isStuck(LocalDateTime now) {
    return status == StepStatus.RUNNING && !lastAttemptAt.plus(RUNNING_TIMEOUT).isAfter(now);
  }

  /** 멈춘 것으로 보고 다른 쪽이 다시 시작했으면, 늦게 끝난 앞 시도의 결과는 버립니다. */
  private boolean isAttempt(int attempt) {
    return attemptCount == attempt;
  }

  private static String truncate(String message) {
    return message.codePointCount(0, message.length()) <= ERROR_MESSAGE_LENGTH
        ? message
        : message.substring(0, message.offsetByCodePoints(0, ERROR_MESSAGE_LENGTH));
  }
}
