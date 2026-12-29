package com.ruda.wcp.module.adminportal.ops.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.adminportal.AdminPortalErrorCode;
import com.ruda.wcp.module.adminportal.ops.dto.OpsDtos;
import com.ruda.wcp.module.adminportal.ops.mapper.AdminOpsMapper;
import com.ruda.wcp.global.security.AdministratorChecker;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.adminportal.ops.service.FileAdminService
 * 프로그램 목적: 관리자 포털 "첨부파일 관리" — 업로드된 파일의 목록 조회, 논리 삭제, 저장 용량 통계를 처리한다.
 *  - 업무 설명: 파일 메타(tb_file)와 대상(tb_file_grp: 공지·게시글 등)을 함께 보여 준다. 삭제는 DB 에서 삭제 표시(del_yn=Y)만 하며
 *               실제 저장소 파일 삭제와 다운로드는 파일 저장 모듈(저장 경로·권한 확인)과 함께 구현해야 한다(저장 경로는 응답에 노출하지 않는다).
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 파일 목록(삭제 여부·대상 유형·파일명)  2) 논리 삭제  3) 저장 현황(건수·용량·유형별·확장자별)
 * 코딩 순서 : ① 최고관리자 확인 → ② 조회 또는 존재·상태 확인 → ③ 삭제 표시 → ④ 응답 변환
 *  - 책임      : 첨부파일 관리 업무 규칙 (SQL 은 AdminOpsMapper)
 *  - 허용 의존 : global, module.adminportal 내부
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Service // 업무 로직 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본은 조회 전용, 변경 메서드만 @Transactional
public class FileAdminService {

    private final AdminOpsMapper mapper;
    private final AdministratorChecker administratorChecker;

    /**
     * 메소드명 : getFiles
     * 하는 일  : 파일 목록을 최신 등록순으로 조회한다. 저장 경로는 응답에 포함하지 않는다.
     * <pre>[사용처] AdminOpsController.getFiles</pre>
     */
    public OpsDtos.FileItem getFile(Long id) {
        administratorChecker.requireAdministrator();
        CamelHashMap row = mapper.selectFile(id);
        if (row == null) {
            throw new BusinessException(AdminPortalErrorCode.CONTENT_NOT_FOUND);
        }
        return OpsDtos.FileItem.from(row);
    }

    public PageResponse<OpsDtos.FileItem> getFiles(OpsDtos.FileSearch condition) {
        administratorChecker.requireAdministrator();
        long total = mapper.countFiles(condition);
        if (total == 0) {
            return PageResponse.of(List.of(), 0, condition);
        }
        return PageResponse.of(mapper.selectFiles(condition).stream().map(OpsDtos.FileItem::from).toList(), total, condition);
    }

    /**
     * 메소드명 : deleteFile
     * 하는 일  : 파일을 논리 삭제(삭제 표시)한다.
     * @throws BusinessException ADP_007 없음, ADP_011 이미 삭제됨
     * <pre>[사용처] AdminOpsController.deleteFile</pre>
     */
    @Transactional
    public void deleteFile(Long fileId) {
        String loginId = administratorChecker.requireAdministrator();
        if (mapper.countFileById(fileId) == 0) {
            throw new BusinessException(AdminPortalErrorCode.CONTENT_NOT_FOUND);
        }
        if (mapper.markFileDeleted(fileId, loginId) == 0) {
            throw new BusinessException(AdminPortalErrorCode.FILE_ALREADY_DELETED);
        }
    }

    /**
     * 메소드명 : getStats
     * 하는 일  : 저장 현황(사용 중·삭제 건수, 사용 중 총 용량)과 대상 유형별·확장자별 사용량을 반환한다.
     * <pre>[사용처] AdminOpsController.getFileStats</pre>
     */
    public OpsDtos.FileStats getStats() {
        administratorChecker.requireAdministrator();
        CamelHashMap totals = mapper.selectFileTotals();
        List<OpsDtos.FileUsage> byRefType = mapper.selectFileUsageByRefType().stream()
                .map(row -> new OpsDtos.FileUsage(row.getString("refType"), row.getLong("fileCount", 0L), row.getLong("totalBytes", 0L))).toList();
        List<OpsDtos.FileUsage> byExtension = mapper.selectFileUsageByExtension().stream()
                .map(row -> new OpsDtos.FileUsage(row.getString("fileExtn"), row.getLong("fileCount", 0L), row.getLong("totalBytes", 0L))).toList();
        return new OpsDtos.FileStats(totals.getLong("activeCount", 0L), totals.getLong("deletedCount", 0L),
                totals.getLong("activeBytes", 0L), byRefType, byExtension);
    }
}

/* ============================================================================
 * [코드 리뷰] 첨부파일 관리 서비스. 데이터 흐름: Controller → 최고관리자 확인 → 목록·통계 조회 / 존재 확인 → 삭제 표시.
 * - 보안 관련: 서버 인가, 저장 경로(storage_key·file_path) 비노출(경로 정보 유출 방지) → SonarQube·ZAP 점검 대상.
 * - TODO:[개선안] 물리 파일 삭제·다운로드는 SecureFileUtils(경로 조작 차단, ID 기반)와 저장소 규칙을 확정한 뒤 구현한다. 삭제 표시 후 일정 기간 뒤 정리하는 배치도 필요하다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 논리 삭제와 물리 삭제: 논리 삭제는 DB 표시만 바꿔 복구할 수 있고, 물리 삭제는 디스크 파일을 지워 되돌릴 수 없다.
 * 2) 경로 비노출: 서버 내부 저장 경로를 응답에 담으면 공격자가 구조를 알 수 있다. 화면에는 파일 ID 와 이름만 보여 준다.
 * ============================================================================
 */
