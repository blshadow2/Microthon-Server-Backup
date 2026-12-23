package com.microthon.common.provided;

/** 정해진 시각에 서버가 하는 일. 단계 순서는 협업 규약 4장의 '마감 처리'에 있습니다. */
public enum ProcessType {
  /** 모집 시작 */
  RECRUIT_START,
  /** 모집 마감: 팀 매칭과 대회 시작 */
  CONTEST_START,
  /** 매칭 복구 기한 */
  MATCHING_TIMEOUT,
  /** 회차 마감 24시간 전, 1시간 전 알림 */
  DEADLINE_REMINDER,
  /** 중간 점검 마감 */
  MID_DEADLINE,
  /** 제출 마감 */
  SUBMIT_DEADLINE,
  /** 결과 발표 48시간 전, 24시간 전, 3시간 전 알림 */
  AWARD_REMINDER,
  /** 결과 발표 */
  RESULT_ANNOUNCE
}
