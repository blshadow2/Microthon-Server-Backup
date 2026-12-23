package com.microthon.common.provided;

import java.time.Duration;

/**
 * 처리의 한 단계. 각 패키지가 service에 {@code {대상}{동작}StepHandler}로 구현하면 common의 실행기가 부릅니다.
 *
 * <ul>
 *   <li>트랜잭션 없이 부릅니다. 필요하면 {@code @Transactional}이 붙은 서비스를 부릅니다.
 *   <li>같은 단계를 두 번 실행해도 결과가 같아야 합니다.
 *   <li>10분 안에 끝나야 합니다. 넘으면 멈춘 것으로 보고 다시 실행합니다. AI 생성처럼 오래 걸리는 일은 '생성 중' 기록만 만들고 비동기로 합니다.
 *   <li>실패하면 예외를 던집니다. 5분 간격으로 3번 재시도하고, 그동안 뒤 단계는 기다립니다.
 * </ul>
 */
public interface ProcessStepHandler {

  ProcessType processType();

  /** 1부터 시작합니다. 같은 처리 안에서 겹치면 안 됩니다. */
  int stepNo();

  void handle(ProcessStepContext context);

  /** 기준 시각보다 얼마나 먼저 실행할지. 예: 마감 24시간 전 알림 */
  default Duration beforeBase() {
    return Duration.ZERO;
  }

  /** true면 앞 단계를 기다리지 않고, 기준 시각이 지났으면 실행하지 않습니다. 마감 전 알림에 씁니다. */
  default boolean independent() {
    return false;
  }

  /** 재시도까지 모두 실패했을 때 한 번 부릅니다. 주최자나 운영자에게 알릴 때 씁니다. */
  default void onRetryExhausted(ProcessStepContext context) {}
}
