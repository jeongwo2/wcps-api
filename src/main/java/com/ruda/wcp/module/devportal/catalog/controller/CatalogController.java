package com.ruda.wcp.module.devportal.catalog.controller;

import lombok.extern.slf4j.Slf4j;

import java.util.List;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.module.devportal.catalog.dto.CatalogResponses.ApiEndpoint;
import com.ruda.wcp.module.devportal.catalog.dto.CatalogResponses.DbTable;
import com.ruda.wcp.module.devportal.catalog.dto.CatalogResponses.DbTableDetail;
import com.ruda.wcp.module.devportal.catalog.dto.CatalogResponses.ErrorCodeInfo;
import com.ruda.wcp.module.devportal.catalog.dto.CatalogResponses.SwaggerInfo;
import com.ruda.wcp.module.devportal.catalog.service.ApiCatalogService;
import com.ruda.wcp.module.devportal.catalog.service.DbCatalogService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.devportal.catalog.controller.CatalogController
 * 프로그램 목적: 개발자 포털 DB 명세(DVP_DB_DOC)·API 명세(DVP_API_DOC) REST API(/api/dev/catalog) 요청을 Service 로 전달한다.
 *  - 책임      : 요청 검증과 응답 변환만 한다. 개발자 권한·운영 비활성 판단은 Service 가 한다.
 *  - 사용처    : DB 명세, API 명세 화면 (테이블·컬럼, API 목록, 오류 코드, Swagger 연결)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "개발자 포털 - 명세 조회")
@Slf4j
@RestController // JSON 응답 Controller
@RequestMapping("/api/dev/catalog")
@Validated // @RequestParam·@PathVariable 제약 검증 활성화
@RequiredArgsConstructor // final 필드 생성자 주입
public class CatalogController {

    private final DbCatalogService dbCatalogService;
    private final ApiCatalogService apiCatalogService;

    /**
     * 메소드명 : getTables
     * 하는 일  : GET /api/dev/catalog/tables 요청을 받아 dbCatalogService.getTables 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param keyword 쿼리 파라미터
     * @return 공통 응답(CommonResponse) - List<DbTable>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/dev/catalog/tables 호출
     * </pre>
     */
    @Operation(summary = "DB 테이블 목록(이름·설명 검색)")
    @GetMapping("/tables")
    public CommonResponse<List<DbTable>> getTables(@RequestParam(required = false) @Size(max = 50) String keyword) {
        log.info("[Controller] CatalogController.getTables request");
        return CommonResponse.ok(dbCatalogService.getTables(keyword));
    }

    /**
     * 메소드명 : getTable
     * 하는 일  : GET /api/dev/catalog/tables/{tableName} 요청을 받아 dbCatalogService.getTable 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param tableName 경로 변수
     * @return 공통 응답(CommonResponse) - DbTableDetail
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/dev/catalog/tables/{tableName} 호출
     * </pre>
     */
    @Operation(summary = "DB 테이블 상세(컬럼·기본키·인덱스)")
    @GetMapping("/tables/{tableName}")
    public CommonResponse<DbTableDetail> getTable(@PathVariable @Pattern(regexp = "[A-Za-z0-9_]{1,64}") String tableName) {
        log.info("[Controller] CatalogController.getTable request");
        return CommonResponse.ok(dbCatalogService.getTable(tableName));
    }

    /**
     * 메소드명 : getApis
     * 하는 일  : GET /api/dev/catalog/apis 요청을 받아 apiCatalogService.getApis 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param keyword 쿼리 파라미터
     * @param method 쿼리 파라미터
     * @return 공통 응답(CommonResponse) - List<ApiEndpoint>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/dev/catalog/apis 호출
     * </pre>
     */
    @Operation(summary = "등록된 API 목록(경로·메서드·컨트롤러·입력)")
    @GetMapping("/apis")
    public CommonResponse<List<ApiEndpoint>> getApis(@RequestParam(required = false) @Size(max = 50) String keyword,
            @RequestParam(required = false) @Pattern(regexp = "GET|POST|PUT|PATCH|DELETE") String method) {
        log.info("[Controller] CatalogController.getApis request");
        return CommonResponse.ok(apiCatalogService.getApis(keyword, method));
    }

    /**
     * 메소드명 : getErrorCodes
     * 하는 일  : GET /api/dev/catalog/error-codes 요청을 받아 apiCatalogService.getErrorCodes 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @return 공통 응답(CommonResponse) - List<ErrorCodeInfo>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/dev/catalog/error-codes 호출
     * </pre>
     */
    @Operation(summary = "오류 코드 목록")
    @GetMapping("/error-codes")
    public CommonResponse<List<ErrorCodeInfo>> getErrorCodes() {
        log.info("[Controller] CatalogController.getErrorCodes request");
        return CommonResponse.ok(apiCatalogService.getErrorCodes());
    }

    /**
     * 메소드명 : getSwagger
     * 하는 일  : GET /api/dev/catalog/swagger 요청을 받아 apiCatalogService.getSwagger 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @return 공통 응답(CommonResponse) - SwaggerInfo
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/dev/catalog/swagger 호출
     * </pre>
     */
    @Operation(summary = "Swagger UI 연결 정보")
    @GetMapping("/swagger")
    public CommonResponse<SwaggerInfo> getSwagger() {
        log.info("[Controller] CatalogController.getSwagger request");
        return CommonResponse.ok(apiCatalogService.getSwagger());
    }
}

/* ============================================================================
 * [코드 리뷰] 명세 조회 컨트롤러. 데이터 흐름: 요청 → 검증 → DbCatalogService / ApiCatalogService → CommonResponse.
 * - 모두 GET(읽기 전용)이라 CSRF 영향이 없다. 테이블명은 영문·숫자·밑줄만 받는다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) @Pattern: 입력 형식을 정규식으로 제한해 이상한 값이 Service 까지 가지 못하게 한다.
 * 2) 읽기 전용 API: 데이터를 바꾸지 않아 위험이 낮지만, 구조 정보도 보안상 중요하므로 권한 확인은 반드시 한다.
 * ============================================================================
 */
