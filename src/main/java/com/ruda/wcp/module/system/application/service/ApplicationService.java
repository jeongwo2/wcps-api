package com.ruda.wcp.module.system.application.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.response.AvailabilityResponse;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.response.ExportFile;
import com.ruda.wcp.global.util.ExcelUtils;
import com.ruda.wcp.global.util.ExcelUtils.ExcelColumn;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.system.application.SystemErrorCode;
import com.ruda.wcp.module.system.application.dto.request.SystemBaseRequest;
import com.ruda.wcp.module.system.application.dto.request.SystemSearchRequest;
import com.ruda.wcp.module.system.application.dto.request.SystemUpdateRequest;
import com.ruda.wcp.module.system.application.dto.response.SystemOperationSummaryResponse;
import com.ruda.wcp.module.system.application.dto.response.SystemResponse;
import com.ruda.wcp.module.system.application.mapper.ApplicationMapper;
import com.ruda.wcp.module.system.application.model.System;
import com.ruda.wcp.shared.auth.AdministratorChecker;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.application.service.ApplicationService
 * 프로그램 목적: 관리 대상 시스템(tb_sys)을 조회·등록·수정하고, 시스템별 운영 기준 현황을 집계한다.
 *  - 업무 설명: 시스템(tb_sys) ─< 보안정책·시스템설정·권한그룹·메뉴 등(sys_id FK). 사용 여부 변경은
 *               하위 운영 데이터를 삭제하지 않는다(소프트 전환). 메뉴관리 등 하위 업무가 존재 확인을 재사용한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 목록(단순·검색)·상세·시스템 존재 확인  2) 코드 중복 확인  3) 운영 기준 현황 집계
 *             4) 등록·수정(권한·형식·중복 검증, 낙관적 잠금)  5) 엑셀 다운로드
 * 코딩 순서 : ① 관리자 확인 → ② 검증(코드 중복) → ③ 저장(낙관적 잠금) → ④ 상세 응답
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    시스템 관리 CRUD·운영 기준 현황·엑셀 추가
 * 2026.11.12  WCPS    최초작성 (메뉴관리 시스템 선택)
 * ============================================================================
 */
@Service // 업무 로직 Bean 등록
@Slf4j
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본 읽기 전용 (변경 메서드만 쓰기 허용)
public class ApplicationService {

    private static final String EXPORT_SHEET_NAME = "시스템 목록";
    private static final String EXPORT_FILE_PREFIX = "시스템목록_";

    private final ApplicationMapper applicationMapper;
    private final AdministratorChecker administratorChecker;

    /**
     * 메소드명 : getSystems
     * 하는 일  : [1 단계] 시스템 목록 (useYn 이 없으면 전체) - 메뉴관리 등 시스템 선택용
     * @param useYn 사용 여부 필터 (Y/N, 선택)
     * @return 시스템 목록
     * @throws BusinessException COM_403 최고관리자 아님
     */
    public List<SystemResponse> getSystems(String useYn) {
        administratorChecker.requireAdministrator();
        return applicationMapper.selectSystemList(useYn).stream()
                .map(SystemResponse::from)
                .toList();
    }

    /**
     * 메소드명 : searchSystems
     * 하는 일  : [2 단계] 시스템 관리 목록 (키워드·사용여부 + 페이징). 건수 → 목록 순으로 조회
     * @param request 검색 조건(키워드·사용여부·페이지)
     * @return 페이징 응답 (content + 전체 건수)
     * @throws BusinessException COM_403
     */
    public PageResponse<SystemResponse> searchSystems(SystemSearchRequest request) {
        administratorChecker.requireAdministrator();
        long totalCount = applicationMapper.countSystemPage(request);
        List<SystemResponse> content = totalCount == 0 ? List.of()
                : applicationMapper.selectSystemPage(request).stream().map(SystemResponse::from).toList();
        return PageResponse.of(content, totalCount, request);
    }

    /**
     * 메소드명 : getSystem
     * 하는 일  : [1 단계] 시스템 상세
     * @throws BusinessException COM_404 없음, COM_403
     */
    public SystemResponse getSystem(Long sysId) {
        administratorChecker.requireAdministrator();
        return SystemResponse.from(findSystem(sysId));
    }

