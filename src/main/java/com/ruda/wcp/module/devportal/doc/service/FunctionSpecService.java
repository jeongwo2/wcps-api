package com.ruda.wcp.module.devportal.doc.service;

import java.util.List;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.excel.ExcelUtils;
import com.ruda.wcp.global.excel.ExcelUtils.ExcelColumn;
import com.ruda.wcp.module.devportal.doc.dto.FunctionSpecs.TraceRow;
import com.ruda.wcp.module.access.program.mapper.ProgramMapper;
import com.ruda.wcp.module.devportal.doc.dto.FunctionSpecs;
import com.ruda.wcp.module.devportal.doc.mapper.FunctionSpecMapper;
import com.ruda.wcp.module.devportal.support.dto.DevPage;
import com.ruda.wcp.module.devportal.support.service.DeveloperChecker;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: FunctionSpecService.java
 * 프로그램 목적: 화면 프로그램을 중심으로 기존 문서, API 권한 매핑, 테이블 사용처를 연결한다.
 * 코딩 순서: 개발자 메뉴 권한 확인 → 화면 및 연결 조회 → 화면 응답 또는 XLSX 구성
 * 변경이력: 2026.12.28 추적표에 DB 연결 수와 소스 경로를 포함하고 내보내기 대상 수 제한
 * ============================================================================
 */
@Service // 기능 명세 업무 로직을 등록한다.
@RequiredArgsConstructor
@Transactional(readOnly = true) // 기능 명세와 연결 정보를 읽는다.
public class FunctionSpecService {
    private static final String MENU = "DVP_FUNC_DOC";
    private static final int MAX_EXPORT_ROWS = 10_000;
    private static final List<ExcelColumn<TraceRow>> TRACE_COLUMNS = List.of(
            new ExcelColumn<>("화면 ID", row -> row.screen().screenId()),
            new ExcelColumn<>("화면명", row -> row.screen().screenNm()),
            new ExcelColumn<>("모듈", row -> row.screen().bizMod()),
            new ExcelColumn<>("화면 경로", row -> row.screen().screenUrl()),
            new ExcelColumn<>("명세 상태", row -> row.screen().specStatusCode()),
            new ExcelColumn<>("소스 경로", TraceRow::sourcePath),
            new ExcelColumn<>("연관 API 수", TraceRow::apiCount),
            new ExcelColumn<>("연관 테이블 수", TraceRow::tableCount));

    private final FunctionSpecMapper mapper;
    private final ProgramMapper programMapper;
    private final DeveloperChecker checker;

    public DevPage<FunctionSpecs.Row> list(PageCondition page, String q, String biz, boolean includeInactive) {
        checker.requireDeveloper(MENU);
        String pattern = com.ruda.wcp.global.util.StringUtils.toLikePattern(q);
        long count = mapper.countFunctions(pattern, biz, includeInactive);
        List<FunctionSpecs.Row> rows = count <= page.getOffset() ? List.of()
                : mapper.selectFunctions(pattern, biz, includeInactive, page.getSize(), page.getOffset()).stream()
                        .map(FunctionSpecs.Row::from).toList();
        return new DevPage<>(rows, count);
    }

    public FunctionSpecs.Detail detail(Long id) {
        CamelHashMap row = find(id);
        return new FunctionSpecs.Detail(FunctionSpecs.Row.from(row), row.getString("summary"), row.getString("content"),
                row.getString("sourcePath"));
    }

    public FunctionSpecs.Items<FunctionSpecs.Api> apis(Long id) {
        find(id);
        return new FunctionSpecs.Items<>(programMapper.selectApiMappings(List.of(id)).stream()
                .map(FunctionSpecs.Api::from).toList());
    }

    public FunctionSpecs.Items<FunctionSpecs.Table> tables(Long id) {
        Long docId = find(id).getLong("docId");
        return new FunctionSpecs.Items<>(docId == null ? List.of()
                : mapper.selectTables(docId).stream().map(FunctionSpecs.Table::new).toList());
    }

    public FunctionSpecs.Sources sources(Long id) {
        String sourcePath = StringUtils.trimToNull(find(id).getString("sourcePath"));
        return new FunctionSpecs.Sources(sourcePath == null ? List.of() : List.of(sourcePath));
    }

    /**
     * [2 단계] 기능 명세 검색 조건으로 XLSX를 만든다.
     * [주의] 실제 내보낼 행에 한 건을 더 조회하여 제한 초과를 판단한다.
     * 명세 유무를 DB에서 먼저 걸러서 숨겨진 행이 파일 생성 한도에 포함되지 않게 한다.
     */
    public byte[] export(String q, String biz, boolean includeInactive, boolean includeNone) {
        checker.requireDeveloper(MENU);
        String pattern = com.ruda.wcp.global.util.StringUtils.toLikePattern(q);
        List<CamelHashMap> rows = mapper.selectTraceRows(pattern, biz, includeInactive, includeNone, MAX_EXPORT_ROWS + 1);
        if (rows.size() > MAX_EXPORT_ROWS) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        return ExcelUtils.toBytes("기능 추적표", TRACE_COLUMNS, rows.stream().map(TraceRow::from).toList());
    }

    private CamelHashMap find(Long id) {
        checker.requireDeveloper(MENU);
        CamelHashMap row = mapper.selectFunction(id);
        if (row == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND);
        }
        return row;
    }
}

/*
 * [코드 리뷰] 메뉴 권한 확인 후 조회한다. 추적표는 화면당 개별 DB 호출 없이 집계 결과를 ExcelUtils에 전달한다.
 * [핵심 개념] 1) 조회 전용 트랜잭션에서 명세를 읽는다. 2) 한 건 초과 조회로 결과를 잘라서 성공하는 일을 막는다.
 */
