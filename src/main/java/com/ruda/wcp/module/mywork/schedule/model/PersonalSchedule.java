package com.ruda.wcp.module.mywork.schedule.model;

import java.time.LocalDate;
import com.ruda.wcp.global.audit.BaseAuditModel;
import lombok.Getter;
import lombok.Setter;

/* 파일명: PersonalSchedule.java
 * 목적: 개인 일정 저장과 조회 데이터 전달.
 * 주요 기능: 일정 필드와 감사 정보 보관. 순서: DTO 변환 → 서비스 → Mapper.
 * 변경이력: 2026.11.18 신규 작성.
 */
@Getter
@Setter
public class PersonalSchedule extends BaseAuditModel {
    private Long id;
    private Long userId;
    private String kind;
    private String title;
    private LocalDate date;
    private String time;
    private String memo;
    private String doneYn;
}

/* [코드 리뷰] 일정 정보와 감사 정보를 Mapper에 전달한다.
 * [초보자 핵심 개념] LocalDate는 날짜만 표현한다. 상속으로 공통 감사 필드를 재사용한다.
 */
