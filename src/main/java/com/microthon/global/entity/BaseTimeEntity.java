package com.microthon.global.entity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import java.time.LocalDateTime;
import lombok.Getter;
import org.springframework.data.annotation.LastModifiedDate;

/** ERD에 createdAt과 updatedAt이 모두 있는 엔티티가 상속합니다. */
@Getter
@MappedSuperclass
public abstract class BaseTimeEntity extends BaseCreatedTimeEntity {

  @LastModifiedDate
  @Column(nullable = false)
  private LocalDateTime updatedAt;
}
