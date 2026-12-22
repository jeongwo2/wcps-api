package com.ruda.wcp.module.content.notice.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.response.ExportFile;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.util.ExcelUtils;
import com.ruda.wcp.global.util.ExcelUtils.ExcelColumn;
import com.ruda.wcp.global.util.MaskingUtils;
import com.ruda.wcp.module.content.notice.NoticeErrorCode;
import com.ruda.wcp.module.content.notice.dto.NoticeAdminRequests;
import com.ruda.wcp.module.content.notice.dto.NoticeAdminResponses;
import com.ruda.wcp.module.content.notice.mapper.NoticeAdminMapper;
import com.ruda.wcp.shared.auth.AdministratorChecker;
import com.ruda.wcp.shared.log.AccessAction;
import com.ruda.wcp.shared.log.LogRecorder;

import lombok.RequiredArgsConstructor;

import static com.ruda.wcp.module.content.notice.NoticeCodes.EXPORT_MAX;
import static com.ruda.wcp.module.content.notice.NoticeCodes.EXPORT_SHEET;
import static com.ruda.wcp.module.content.notice.NoticeCodes.SCOPE_DEPT;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notice.service.NoticeReadService
 * 프로그램 목적: 공지 열람 현황·열람 명단 엑셀
 *  - 업무 설명: 열람률(소수 1자리)과 부서별 현황을 집계하고, 명단 엑셀은 사유 입력 후 개인정보 접근 이력을 남긴다. 화면 명단의 이름은 마스킹한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 열람 요약·부서별·명단 조회  2) 명단 엑셀(접근 이력)
 * 코딩 순서 : ① 열람 현황 ② 명단 엑셀 ③ 집계 보조
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * 2026.12.15  WCPS    최초작성 (설계서 SDS-CSM_NOTI_MGT)
 * 2026.12.22  WCPS    NoticeAdminService(626줄)를 책임별로 분리 — 동작·API 변경 없음
 * ============================================================================
 */

@Service // 업무 로직 Bean 등록
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본은 조회 전용. 쓰기 메서드만 @Transactional
public class NoticeReadService {

    private static final String LOG_TARGET_TYPE = "NOTICE_READER";
    private static final String READ_EXPORT_PREFIX = "공지열람명단";
    private static final int EXPORT_REASON_MIN = 10;

    private final NoticeAdminMapper mapper;
    private final AdministratorChecker administratorChecker;
    private final LogRecorder logRecorder;
    private final NoticeDeptExpander deptExpander;

    // ================================================================== 열람 현황

    /**
     * 메소드명 : getReads
     * 하는 일  : 열람 현황(요약 + 부서별 집계(열람률 낮은 순) + 명단(이름 마스킹))을 조회한다.
     * @param noticeId 공지 ID
     * @param c 명단 조건
     * @return 열람 현황
     */
    public NoticeAdminResponses.ReadView getReads(Long noticeId, NoticeAdminRequests.ReadSearch c) {
        administratorChecker.requireAdministrator();
        CamelHashMap n = mapper.selectNoticeDetail(noticeId, DateTimeUtils.now())
                .orElseThrow(() -> new BusinessException(NoticeErrorCode.NOTICE_NOT_FOUND));
        List<Long> deptIds = readDeptIds(noticeId, n.getString("scope"));
        List<NoticeAdminResponses.DeptRead> byDept = mapper.selectReadByDept(noticeId, deptIds).stream()
                .map(r -> new NoticeAdminResponses.DeptRead(r.getString("deptNm"), r.getLong("targetCnt", 0), r.getLong("readCnt", 0),
                        rate(r.getLong("readCnt", 0), r.getLong("targetCnt", 0)))).toList();
        PageResponse<NoticeAdminResponses.Reader> readers = PageResponse.ofLoaded(mapper.countReaders(noticeId, deptIds, c), c,
                () -> mapper.selectReaders(noticeId, deptIds, c, null).stream().map(r -> toReader(r, true)).toList());
        return new NoticeAdminResponses.ReadView(readStat(noticeId, n.getString("scope")), byDept, readers);
    }

