package com.ruda.wcp.module.system.organization.dto.request;

import com.ruda.wcp.global.request.PageCondition;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 파일명: DirectorySearchRequest
 * 프로그램 목적: 일반 사용자 임직원 디렉터리 검색·페이징 조건을 검증한다.
 * 주요 기능: 부서·검색어 필터와 공통 페이지 조건 제공
 * 코딩 순서: 요청 바인딩 → Bean Validation → DirectoryService 검색
 * 변경이력: 2026.11.21 WCPS 신규 작성
 */
@Getter
@Setter
public class DirectorySearchRequest extends PageCondition {

    @Positive
    private Long deptId;

    @Size(max = 100)
    private String keyword;
}

/*
 * [코드 리뷰] 일반 사용자 디렉터리의 전용 검색 조건 DTO. 부서 ID와 검색어만 받고 사원 모델·Map 바인딩은 사용하지 않는다.
 * [초보자 핵심 개념 2가지]
 * 1) PageCondition 상속으로 공통 페이지 크기·번호 검증을 재사용한다.
 * 2) DTO 검증은 브라우저 입력이 조작되어도 서버가 경계를 지키게 한다.
 */
