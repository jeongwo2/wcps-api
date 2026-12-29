package com.ruda.wcp.module.support.inquiry.service;

import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.module.support.inquiry.mapper.InquiryMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.support.inquiry.service.InquiryAutoCloseService
 * 프로그램 목적: 답변 완료 후 일정 기간 반응 없는 문의를 자동 종료한다(JOB_QNA_AUTO_CLOSE).
 * 주요 기능: 기준 시각 계산 + 조건부 단일 UPDATE / 코딩 순서: 기준 시각 → UPDATE → 건수 로그
 * 변경이력: 2026.12.24 문의 자동 종료 신규
 * ============================================================================
 */
@Service // 문의 자동 종료 Bean
@Slf4j
@RequiredArgsConstructor
public class InquiryAutoCloseService {
    /** 답변 후 자동 종료까지의 달력 기준 일수(설계서 CMN_HELP: 영업일이 아닌 달력 7일). */
    static final long AUTO_CLOSE_DAYS = 7;
    /** 자동 종료로 변경한 행의 변경자 표시(사용자 종료와 구분). */
    static final String AUTO_CLOSE_ACTOR = "SYSTEM_AUTO_CLOSE";

    private final InquiryMapper mapper;

    /**
     * 메소드명 : closeExpiredAnswers
     * 하는 일  : 서울 시각 기준 now 에서 7일 전보다 먼저 답변된 ANSWERED 문의를 CLOSED 로 바꾼다.
     * @return 종료한 건수
     * <pre>[사용처] InquiryAutoCloseScheduler</pre>
     */
    @Transactional // 쓰기. 외부 호출 없음
    public int closeExpiredAnswers() {
        return closeAnsweredBefore(DateTimeUtils.now().minusDays(AUTO_CLOSE_DAYS));
    }

    /** 기준 시각을 주입할 수 있게 분리한 진입점(테스트용). 한 문장 UPDATE 라 중복 실행에도 안전하다. */
    @Transactional
    int closeAnsweredBefore(LocalDateTime cutoff) {
        int count = mapper.closeAnsweredBefore(cutoff, AUTO_CLOSE_ACTOR);
        log.info("[문의] 자동 종료: count={}", count);
        return count;
    }
}

/* [코드 리뷰] 읽고 쓰는 두 단계가 아니라 조건부 UPDATE 한 번이라 경합에 안전하다. answer_* 컬럼은 건드리지 않는다.
 * [초보자 핵심 개념] 배치도 서비스의 @Transactional 안에서 실행해야 롤백 경계가 생긴다. */
