package com.ruda.wcp.module.master.partner.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/* ============================================================================
 * 파일명: PartnerPortalModels.java
 * 프로그램 목적: 거래처 조회 화면이 주고받는 JSON 모양을 정의한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 요청 본문, 조회 응답, 결재선 설정(JSON) 읽기
 * 코딩 순서 : 화면이 필요한 항목만 골라 record 로 선언한다. (관리 화면 DTO 와 분리)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS  최초작성
 * ============================================================================
 */
public final class PartnerPortalModels {
    private PartnerPortalModels() { }

    /** 등록(NEW)·변경(CHANGE) 요청 본문. bpId 는 변경할 때만 보낸다. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record RequestInput(
            @NotBlank @Pattern(regexp = "NEW|CHANGE") String reqTypeCode,
            @Positive Long bpId,
            @NotBlank @Size(min = 5, max = 200) String reqReason,
            @NotNull @Valid PartnerRequests.Save partner) { }

    /** 목록·검색 팝업의 한 줄. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Row(Long bpId, String bpCode, String bpNm, String bpTypeCode, String bizRegNo, String ceoNm) { }

    /** 검색 팝업 응답. hasNext 가 true 면 '더 보기'를 보여 준다. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Lookup(List<Row> content, boolean hasNext) { }

    /** 거래처 상세. updatedAt 은 변경 요청 때 그대로 돌려보내 '그 사이 바뀌었는지' 확인한다. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Detail(Long bpId, String bpCode, String bpNm, String bpTypeCode, String bizRegNo,
            String ceoNm, String nationCode, String bizTypeNm, String bizItemNm, String zipCode,
            String addr, String addrDtl, String telNo, Contact mainContact,
            @JsonFormat(pattern = PartnerRequests.DATE_TIME) LocalDateTime updatedAt) { }

    /** 대표 담당자. 전화번호는 가린 값만 내려간다. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Contact(String contactNm, String deptNm, String telNoMasked, String email) { }

    /** 중복 확인 결과. duplicated=이미 등록됨, pending=같은 번호가 결재 중. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Duplicate(boolean duplicated, boolean pending, Long bpId, String bpNm) { }

    /** 내 요청 목록의 한 줄. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record RequestRow(Long reqId, String reqNo, String reqTypeCode, String bpNm, String statusCode,
            LocalDateTime createdAt, LocalDateTime appliedAt, Long aprvDocId) { }

    /** 내 요청 상세. cancelable 은 'Y'/'N'. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record RequestDetail(RequestRow req, String reqReason, String cancelable, String rejectReason) { }

    /** 요청 등록·회수의 결과. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Action(Long reqId, String reqNo, String statusCode) { }

    /** 결재 양식의 default_line_json 배열 한 칸. */
    @JsonIgnoreProperties(ignoreUnknown = true) // JSON 에 모르는 항목이 있어도 오류를 내지 않는다
    public record ConfiguredLine(boolean defaultLine, List<ConfiguredMember> members) { }

    /** 결재선에 지정된 사람 1명. type: APPR 결재, AGREE 합의, CC 참조. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ConfiguredMember(Long userId, String type) { }
}

/*
 * [코드 리뷰]
 * - 기능: 포털 전용 요청·응답 모양. 관리자 상세에 있는 항목(사용중지 사유 등)은 넣지 않는다.
 * - 데이터 흐름: 요청 JSON -> RequestInput, 조회 결과 Map -> Row·Detail -> 응답 JSON
 * [초보자 핵심 개념]
 * 1) record : 값만 담는 클래스. 생성자와 bpNm() 같은 읽기 메서드가 자동으로 생긴다.
 * 2) SnakeCaseStrategy : Java 의 bpNm 이 JSON 에서는 bp_nm 이 된다.
 */
