package com.microthon.common.provided;

import com.microthon.global.type.Round;
import java.time.LocalDateTime;

/**
 * 정해진 시각에 할 일을 등록합니다. 때가 되면 {@link ProcessStepHandler}를 단계 번호 순서대로 부릅니다.
 *
 * <p>부르는 쪽의 트랜잭션 안에서 저장하므로, 그 트랜잭션이 롤백되면 예약도 함께 취소됩니다.
 */
public interface ProcessScheduler {

  /**
   * 처리 종류의 모든 단계를 예약합니다. 이미 예약한 단계는 그대로 둡니다.
   *
   * <p>단계는 이때 있는 {@link ProcessStepHandler}로 정합니다. 예약한 뒤에 새로 만든 핸들러는 이미 예약한 대회에 들어가지 않습니다. 마감 전 알림은
   * 보낼 시각이 이미 지났으면 예약하지 않습니다.
   *
   * @param round 회차마다 따로 예약하는 처리(MID_DEADLINE, DEADLINE_REMINDER)만 넣고, 나머지는 null
   * @param baseAt 기준 시각. 단계의 실행 시각은 여기에서 {@link ProcessStepHandler#beforeBase()}를 뺀 값
   */
  void schedule(ProcessType processType, Long contestId, Round round, LocalDateTime baseAt);

  /** 일정이 바뀌었을 때 아직 끝나지 않은 단계의 시각만 바꿉니다. */
  void reschedule(ProcessType processType, Long contestId, Round round, LocalDateTime baseAt);

  /**
   * 대회가 취소되었을 때 끝나지 않은 단계를 모두 CANCELED로 바꿉니다. 기록은 지우지 않습니다.
   *
   * <p>실행 중인 단계는 멈추지 않지만 실패해도 재시도하지 않습니다.
   */
  void cancelAll(Long contestId);

  /**
   * 재시도까지 모두 실패해 멈춘 처리를 실패한 단계부터 다시 실행합니다.
   *
   * @param round 회차가 없는 처리면 null
   * @return 다시 실행할 실패 단계가 있었는지
   */
  boolean retry(ProcessType processType, Long contestId, Round round);
}
