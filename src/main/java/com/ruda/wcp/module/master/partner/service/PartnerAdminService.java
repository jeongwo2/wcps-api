package com.ruda.wcp.module.master.partner.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.api.ExportFile;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.excel.ExcelUtils;
import com.ruda.wcp.global.excel.ExcelUtils.ExcelColumn;
import com.ruda.wcp.module.master.partner.PartnerErrorCode;
import com.ruda.wcp.module.master.partner.dto.PartnerRequests;
import com.ruda.wcp.module.master.partner.dto.PartnerResponses;
import com.ruda.wcp.module.master.partner.mapper.PartnerMapper;
import com.ruda.wcp.global.security.AdministratorChecker;
import com.ruda.wcp.global.security.CurrentUserProvider;
import com.ruda.wcp.global.audit.HistoryMapper;
import com.ruda.wcp.global.audit.AccessAction;
import com.ruda.wcp.global.audit.LogRecorder;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: PartnerAdminService.java
 * 프로그램 목적: 거래처 관리 API의 권한과 조회·저장·다운로드 경계를 관리한다.
 * 변경이력: 2026.12.28 목록·상세·중복·등록·수정·사용 변경·이력·엑셀 구현
 * ============================================================================
 */
@Service // 거래처 관리 업무 진입점
@RequiredArgsConstructor
@Transactional(readOnly = true) // 변경과 접속 감사는 각각 쓰기 트랜잭션 사용
public class PartnerAdminService {
    private static final long MENU_ID = 104010000L;
    private static final int MAX_EXPORT = 10_000;
    private static final List<ExcelColumn<PartnerResponses.Row>> EXPORT_COLUMNS = List.of(
            new ExcelColumn<>("거래처 코드", PartnerResponses.Row::bpCode),
            new ExcelColumn<>("거래처명", PartnerResponses.Row::bpNm),
            new ExcelColumn<>("거래처 구분", PartnerResponses.Row::bpTypeCode),
            new ExcelColumn<>("국가", PartnerResponses.Row::nationCode),
            new ExcelColumn<>("사업자등록번호", PartnerResponses.Row::bizRegNo),
            new ExcelColumn<>("대표자명", PartnerResponses.Row::ceoNm),
            new ExcelColumn<>("사용 여부", PartnerResponses.Row::useYn),
            new ExcelColumn<>("최종 수정 시각", PartnerResponses.Row::updatedAt));

    private final PartnerMapper mapper;
    private final PartnerWriter writer;
    private final HistoryMapper historyMapper;
    private final LogRecorder logRecorder;
    private final CurrentUserProvider currentUser;
    private final AdministratorChecker administrator;

    public PageResponse<PartnerResponses.Row> getList(PartnerRequests.Search search) {
        require(Action.READ);
        return PageResponse.ofLoaded(mapper.selectCount(search), search,
                () -> mapper.selectList(search).stream().map(PartnerResponses.Row::from).toList());
    }

    public PartnerResponses.Detail getDetail(Long id) {
        require(Action.READ);
        CamelHashMap row = writer.find(id);
        return PartnerResponses.Detail.from(row, mapper.selectContacts(id).stream().map(PartnerResponses.Contact::from).toList());
    }

    public PartnerResponses.Duplicate checkDuplicate(String number, Long id) {
        require(Action.READ);
        return duplicate(PartnerWriter.normalizeNumber(number, true), id);
    }

    /** 저장 트랜잭션이 롤백된 뒤 기존 행의 공개 요약만 확인한다. */
    public PartnerResponses.Duplicate duplicateAfterRollback(String number) {
        require(Action.READ);
        return duplicate(number, null);
    }

    private PartnerResponses.Duplicate duplicate(String number, Long id) {
        return PartnerResponses.Duplicate.from(number == null ? null : mapper.selectByBizRegNo(number, id));
    }

    @Transactional // 마스터, 담당자와 이력을 함께 커밋한다.
    public PartnerResponses.Saved create(PartnerRequests.Save request) {
        return PartnerResponses.Saved.from(writer.create(request, require(Action.CREATE)));
    }

    @Transactional // 이전 버전 검증을 통과한 저장만 반영한다.
    public PartnerResponses.Updated update(Long id, PartnerRequests.Save request) {
        CamelHashMap row = writer.update(id, request, require(Action.UPDATE));
        return new PartnerResponses.Updated(id, row.getLocalDateTime("updatedAt"));
    }

    @Transactional // 상태와 사유를 이력과 함께 반영한다.
    public PartnerResponses.Use changeUse(Long id, PartnerRequests.Use request) {
        CamelHashMap row = writer.changeUse(id, request, require(Action.UPDATE));
        return new PartnerResponses.Use(row.getString("useYn"), row.getLocalDateTime("updatedAt"));
    }

    public PageResponse<PartnerResponses.History> getHistories(Long id, PageCondition page) {
        require(Action.READ);
        String code = writer.find(id).getString("bpCode");
        return PageResponse.ofLoaded(historyMapper.countResourceHistory(PartnerWriter.TARGET, id, code), page,
                () -> historyMapper.selectResourceHistory(PartnerWriter.TARGET, id, code, page).stream()
                        .map(PartnerResponses.History::from).toList());
    }

    /** [2 단계] 화면과 같은 범위를 조회하고, 감사 기록이 저장된 파일만 반환한다. */
    @Transactional
    public ExportFile export(PartnerRequests.Export request, String clientIp) {
        String actor = require(Action.EXPORT);
        String reason = PartnerWriter.requireReason(request.reason());
        List<CamelHashMap> rows = mapper.selectForExport(request.toSearch(), MAX_EXPORT + 1);
        if (rows.size() > MAX_EXPORT) {
            throw new BusinessException(PartnerErrorCode.EXPORT_LIMIT);
        }
        ExportFile file = ExcelUtils.toTimestampedExportFile("partners-", "거래처", EXPORT_COLUMNS,
                rows.stream().map(PartnerResponses.Row::from).toList());
        logRecorder.recordPersonalDataAccess(actor, PartnerWriter.TARGET, LogRecorder.TARGET_LIST,
                AccessAction.EXPORT.code(), reason, clientIp);
        return file;
    }

    private String require(Action action) {
        String actor = currentUser.getLoginId();
        // 메뉴 배정 전에는 설계의 시스템 관리자 개발 경로를 사용한다.
        if (administrator.isAdministrator(actor) || mapper.countPermission(actor, MENU_ID, action.name()) > 0) {
            return actor;
        }
        throw new BusinessException(PartnerErrorCode.FORBIDDEN);
    }

    private enum Action { READ, CREATE, UPDATE, EXPORT }
}

/*
 * [코드 리뷰] 경로별 버튼 권한을 확인하고 공통 이력·다운로드 계층을 재사용한다.
 * [핵심 개념] 1) 목록·다운로드는 같은 검색 조건을 사용한다. 2) 접속 감사 실패 시 파일이 반환되지 않는다.
 */
