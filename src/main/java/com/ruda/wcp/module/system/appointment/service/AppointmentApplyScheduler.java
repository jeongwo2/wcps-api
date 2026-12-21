package com.ruda.wcp.module.system.appointment.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.ruda.wcp.global.util.DateTimeUtils;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.appointment.service.AppointmentApplyScheduler
 * 프로그램 목적: 매일 00:10 에 적용일이 도래한 적용대기 발령을 반영하는 스케줄러 (배치 작업명 APPOINTMENT_APPLY)
 *  - 업무 설명: 실제 처리는 AppointmentService.applyDue 가 한다. 이 클래스는 실행 시각만 정한다.
 *               프로젝트에 Spring Batch 가 없어 기존 계정 신청 정리와 같은 @Scheduled 방식을 쓴다.
 *  - [주의]    : 실행 시각과 실패 알림 대상은 [확인 필요]. 서버를 여러 대로 늘리면 중복 실행되므로 분산 잠금이 필요하다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.12.13  WCPS    최초작성
 * ============================================================================
 */
@Slf4j
@Component // 스케줄러 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
public class AppointmentApplyScheduler {

    private final AppointmentService appointmentService;

    /** 매일 00:10(Asia/Seoul) 실행. 기준일은 실행 당일이다. */
    @Scheduled(cron = "0 10 0 * * *", zone = "Asia/Seoul")
    public void applyDueAppointments() {
        log.info("[인사발령] 적용 배치 시작");
        appointmentService.applyDue(DateTimeUtils.today());
    }
}