    /**
     * 메소드명 : exportReaders
     * 하는 일  : 열람 명단 엑셀. 개인정보 접근 이력(사유 포함)을 먼저 저장하고 성공해야만 실명 명단을 만든다.
     * @param noticeId 공지 ID
     * @param req 조건·사유
     * @param clientIp 접속 IP
     * @return 엑셀 파일
     * @throws BusinessException NTC_012 사유 누락, NTC_013 건수 초과, COM_403 접근 이력 저장 실패
     * <pre>
     *  [사용처] NoticeAdminController.exportReaders
     *  [주의] 사유를 URL 에 남기지 않으려고 POST 로 받는다. 이름은 실명이므로 접근 이력 저장 실패 시 파일을 만들지 않는다.
     * </pre>
     */
    public ExportFile exportReaders(Long noticeId, NoticeAdminRequests.ReadExport req, String clientIp) {
        String loginId = administratorChecker.requireAdministrator();
        String reason = req.reason() == null ? "" : req.reason().trim();
        if (reason.length() < EXPORT_REASON_MIN || reason.length() > NoticeAdminRequests.REASON_MAX) {
            throw new BusinessException(NoticeErrorCode.EXPORT_REASON_REQUIRED);
        }
        CamelHashMap n = mapper.selectNoticeDetail(noticeId, DateTimeUtils.now())
                .orElseThrow(() -> new BusinessException(NoticeErrorCode.NOTICE_NOT_FOUND));
        List<Long> deptIds = readDeptIds(noticeId, n.getString("scope"));
        NoticeAdminRequests.ReadSearch c = new NoticeAdminRequests.ReadSearch();
        c.setReadYn(req.readYn());
        c.setDeptId(req.deptId());
        if (mapper.countReaders(noticeId, deptIds, c) > EXPORT_MAX) {
            throw new BusinessException(NoticeErrorCode.EXPORT_TOO_MANY);
        }
        logRecorder.recordPersonalDataAccess(loginId, LOG_TARGET_TYPE, String.valueOf(noticeId), AccessAction.EXPORT.code(), reason, clientIp);
        List<NoticeAdminResponses.Reader> rows = mapper.selectReaders(noticeId, deptIds, c, EXPORT_MAX).stream().map(r -> toReader(r, false)).toList();
        List<ExcelColumn<NoticeAdminResponses.Reader>> columns = List.of(new ExcelColumn<>("부서", NoticeAdminResponses.Reader::deptNm),
                new ExcelColumn<>("이름", NoticeAdminResponses.Reader::userNmMasked), new ExcelColumn<>("첫 열람일시", NoticeAdminResponses.Reader::firstReadAt));
        return ExcelUtils.toTimestampedExportFile(READ_EXPORT_PREFIX, EXPORT_SHEET, columns, rows);
    }

    public NoticeAdminResponses.ReadStat readStat(Long noticeId, String scope) {
        List<Long> deptIds = readDeptIds(noticeId, scope);
        long target = mapper.countTargetUsers(deptIds);
        long read = mapper.countReadUsers(noticeId, deptIds);
        return new NoticeAdminResponses.ReadStat(target, read, rate(read, target));
    }

    /** scope=DEPT 면 대상 부서(하위 포함)를 펼친 부서 ID 목록, 전사면 null(전체 사용자). */
    private List<Long> readDeptIds(Long noticeId, String scope) {
        if (!SCOPE_DEPT.equals(scope)) {
            return null;
        }
        List<NoticeAdminRequests.Target> targets = mapper.selectNoticeTargets(noticeId).stream()
                .map(t -> new NoticeAdminRequests.Target(t.getLong("deptId"), t.getString("includeSubYn"))).toList();
        return targets.isEmpty() ? List.of(-1L) : deptExpander.expandDepts(targets); // 대상이 없으면 아무도 포함하지 않는다
    }

    private static Double rate(long read, long target) {
        return target == 0 ? null : Math.round(read * 1000.0 / target) / 10.0;
    }

    private static NoticeAdminResponses.Reader toReader(CamelHashMap r, boolean mask) {
        String name = r.getString("userNm");
        return new NoticeAdminResponses.Reader(r.getString("deptNm"), mask ? MaskingUtils.maskName(name) : name, r.getLocalDateTime("firstReadAt"));
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 열람 현황 조회와 명단 엑셀 다운로드.
 * - 데이터 흐름: 요청 → 관리자 확인 → (사유 검증) → 건수 상한 → 접근 이력 → 조회 → 엑셀
 * - 개선점: TODO:[개선안] 상태 문자열·액션 문자열을 enum 으로 전환(후속 단계).
 * [초보자 핵심 개념]
 * 1) 개인정보 접근 이력: 이름이 담긴 명단을 내려받으면 누가·왜·언제 받았는지 남긴다.
 * 2) 마스킹: 화면에는 이름 일부를 가리고, 사유를 남긴 엑셀에만 원문을 담는다.
 * ============================================================================
 */
