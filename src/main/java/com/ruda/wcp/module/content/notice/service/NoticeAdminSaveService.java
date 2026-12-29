package com.ruda.wcp.module.content.notice.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.util.StringUtils;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.content.notice.NoticeErrorCode;
import com.ruda.wcp.module.content.notice.dto.NoticeAdminRequests;
import com.ruda.wcp.module.content.notice.dto.NoticeAdminResponses;
import com.ruda.wcp.module.content.notice.mapper.NoticeAdminMapper;
import com.ruda.wcp.global.security.AdministratorChecker;
import com.ruda.wcp.global.audit.HistoryRecorder;

import lombok.RequiredArgsConstructor;

import static com.ruda.wcp.module.content.notice.NoticeCodes.HISTORY_TITLE_MAX;
import static com.ruda.wcp.module.content.notice.NoticeCodes.SCOPE_DEPT;
import static com.ruda.wcp.module.content.notice.NoticeCodes.ST_DELETED;
import static com.ruda.wcp.module.content.notice.NoticeCodes.ST_DRAFT;
import static com.ruda.wcp.module.content.notice.NoticeCodes.ST_PUBLISHED;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notice.service.NoticeAdminSaveService
 * 프로그램 목적: 공지 임시저장·게시·예약 저장
 *  - 업무 설명: 저장 상태는 DRAFT/PUBLISHED 이며 게시 시 본문·기간·대상 부서·첨부·고정 한도를 검증한다. 본문은 태그를 제거한 텍스트만 저장한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 저장 검증  2) 대상 부서 교체  3) 변경 이력
 * 코딩 순서 : ① 행 잠금·상태 확인 ② 검증 ③ 저장(낙관적 잠금) ④ 대상 교체 ⑤ 이력
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * 2026.12.15  WCPS    최초작성 (설계서 SDS-CSM_NOTI_MGT)
 * 2026.12.22  WCPS    NoticeAdminService(626줄)를 책임별로 분리 — 동작·API 변경 없음
 * ============================================================================
 */

@Service // 업무 로직 Bean 등록
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본은 조회 전용. 저장 메서드만 @Transactional
public class NoticeAdminSaveService {

    private final NoticeAdminMapper mapper;
    private final AdministratorChecker administratorChecker;
    private final HistoryRecorder historyRecorder;
    private final NoticePinService pinService;

    // ================================================================== 저장

