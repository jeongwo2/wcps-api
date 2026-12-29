package com.ruda.wcp.module.content.notice.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.module.content.notice.NoticeErrorCode;
import com.ruda.wcp.module.content.notice.dto.request.NoticeSaveRequest;
import com.ruda.wcp.module.content.notice.dto.request.NoticeSearchRequest;
import com.ruda.wcp.module.content.notice.dto.request.NoticeStatusRequest;
import com.ruda.wcp.module.content.notice.dto.response.NoticeResponse;
import com.ruda.wcp.module.content.notice.mapper.NoticeMapper;
import com.ruda.wcp.module.content.notice.model.Notice;
import com.ruda.wcp.global.security.AdministratorChecker;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notice.service.NoticeService
 * 프로그램 목적: 공지 관리 조회·등록·수정·게시 상태 변경·삭제
 *  - 업무 설명: 최고관리자만 접근한다. 사용자용 조회는 NoticePortalService 가 담당한다.
 *    공지 본문은 텍스트로만 취급하며 화면은 textContent 로 출력한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.18  WCPS    사용자용 게시 공지 목록·상세 조회 추가(로그인 사용자, 게시 중인 공지만, 상세 조회 시 조회수 증가)
 * 2026.12.15  WCPS    상세 조회 시 열람 기록(tb_notice_read) 저장, 예약·종료 공지는 사용자 조회에서 제외
 * 2026.12.29  WCPS    사용자용 조회를 NoticePortalService 로 분리
 * ============================================================================
 */
@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NoticeService {

    private final NoticeMapper noticeMapper;
    private final AdministratorChecker administratorChecker;

    /**
     * 메소드명 : getNotices
     * 하는 일  : 관리자 화면용 공지 목록을 검색·페이징 조회한다.
     * @param condition 검색 조건·페이지 정보
     * @return 목록과 전체 건수
     * @throws BusinessException COM_403 관리자 아님
     * <pre>
     *  [사용처] NoticeController.getNotices
     * </pre>
     */
    public PageResponse<NoticeResponse> getNotices(NoticeSearchRequest condition) {
        administratorChecker.requireAdministrator();
        return getNoticePage(condition);
    }

    /**
     * 메소드명 : createNotice
     * 하는 일  : 공지를 등록한다. 작성자 등 감사 컬럼은 서버가 채운다.
     * @param request 공지 등록 요청
     * @return 등록된 공지
     * @throws BusinessException COM_403
     * <pre>
     *  [사용처] NoticeController.createNotice
     * </pre>
     */
    @Transactional
    public NoticeResponse createNotice(NoticeSaveRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        Notice notice = request.toModel(null);
        notice.markCreatedBy(loginId);
        noticeMapper.insertNotice(notice);
        log.info("[공지] 등록 완료: noticeId={}", notice.getNoticeId());
        return NoticeResponse.from(findNotice(notice.getNoticeId()));
    }

    /**
     * 메소드명 : updateNotice
     * 하는 일  : 공지를 수정한다. 조회수는 수정 대상이 아니라 그대로 유지한다.
     * @param noticeId 공지 PK
     * @param request 공지 수정 요청
     * @return 수정된 공지
     * @throws BusinessException NOTICE_NOT_FOUND, COM_403
     * <pre>
     *  [사용처] NoticeController.updateNotice
     * </pre>
     */
    @Transactional
    public NoticeResponse updateNotice(Long noticeId, NoticeSaveRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        findNotice(noticeId);
        Notice notice = request.toModel(noticeId);
        notice.markUpdatedBy(loginId);
        noticeMapper.updateNotice(notice); // 조회수는 수정하지 않는다
        log.info("[공지] 수정 완료: noticeId={}", noticeId);
        return NoticeResponse.from(findNotice(noticeId));
    }

    /**
     * 메소드명 : updateStatus
     * 하는 일  : 공지 게시 상태(게시·숨김)만 바꾼다.
     * @param noticeId 공지 PK
     * @param request 상태 변경 요청
     * @throws BusinessException NOTICE_NOT_FOUND, COM_403
     * <pre>
     *  [사용처] NoticeController.updateStatus
     * </pre>
     */
    @Transactional
    public void updateStatus(Long noticeId, NoticeStatusRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        if (noticeMapper.updateNoticeStatus(noticeId, request.getStatusCode(), loginId) == 0) {
            throw new BusinessException(NoticeErrorCode.NOTICE_NOT_FOUND);
        }
        log.info("[공지] 상태 변경 완료: noticeId={}, status={}", noticeId, request.getStatusCode());
    }

    /**
     * 메소드명 : deleteNotice
     * 하는 일  : 공지를 삭제한다. 삭제된 행이 없으면 대상이 없는 것으로 본다.
     * @param noticeId 공지 PK
     * @throws BusinessException NOTICE_NOT_FOUND, COM_403
     * <pre>
     *  [사용처] NoticeController.deleteNotice
     * </pre>
     */
    @Transactional
    public void deleteNotice(Long noticeId) {
        administratorChecker.requireAdministrator();
        if (noticeMapper.deleteNotice(noticeId) == 0) {
            throw new BusinessException(NoticeErrorCode.NOTICE_NOT_FOUND);
        }
        log.info("[공지] 삭제 완료: noticeId={}", noticeId);
    }

    /**
     * 메소드명 : getNoticePage
     * 하는 일  : 공지 목록 공통 조회. 건수가 0 이면 목록 조회 쿼리를 생략한다.
     * @param condition 검색 조건·페이지 정보
     * @return 목록과 전체 건수
     * <pre>
     *  [사용처] getNotices
     * </pre>
     */
    private PageResponse<NoticeResponse> getNoticePage(NoticeSearchRequest condition) {
        long totalCount = noticeMapper.countNoticeList(condition);
        if (totalCount == 0) {
            return PageResponse.of(List.of(), 0, condition);
        }
        List<NoticeResponse> content = noticeMapper.selectNoticeList(condition).stream().map(NoticeResponse::from).toList();
        return PageResponse.of(content, totalCount, condition);
    }

    /**
     * 메소드명 : findNotice
     * 하는 일  : 공지 1건을 조회하고 없으면 예외를 던진다.
     * @param noticeId 공지 PK
     * @return 공지
     * @throws BusinessException NOTICE_NOT_FOUND
     * <pre>
     *  [사용처] create·update 후 응답 조립
     * </pre>
     */
    private Notice findNotice(Long noticeId) {
        return noticeMapper.selectNotice(noticeId).orElseThrow(() -> new BusinessException(NoticeErrorCode.NOTICE_NOT_FOUND));
    }
}

/* ============================================================================
 * [코드 리뷰] 공지 관리 서비스. 데이터 흐름: 관리자 확인 → 공지 SQL → 응답.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 관리자 확인: 화면 메뉴를 숨겨도 서버에서 다시 검사한다.
 * 2) 존재 여부 숨기기: 없는 대상은 같은 404 로 응답한다.
 * ============================================================================
 */
