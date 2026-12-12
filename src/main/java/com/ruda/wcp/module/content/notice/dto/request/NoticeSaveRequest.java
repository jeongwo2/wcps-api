package com.ruda.wcp.module.content.notice.dto.request;

import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.content.notice.model.Notice;

import jakarta.validation.constraints.NotBlank;
import com.ruda.wcp.module.content.notice.NoticePatterns;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notice.dto.request.NoticeSaveRequest
 * 프로그램 목적: 공지 등록·수정 요청. 두 요청의 항목이 같아 DTO 하나를 공용한다
 *  - 업무 설명: 조회수는 요청으로 받지 않는다(등록 시 0, 이후 조회 시 서버가 증가).
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class NoticeSaveRequest {

    @NotBlank
    @Size(max = 30)
    private String category;

    @NotBlank
    @Size(max = 100)
    private String title;

    @NotBlank
    @Size(max = 2000)
    private String body;

    @NotBlank
    @YesNo
    private String pinned;

    @NotBlank
    @Pattern(regexp = NoticePatterns.STATUS)
    private String status;

    /**
     * 메소드명 : toModel
     * 하는 일  : 요청 DTO 를 저장용 모델로 변환한다. PK·감사 컬럼은 요청에서 받지 않고 Service 가 채운다.
     * @param noticeId 입력값
     * @return 저장용 모델
     * <pre>
     *  [사용처] Service 의 등록·수정
     * </pre>
     */
    public Notice toModel(Long noticeId) {
        Notice notice = new Notice();
        notice.setNoticeId(noticeId);
        notice.setCategoryNm(category);
        notice.setNoticeTitle(title);
        notice.setNoticeCntnt(body);
        notice.setPinYn(pinned);
        notice.setNoticeStatusCode(status);
        return notice;
    }
}
