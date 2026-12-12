package com.ruda.wcp.module.system.organization.controller;

import lombok.extern.slf4j.Slf4j;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.global.util.WebRequestUtils;
import com.ruda.wcp.module.system.organization.dto.request.DirectorySearchRequest;
import com.ruda.wcp.module.system.organization.dto.response.DirectoryDepartmentResponse;
import com.ruda.wcp.module.system.organization.dto.response.DirectoryEmployeeResponse;
import com.ruda.wcp.module.system.organization.service.DirectoryService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

/**
 * 파일명: DirectoryController
 * 프로그램 목적: 인증된 일반 사용자의 조직도·임직원 찾기 API를 제공한다.
 * 주요 기능: 공개 조직 트리 조회 및 업무 연락처 검색
 * 코딩 순서: 요청 검증·접속 IP 추출 → DirectoryService → CommonResponse
 * 변경이력: 2026.11.21 WCPS 신규 작성
 */
@Slf4j
@RestController // JSON API 컨트롤러
@RequestMapping("/api/user-directory") // 조직 디렉터리 공통 경로
@RequiredArgsConstructor // final 의존성 생성자 주입
public class DirectoryController {

    private final DirectoryService directoryService;

    /**
     * 메소드명: getDepartments
     * 하는 일: 사용자가 조회할 수 있는 부서 트리를 반환한다.
     * @param keyword 부서명 또는 부서코드 검색어
     * @return 공개 부서 트리
     * @throws com.ruda.wcp.global.exception.BusinessException 메뉴 조회 권한이 없는 경우
     * [사용처] 조직도·임직원 찾기 화면
     */
    @GetMapping("/departments")
    public CommonResponse<List<DirectoryDepartmentResponse>> getDepartments(
            @RequestParam(required = false) @Size(max = 100) String keyword) {
        log.info("[Controller] DirectoryController.getDepartments request");
        return CommonResponse.ok(directoryService.getDepartments(keyword));
    }

    /**
     * 메소드명: searchEmployees
     * 하는 일: 공개 업무 연락처를 조건·페이지 단위로 검색하고 개인정보 접근 이력을 기록한다.
     * @param condition 부서·검색어·페이징 조건
     * @param request 접속 정보
     * @return 임직원 검색 결과와 페이징 정보
     * @throws com.ruda.wcp.global.exception.BusinessException 메뉴 조회 권한이 없는 경우
     * [사용처] 조직도·임직원 찾기 화면
     */
    @GetMapping("/employees")
    public CommonResponse<PageResponse<DirectoryEmployeeResponse>> searchEmployees(
            @Valid @ModelAttribute DirectorySearchRequest condition,
            HttpServletRequest request) {
        log.info("[Controller] DirectoryController.searchEmployees request");
        return CommonResponse.ok(directoryService.searchEmployees(condition, WebRequestUtils.getClientIp(request)));
    }
}

/*
 * [코드 리뷰] 컨트롤러는 파라미터 검증·접속 IP 추출·표준 응답만 담당하며 권한과 검색 규칙은 서비스에서 처리한다.
 * [초보자 핵심 개념 2가지]
 * 1) @Valid는 요청값을 컨트롤러 진입 때 검증한다.
 * 2) @RequestMapping은 두 엔드포인트의 공통 API 경로를 선언한다.
 */
