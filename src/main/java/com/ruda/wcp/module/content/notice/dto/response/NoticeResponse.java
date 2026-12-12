package com.ruda.wcp.module.content.notice.dto.response;

import java.time.LocalDateTime;

import com.ruda.wcp.module.content.notice.model.Notice;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notice.dto.response.NoticeResponse
 * 프로그램 목적: 공지 1건 응답
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
public record NoticeResponse(
        Long noticeId,
        String category,
        String title,
        String body,
        String pinned,
        String status,
        Integer views,
        LocalDateTime createdAt) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(NoticeResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param notice 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static NoticeResponse from(Notice notice) {
        return new NoticeResponse(notice.getNoticeId(), notice.getCategoryNm(), notice.getNoticeTitle(), notice.getNoticeCntnt(),
                notice.getPinYn(), notice.getNoticeStatusCode(), notice.getViewCnt(), notice.getCreatedAt());
    }
}
