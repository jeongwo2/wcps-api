package com.ruda.wcp.module.system.position.model;

import java.time.LocalDate;

import com.ruda.wcp.global.model.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.position.model.Position
 * 프로그램 목적: 직급·직책 기준정보 테이블(tb_position) 한 행을 담는 DB 매핑 객체. 조회 결과·등록/수정 값을 전달한다.
 *  - 업무 설명: API 응답에 직접 노출하지 않는다 → 응답은 PositionResponse 로 변환. 적용시스템은 콤마 구분 문자열(applySysCodes).
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 테이블 컬럼 ↔ 필드 매핑  2) 감사 컬럼 상속(BaseAuditModel)
 * 코딩 순서 : ① DDL 컬럼 확인 → ② camelCase 필드 선언 → ③ BaseAuditModel 상속
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성 (직급·직책 기준 관리 UOM_POS_MGT)
 * ============================================================================
 */
@Getter // getter 자동 생성 (XML 의 #{posNm} 값 읽기)
@Setter // setter 자동 생성 (MyBatis 가 조회 결과를 채울 때 사용)
public class Position extends BaseAuditModel {

    /** PK (AUTO_INCREMENT) */
    private Long positionId;
    /** 기준 구분 코드 (GRADE/POSITION/JOB/JOB_GROUP) */
    private String stdTypeCode;
    /** 기준 코드 (구분 내 UNIQUE) */
    private String posCode;
    /** 기준 명칭 */
    private String posNm;
    /** 기준 영문명 */
    private String posNmEn;
    /** 상위 기준 ID (self, 최상위는 null) */
    private Long parentPosId;
    /** 정렬 순서 */
    private Integer sortOrdr;
    /** 적용 시작일 */
    private LocalDate validFrom;
    /** 적용 종료일 (무기한 null) */
    private LocalDate validTo;
    /** 적용 시스템 코드 목록 (콤마 구분, 예: "WCP,ERP") */
    private String applySysCodes;
    /** 사용 여부 (Y/N) */
    private String useYn;
    /** 비고 */
    private String remark;

    /** 조회 전용(JOIN): 상위 기준 명칭. INSERT/UPDATE 에는 사용하지 않는다. */
    private String parentPosNm;
    private Long codeGrpId;
    private Long version;
    private boolean draft;
    private String changeReason;
}

/* ============================================================================
 * [코드 리뷰] DB 매핑 전용 모델. 데이터 흐름: XML resultType → Position → Service → 응답 DTO 변환.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) map-underscore-to-camel-case : DB 컬럼 pos_nm_en 이 자동으로 필드 posNmEn 에 들어간다.
 * 2) 조회 전용 필드(parentPosNm) : JOIN 으로만 채우는 표시용 값. INSERT/UPDATE SQL 에서는 참조하지 않는다.
 * ============================================================================
 */
