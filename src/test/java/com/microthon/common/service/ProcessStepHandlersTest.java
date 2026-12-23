package com.microthon.common.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.microthon.common.provided.ProcessStepContext;
import com.microthon.common.provided.ProcessStepHandler;
import com.microthon.common.provided.ProcessType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;

class ProcessStepHandlersTest {

  @Test
  @DisplayName("같은 처리에서 단계 번호가 겹치거나 0이면 앱이 시작되지 않는다")
  void rejectsWrongStepNo() {
    assertThatThrownBy(() -> collect(1, 1)).hasMessageContaining("겹칩니다");
    assertThatThrownBy(() -> collect(0)).hasMessageContaining("1부터");
  }

  @Test
  @DisplayName("단계 번호 순서로 돌려준다")
  void sortsByStepNo() {
    assertThat(collect(3, 1, 2).getHandlers(ProcessType.CONTEST_START))
        .extracting(ProcessStepHandler::stepNo)
        .containsExactly(1, 2, 3);
    assertThat(collect(1).getHandlers(ProcessType.RESULT_ANNOUNCE)).isEmpty();
  }

  private static ProcessStepHandlers collect(int... stepNos) {
    StaticListableBeanFactory beanFactory = new StaticListableBeanFactory();
    for (int i = 0; i < stepNos.length; i++) {
      beanFactory.addBean("handler" + i, new SampleHandler(stepNos[i]));
    }
    ProcessStepHandlers handlers =
        new ProcessStepHandlers(beanFactory.getBeanProvider(ProcessStepHandler.class));
    handlers.afterSingletonsInstantiated();
    return handlers;
  }

  private record SampleHandler(int stepNo) implements ProcessStepHandler {
    @Override
    public ProcessType processType() {
      return ProcessType.CONTEST_START;
    }

    @Override
    public void handle(ProcessStepContext context) {}
  }
}