    /**
     * 메소드명 : saveNotice
     * 하는 일  : 공지를 등록(noticeId=null)하거나 수정한다. DRAFT 는 제목만, PUBLISH 는 기간·본문·대상·첨부·고정 상한을 모두 검증한다.
     * @param noticeId 수정이면 공지 ID, 등록이면 null
     * @param req 저장 요청
     * @return 저장 결과(화면 상태, 새 version)
     * @throws BusinessException NTC_002~010, COM_409(version 충돌)
     * <pre>
     *  [사용처] NoticeAdminController.createNotice / updateNotice
     *  [3 단계] 핵심 로직: 1) 입력 정리·검증 2) 행 잠금·상태 확인 3) 저장 4) 대상 부서 교체 5) 이력
     * </pre>
     */
    @Transactional
    public NoticeAdminResponses.SaveResult saveNotice(Long noticeId, NoticeAdminRequests.NoticeSave req) {
        String actor = administratorChecker.requireAdministrator();
        boolean publish = "PUBLISH".equals(req.action());
        LocalDateTime now = DateTimeUtils.now();
        CamelHashMap before = null;
        if (noticeId != null) { // 수정: 행 잠금 후 현재 상태 확인
            before = mapper.selectNoticeForUpdate(noticeId).orElseThrow(() -> new BusinessException(NoticeErrorCode.NOTICE_NOT_FOUND));
            if (req.version() == null) {
                throw new BusinessException(CommonErrorCode.INVALID_INPUT);
            }
            String cur = before.getString("statusCode");
            if (ST_DELETED.equals(cur) || (!publish && ST_PUBLISHED.equals(cur))) { // 삭제 공지 수정 불가, 게시중 공지는 임시저장 불가
                throw new BusinessException(NoticeErrorCode.STATE_INVALID);
            }
        }
        String body = cleanBody(req.body());
        LocalDateTime from = req.publishFrom() == null && publish ? now : req.publishFrom();
        List<NoticeAdminRequests.Target> targets = distinctTargets(req.targets());
        if (publish) {
            validatePublish(req, body, from, targets);
        }
        if (SCOPE_DEPT.equals(req.scope()) && !targets.isEmpty()) {
            validateDepts(targets);
        }
        boolean pin = YesNo.Y.equals(req.pinYn());
        if (pin && (req.pinOrdr() == null || (req.pinTo() != null && from != null && req.pinTo().isBefore(from)))) {
            throw new BusinessException(NoticeErrorCode.PIN_INVALID);
        }
        if (publish && pin) {
            pinService.checkPinLimit(noticeId, from, req.publishTo() != null ? req.publishTo() : req.pinTo());
        }
        CamelHashMap row = new CamelHashMap().set("title", req.title().trim()).set("categoryNm", req.categoryNm().trim()).set("body", body)
                .set("pinYn", req.pinYn()).set("pinOrdr", pin ? req.pinOrdr() : null).set("pinTo", pin ? req.pinTo() : null)
                .set("status", publish ? ST_PUBLISHED : ST_DRAFT).set("scope", req.scope())
                .set("targetDeptId", SCOPE_DEPT.equals(req.scope()) && !targets.isEmpty() ? targets.get(0).deptId() : null)
                .set("urgentYn", req.urgentYn()).set("postStartDate", from == null ? null : from.toLocalDate())
                .set("postEndDate", req.publishTo() == null ? null : req.publishTo().toLocalDate()).set("fileGrpId", req.fileGrpId())
                .set("publishFrom", from).set("publishTo", req.publishTo()).set("notifyYn", req.notifyYn())
                .set("postDeptId", req.postDeptId()).set("actor", actor);
        Long id = noticeId;
        if (noticeId == null) {
            mapper.insertNotice(row);
            id = row.getLong("noticeId");
        } else if (mapper.updateNotice(noticeId, row, req.version()) == 0) { // version(updated_at) 불일치 → 다른 사용자가 먼저 수정
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        replaceTargets(id, SCOPE_DEPT.equals(req.scope()) ? targets : List.of(), actor);
        historyRecorder.recordMasterChange(HistoryRecorder.TARGET_NOTICE, String.valueOf(id), org.apache.commons.lang3.StringUtils.truncate(req.title(), HISTORY_TITLE_MAX), id,
                noticeId == null ? HistoryRecorder.MASTER_CREATE : HistoryRecorder.MASTER_UPDATE,
                before == null ? null : "status=" + before.getString("statusCode"),
                "status=" + row.getString("status") + ", scope=" + req.scope() + ", bodyLen=" + body.length(), null);
        CamelHashMap saved = mapper.selectNoticeDetail(id, now).orElseThrow(() -> new BusinessException(NoticeErrorCode.NOTICE_NOT_FOUND));
        return new NoticeAdminResponses.SaveResult(id, saved.getString("dispStatus"), saved.getLocalDateTime("version"));
    }

    public String previewBody(String body) {
        administratorChecker.requireAdministrator();
        return cleanBody(body);
    }

    private static String cleanBody(String body) {
        return StringUtils.stripTags(StringUtils.nvl(body, "")).trim();
    }

    // ================================================================== 저장 검증

    /** PUBLISH 전용 검증: 본문, 기간, 부서 공지 대상, 첨부 검사 상태. */
    private void validatePublish(NoticeAdminRequests.NoticeSave req, String body, LocalDateTime from, List<NoticeAdminRequests.Target> targets) {
        if (body.isEmpty()) {
            throw new BusinessException(NoticeErrorCode.BODY_REQUIRED);
        }
        if (req.publishTo() != null && req.publishTo().isBefore(from)) {
            throw new BusinessException(NoticeErrorCode.PERIOD_INVALID);
        }
        if (SCOPE_DEPT.equals(req.scope()) && targets.isEmpty()) {
            throw new BusinessException(NoticeErrorCode.TARGET_REQUIRED);
        }
        if (req.fileGrpId() != null) {
            if (mapper.existsFileGrp(req.fileGrpId()) == 0) {
                throw new BusinessException(NoticeErrorCode.FILE_GROUP_INVALID);
            }
            if (mapper.countBlockedFiles(req.fileGrpId()) > 0) {
                throw new BusinessException(NoticeErrorCode.SCAN_BLOCKED);
            }
        }
    }

    /** 대상 부서가 모두 사용 중인지 확인한다(중복은 이미 제거됨). */
    private void validateDepts(List<NoticeAdminRequests.Target> targets) {
        List<Long> ids = targets.stream().map(NoticeAdminRequests.Target::deptId).toList();
        if (mapper.countActiveDepts(ids) != ids.size()) {
            throw new BusinessException(NoticeErrorCode.DEPT_INVALID);
        }
    }

    /** 같은 부서 중복을 합친다(하위 포함 Y 우선). */
    private static List<NoticeAdminRequests.Target> distinctTargets(List<NoticeAdminRequests.Target> src) {
        Map<Long, NoticeAdminRequests.Target> map = new HashMap<>();
        List<Long> order = new ArrayList<>();
        for (NoticeAdminRequests.Target t : src == null ? List.<NoticeAdminRequests.Target>of() : src) {
            String sub = t.includeSubYn() == null ? YesNo.Y : t.includeSubYn();
            if (!map.containsKey(t.deptId())) {
                order.add(t.deptId());
                map.put(t.deptId(), new NoticeAdminRequests.Target(t.deptId(), sub));
            } else if (YesNo.Y.equals(sub)) {
                map.put(t.deptId(), new NoticeAdminRequests.Target(t.deptId(), YesNo.Y));
            }
        }
        return order.stream().map(map::get).toList();
    }

    /** 대상 부서 교체(삭제 후 등록). */
    private void replaceTargets(Long noticeId, List<NoticeAdminRequests.Target> targets, String actor) {
        mapper.deleteNoticeTargets(noticeId);
        for (NoticeAdminRequests.Target t : targets) {
            mapper.insertNoticeTarget(noticeId, t.deptId(), t.includeSubYn(), actor);
        }
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 공지 저장 한 건의 검증·저장·이력.
 * - 데이터 흐름: 요청 → 관리자 확인 → (행 잠금) → 검증 → INSERT/조건부 UPDATE → 대상 교체 → 이력 → 상세 재조회
 * - 개선점: TODO:[개선안] 상태 문자열·액션 문자열을 enum 으로 전환(후속 단계).
 * [초보자 핵심 개념]
 * 1) 낙관적 잠금: 조회 시점의 version 으로 UPDATE 해서 먼저 수정한 사용자가 있으면 충돌로 알린다.
 * 2) Guard Clause: 잘못된 상태·입력은 앞에서 바로 예외로 끝내 중첩을 줄인다.
 * ============================================================================
 */
