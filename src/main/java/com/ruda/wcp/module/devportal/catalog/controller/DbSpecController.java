package com.ruda.wcp.module.devportal.catalog.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.devportal.catalog.dto.DbSpecDtos;
import com.ruda.wcp.module.devportal.catalog.service.DbCatalogService;
import com.ruda.wcp.module.devportal.support.dto.DevPage;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: DbSpecController.java
 * 프로그램 목적: 개발 DB의 메타데이터 검색과 물리 참조 관계를 조회한다.
 * 코딩 순서: 조회 조건 검증 → 카탈로그 서비스 호출 → 공통 응답 반환
 * 변경이력: 2026.12.28 설계서의 include_column 검색 옵션 추가
 * ============================================================================
 */
@RestController // DB 명세 화면의 조회 결과를 JSON으로 반환한다.
@RequiredArgsConstructor
@RequestMapping("/api/dev/catalog")
public class DbSpecController {
    private static final String TABLE = "[a-z][a-z0-9_]{0,63}";
    private static final String ENV = "DEV|STG";

    private final DbCatalogService service;

    /** 새 화면의 검색 옵션을 처리하며 keyword를 쓰는 기존 매핑은 기존 목록 형식을 사용한다. */
    @GetMapping(value = "/tables", params = "!keyword")
    public CommonResponse<DevPage<DbSpecDtos.Table>> tables(@Valid PageCondition page,
            @RequestParam(required = false) @Pattern(regexp = ENV) String env,
            @RequestParam(required = false) @Size(max = 100) String q,
            @RequestParam(name = "include_column", defaultValue = "false") boolean includeColumn) {
        return CommonResponse.ok(DevPage.slice(service.searchTables(q, includeColumn, env), page));
    }

    @GetMapping("/tables/{tableName}/usages")
    public CommonResponse<List<DbSpecDtos.Usage>> usages(@PathVariable @Pattern(regexp = TABLE) String tableName,
            @RequestParam(name = "write_only", defaultValue = "N") @YesNo String writeOnly,
            @RequestParam(required = false) @Pattern(regexp = ENV) String env) {
        return CommonResponse.ok(service.getUsages(tableName, "Y".equals(writeOnly), env));
    }

    @GetMapping("/tables/{tableName}/ddl")
    public CommonResponse<DbSpecDtos.Ddl> ddl(@PathVariable @Pattern(regexp = TABLE) String tableName,
            @RequestParam(required = false) @Pattern(regexp = ENV) String env) {
        return CommonResponse.ok(service.getDdl(tableName, env));
    }

    @GetMapping("/erd")
    public CommonResponse<DbSpecDtos.Erd> erd(@RequestParam @Pattern(regexp = TABLE) String center,
            @RequestParam(defaultValue = "1") @Min(1) @Max(2) int depth,
            @RequestParam(required = false) @Pattern(regexp = ENV) String env) {
        return CommonResponse.ok(service.getErd(center, depth, env));
    }
}

/*
 * [코드 리뷰] 컬럼까지 검색할 때도 기존 카탈로그 서비스의 환경·메뉴 권한 검증을 거친다.
 * [핵심 개념] 1) 조건부 GET 매핑으로 응답 형태를 유지한다. 2) 페이징은 검색과 정렬이 끝난 결과에 적용한다.
 */
