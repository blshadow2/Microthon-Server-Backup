package com.microthon.common.service;

import com.microthon.common.entity.ProcessStep;
import com.microthon.common.provided.ProcessStepContext;
import com.microthon.common.provided.ProcessStepHandler;
import com.microthon.common.provided.StepStatus;
import com.microthon.common.repository.ProcessGroupRow;
import jakarta.annotation.PreDestroy;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 시각이 지난 단계를 찾아 순서대로 실행합니다.
 *
 * <p>예약을 메모리에 두지 않고 30초마다 DB에서 찾습니다. 그래서 서버가 꺼져 있던 동안 지난 단계도 다시 켜면 바로 실행됩니다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProcessStepRunner {

  /** 여러 대회의 마감이 겹치거나 한 대회의 처리가 길어져도 다른 대회가 기다리지 않게 합니다. */
  private static final int THREAD_COUNT = 4;

  private static final int SHUTDOWN_SECONDS = 30;

  private final ProcessStepService processStepService;
  private final ProcessStepHandlers processStepHandlers;
  private final Clock clock;
  private final ExecutorService executor =
      Executors.newFixedThreadPool(
          THREAD_COUNT, Thread.ofPlatform().name("process-step-", 1).factory());

  /** 이 서버가 처리하고 있는 묶음. 오래 걸리는 묶음이 대기열에 거듭 쌓이지 않게 합니다. */
  private final Set<ProcessGroupRow> runningGroups = ConcurrentHashMap.newKeySet();

  @Scheduled(
      initialDelayString = "${microthon.common.process-check-interval:30s}",
      fixedDelayString = "${microthon.common.process-check-interval:30s}")
  public void checkSteps() {
    runDueGroups();
  }

  /** 실행할 묶음을 모두 맡기고, 전부 끝나면 완료되는 결과를 돌려줍니다. */
  CompletableFuture<Void> runDueGroups() {
    return CompletableFuture.allOf(
        processStepService.searchRunnableGroups().stream()
            .filter(runningGroups::add)
            .map(group -> CompletableFuture.runAsync(() -> runGroup(group), executor))
            .toArray(CompletableFuture[]::new));
  }

  @PreDestroy
  void shutdown() throws InterruptedException {
    executor.shutdown();
    if (!executor.awaitTermination(SHUTDOWN_SECONDS, TimeUnit.SECONDS)) {
      log.warn("끝나지 않은 처리 단계가 있습니다. 10분 뒤 다시 실행합니다");
    }
  }

  private void runGroup(ProcessGroupRow group) {
    try {
      boolean blocked = false;
      for (ProcessStep step : processStepService.searchSteps(group)) {
        Optional<ProcessStepHandler> handler =
            processStepHandlers.findHandler(step.getProcessType(), step.getStepNo());
        if (handler.isPresent() && handler.get().independent()) {
          runIndependent(step, handler.get());
        } else if (!blocked && step.getStatus() != StepStatus.DONE) {
          blocked = handler.isEmpty() || !run(step, handler.get());
          if (handler.isEmpty()) {
            log.error("처리 단계의 핸들러가 없습니다: {} {}번", group, step.getStepNo());
          }
        }
      }
    } catch (RuntimeException e) {
      log.error("처리 단계를 실행하지 못했습니다: {}", group, e);
    } finally {
      runningGroups.remove(group);
    }
  }

  private void runIndependent(ProcessStep step, ProcessStepHandler handler) {
    if (toContext(step, handler).baseAt().isAfter(LocalDateTime.now(clock))) {
      run(step, handler);
    } else {
      processStepService.cancel(step.getId());
    }
  }

  /**
   * @return 이 단계가 끝나 다음 단계를 실행해도 되는지
   */
  private boolean run(ProcessStep step, ProcessStepHandler handler) {
    ProcessStepContext context = toContext(step, handler);
    if (step.isAbandoned(LocalDateTime.now(clock))) {
      handleFailure(step, step.getAttemptCount(), "실행이 끝나지 않고 멈춤", handler, context);
      return false;
    }
    OptionalInt attempt = processStepService.start(step.getId());
    if (attempt.isEmpty()) {
      return false;
    }
    try {
      handler.handle(context);
    } catch (Exception e) {
      log.error(
          "처리 단계 실패: {} {}번 {} ({}번째 시도)",
          step.getProcessType(),
          step.getStepNo(),
          context,
          attempt.getAsInt(),
          e);
      handleFailure(step, attempt.getAsInt(), e.toString(), handler, context);
      return false;
    }
    processStepService.complete(step.getId(), attempt.getAsInt());
    return true;
  }

  private void handleFailure(
      ProcessStep step,
      int attempt,
      String message,
      ProcessStepHandler handler,
      ProcessStepContext context) {
    if (!processStepService.fail(step.getId(), attempt, message)) {
      return;
    }
    try {
      handler.onRetryExhausted(context);
    } catch (Exception e) {
      log.error("재시도 실패를 알리지 못했습니다: {} {}", step.getProcessType(), context, e);
    }
  }

  private static ProcessStepContext toContext(ProcessStep step, ProcessStepHandler handler) {
    return new ProcessStepContext(
        step.getContestId(), step.getRound(), step.getScheduledAt().plus(handler.beforeBase()));
  }
}
