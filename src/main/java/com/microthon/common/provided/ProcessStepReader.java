package com.microthon.common.provided;

import java.util.List;

/** 대회의 처리 상황을 읽습니다. 대회 운영 개요(CONTEST-15)와 매칭 다시 실행(TEAM-13)이 씁니다. */
public interface ProcessStepReader {

  /** 처리 종류, 회차, 단계 번호 순서로 돌려줍니다. */
  List<ProcessStepSummary> getSteps(Long contestId);
}
