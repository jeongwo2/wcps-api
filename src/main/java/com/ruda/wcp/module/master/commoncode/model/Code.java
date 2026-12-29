package com.ruda.wcp.module.master.commoncode.model;

import com.ruda.wcp.global.audit.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.commoncode.model.Code
 * 프로그램 목적: 공통코드 상세 테이블(tb_cmmn_code) 한 행을 담는 DB 매핑 객체.
 *  - 업무 설명: 코드그룹(USE_YN) 아래의 실제 선택값(Y, N). API 응답은 CodeResponse 로 변환한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 테이블 컬럼 ↔ 필드 매핑  2) 감사 컬럼 상속
 * 코딩 순서 : ① DDL 컬럼 확인 → ② 필드 선언 → ③ BaseAuditModel 상속
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 */
@Getter // getter 자동 생성
@Setter // setter 자동 생성 (MyBatis 결과 매핑용)
public class Code extends BaseAuditModel {

    /** PK (AUTO_INCREMENT, 10000 부터 발급) */
    private Long cmmnCodeId;
    /** 코드그룹 PK (FK → tb_cmmn_code_grp) */
    private Long codeGrpId;
    /** 상세코드 값 (그룹 내 UNIQUE, 예: Y) */
    private String codeVal;
    /** 코드명 (화면 표시명, 예: 사용) */
    private String codeNm;
    /** 정렬 순서 (화면 표시 순서) */
    private Integer sortOrdr;
    /** 사용 여부 (Y/N) */
    private String useYn;
    /** 유효기간 시작일 (NULL 이면 제한 없음) */
    private java.time.LocalDate validFrom;
    /** 유효기간 종료일 (NULL 이면 제한 없음) */
    private java.time.LocalDate validTo;
    /** 확장속성 1~5 값 (용도는 코드그룹의 attr?Nm) */
    private String attr1;
    private String attr2;
    private String attr3;
    private String attr4;
    private String attr5;
}

/* ============================================================================
 * [코드 리뷰] DB 매핑 전용 모델. 데이터 흐름: selectCodeList → List<Code> → CodeResponse 변환.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) FK(외래 키) : codeGrpId 는 부모 테이블의 PK 를 가리킨다. 부모를 지우기 전에 자식(상세 코드)이 있는지 확인해야 한다.
 * 2) 상속(BaseAuditModel) : 등록자·수정자·일시 4개 필드를 모든 모델에 반복하지 않고 부모 클래스 하나로 공유한다.
 * ============================================================================
 */