    /**
     * 메소드명 : getOperationSummary
     * 하는 일  : [2 단계] 시스템별 운영 기준 현황 (보안정책·시스템설정·권한그룹 사용 중 건수)
     * @throws BusinessException COM_404 시스템 없음, COM_403
     */
    public SystemOperationSummaryResponse getOperationSummary(Long sysId) {
        administratorChecker.requireAdministrator();
        // 존재하지 않는 시스템은 집계 0 이 아니라 404 로 구분한다
        if (applicationMapper.countSystem(sysId) == 0) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND);
        }
        return SystemOperationSummaryResponse.from(applicationMapper.selectOperationSummary(sysId));
    }

    /**
     * 메소드명 : checkSysCode
     * 하는 일  : [1 단계] 시스템 코드 사용 가능 여부 (화면 안내용, 저장 시 다시 검사)
     * @param sysCode      확인할 코드
     * @param excludeSysId 수정 중인 시스템 PK (자기 자신 제외, 선택)
     * @throws BusinessException COM_403
     */
    public AvailabilityResponse checkSysCode(String sysCode, Long excludeSysId) {
        administratorChecker.requireAdministrator();
        return new AvailabilityResponse(sysCode, applicationMapper.countSysCode(sysCode, excludeSysId) == 0);
    }

    /**
     * 메소드명 : createSystem
     * 하는 일  : [3 단계] 시스템 등록. 권한 확인 → 코드 중복 검사 → 저장 → 상세 응답
     * @return 등록된 시스템 상세 (생성 PK·버전 포함)
     * @throws BusinessException SYS_001 코드 중복, COM_409 동시 등록 충돌, COM_403
     * <pre>
     *  [사용처] ApplicationController.createSystem (POST /api/systems)
     * </pre>
     */
    @Transactional // 쓰기 트랜잭션
    public SystemResponse createSystem(SystemBaseRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        System system = request.toModel(null);
        validateCode(system);
        system.markCreatedBy(loginId);
        // [주의] 동시 등록이 코드 검사를 함께 통과하면 UNIQUE 위반 → GlobalExceptionHandler 가 409(COM_409)
        applicationMapper.insertSystem(system);
        log.info("[시스템] 등록 완료: sysId={}", system.getSysId());
        return SystemResponse.from(findSystem(system.getSysId()));
    }

    /**
     * 메소드명 : updateSystem
     * 하는 일  : [3 단계] 시스템 수정. 존재 → 코드 중복 → 낙관적 잠금 수정. 사용 여부 변경은 하위 데이터를 지우지 않는다
     * @return 수정된 시스템 상세 (새 version)
     * @throws BusinessException COM_404, SYS_001, COM_409 버전 충돌, COM_403
     */
    @Transactional // 쓰기 트랜잭션
    public SystemResponse updateSystem(Long sysId, SystemUpdateRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        findSystem(sysId);

        System system = request.toModel(sysId);
        validateCode(system);
        system.markUpdatedBy(loginId);
        // 낙관적 잠금: 조회 이후 다른 관리자가 수정했다면 updated_at 이 달라 0건 → 공통 409(COM_409)
        if (applicationMapper.updateSystem(system, request.getVersion()) == 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        log.info("[시스템] 수정 완료: sysId={}", sysId);
        return SystemResponse.from(findSystem(sysId));
    }

    /**
     * 메소드명 : exportSystems
     * 하는 일  : [2 단계] 검색 조건의 시스템 목록을 xlsx 로 만든다 (목록과 같은 조건·정렬)
     * @param request 검색 조건
     * @return 파일명 + xlsx 바이트
     * @throws BusinessException COM_403
     */
    public ExportFile exportSystems(SystemSearchRequest request) {
        administratorChecker.requireAdministrator();
        List<CamelHashMap> rows = applicationMapper.selectSystemExportList(request);
        log.info("[시스템] 엑셀 내보내기: {}건", rows.size());
        return ExcelUtils.toTimestampedExportFile(EXPORT_FILE_PREFIX, EXPORT_SHEET_NAME, exportColumns(), rows);
    }

    /**
     * 메소드명 : requireSystem
     * 하는 일  : 경로의 시스템 PK 가 존재하는지 확인 (시스템 하위 업무 공통)
     * @param sysId 시스템 PK
     * @throws BusinessException COM_404 시스템 없음
     * <pre>
     *  [사용처] MenuService (메뉴 트리·등록·순서 변경)
     * </pre>
     */
    public void requireSystem(Long sysId) {
        if (applicationMapper.countSystem(sysId) == 0) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND);
        }
    }

    /** 시스템 코드는 전체에서 중복될 수 없다 (수정은 자기 자신 제외). */
    private void validateCode(System system) {
        if (applicationMapper.countSysCode(system.getSysCode(), system.getSysId()) > 0) {
            throw new BusinessException(SystemErrorCode.SYSTEM_CODE_DUPLICATED);
        }
    }

    /** PK 로 시스템 상세 조회, 없으면 COM_404. */
    private CamelHashMap findSystem(Long sysId) {
        return applicationMapper.selectSystem(sysId)
                .orElseThrow(() -> new BusinessException(CommonErrorCode.NOT_FOUND));
    }

    /** 엑셀 컬럼 정의 (화면 CSV 와 동일 순서). */
    private static List<ExcelColumn<CamelHashMap>> exportColumns() {
        return List.of(
                new ExcelColumn<>("시스템 코드", row -> row.getString("sysCode")),
                new ExcelColumn<>("시스템명", row -> row.getString("sysNm")),
                new ExcelColumn<>("대표 도메인", row -> row.getString("domainUrl")),
                new ExcelColumn<>("시스템 설명", row -> row.getString("sysDesc")),
                new ExcelColumn<>("사용 여부", row -> YesNo.Y.equals(row.getString("useYn")) ? "사용" : "미사용"));
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 시스템 목록(단순·검색)·상세·운영 기준 현황·코드 확인·등록·수정·엑셀.
 * - 의존 방향 : application → global·shared 만. 운영 기준 현황은 하위 테이블을 '건수'로만 읽어 결합도를 낮춘다.
 * - 데이터 흐름 : 요청 → Controller(@Valid) → AdministratorChecker → 검증 → ApplicationMapper → 상세 응답 / xlsx.
 * - 재사용 공통 모듈 : AdministratorChecker, PageResponse, AvailabilityResponse, CamelHashMap, ExcelUtils, DateTimeUtils,
 *                      CommonErrorCode(NOT_FOUND·CONFLICT), YesNo.
 * - 보안[주의]: 조회·저장 모두 서버에서 관리자 권한을 다시 확인한다(화면 노출 여부와 무관).
 * - [확인 필요] tb_sys.sys_code 에 DB UNIQUE 제약이 없어 동시 등록 시 중복 가능 → DDL UNIQUE 추가 권고(승인 필요).
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 낙관적 잠금 : 수정 화면이 받은 version(updated_at)을 되돌려주고, DB 값과 다르면 0건 → 409 로 "먼저 수정됨"을 알린다.
 * 2) 운영 기준 현황 : 시스템 삭제 대신 사용 여부만 바꾸므로, 집계는 '사용 중(use_yn = Y)' 건수로만 센다.
 * ============================================================================
 */
