package com.microthon.common.service;

import com.microthon.common.provided.ProcessScheduler;
import com.microthon.common.provided.ProcessStepReader;
import com.microthon.common.provided.ProcessStepSummary;
import com.microthon.common.provided.ProcessType;
import com.microthon.global.type.Round;
import java.time.LocalDateTime;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** 로그만 남기고 아무것도 예약하지 않는 가짜 구현. 실제 실행기를 올릴 때 지웁니다. local 밖에서는 이 빈을 쓰는 앱이 시작되지 않습니다. */
@Slf4j
@Component
@Profile("local")
public class StubProcessScheduler implements ProcessScheduler, ProcessStepReader {

  @Override
  public void schedule(ProcessType processType, Long contestId, Round round, LocalDateTime baseAt) {
    log.info(
        "[가짜 예약] 등록 {} contestId={} round={} baseAt={}", processType, contestId, round, baseAt);
  }

  @Override
  public void reschedule(
      ProcessType processType, Long contestId, Round round, LocalDateTime baseAt) {
    log.info(
        "[가짜 예약] 변경 {} contestId={} round={} baseAt={}", processType, contestId, round, baseAt);
  }

  @Override
  public void cancelAll(Long contestId) {
    log.info("[가짜 예약] 전체 취소 contestId={}", contestId);
  }

  @Override
  public boolean retry(ProcessType processType, Long contestId) {
    log.info("[가짜 예약] 다시 실행 {} contestId={}", processType, contestId);
    return false;
  }

  @Override
  public List<ProcessStepSummary> getSteps(Long contestId) {
    return List.of();
  }
}
