package com.ruda.wcp.module.master.commoncode.model;

import com.ruda.wcp.global.audit.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.commoncode.model.CodeGroup
 * 프로그램 목적: 공통코드 그룹 테이블(tb_cmmn_code_grp) 한 행을 담는 DB 매핑 객체. MyBatis 조회 결과·등록/수정 값을 전달한다.
 *  - 업무 설명: API 응답에 직접 노출하지 않는다 → 응답은 CodeGroupResponse 로 변환.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 테이블 컬럼 ↔ 필드 매핑 (code_grp_nm → codeGrpNm)  2) 감사 컬럼 상속(BaseAuditModel)
 * 코딩 순서 : ① DDL 컬럼 확인 → ② camelCase 필드 선언 → ③ BaseAuditModel 상속
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 */
@Getter // getter 자동 생성 (XML 의 #{codeGrpNm} 값 읽기)
@Setter // setter 자동 생성 (MyBatis 가 조회 결과를 채울 때 사용)
// TODO:[개선안] JPA Entity 였다면 Setter 를 지양하고 상태 변경 메서드를 두지만, MyBatis 결과 매핑은 setter 를 사용하므로 유지한다.
//               대신 외부 입력은 반드시 Request DTO 의 toModel() 로만 채운다 (과다 할당 방지).
public class CodeGroup extends BaseAuditModel {

    /** PK (AUTO_INCREMENT, 1000 부터 발급) */
    private Long codeGrpId;
    /** 업무 코드 (UNIQUE, 예: USE_YN) */
    private String codeGrpCode;
    /** 코드그룹명 */
    private String codeGrpNm;
    /** 코드그룹 설명 */
    private String codeGrpDesc;
    /** 사용 여부 (Y/N) */
    private String useYn;
    /** 확장속성 1~5 용도 (상세코드 attr1~5 의 의미) */
    private String attr1Nm;
    private String attr2Nm;
    private String attr3Nm;
    private String attr4Nm;
    private String attr5Nm;
    private Long codeCount; // 상세 코드 건수 (목록 조회에서만 채움)
}

/* ============================================================================
 * [코드 리뷰] DB 매핑 전용 모델. 데이터 흐름: XML resultType → CodeGroup → Service → 응답 DTO 변환.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) map-underscore-to-camel-case : DB 컬럼 code_grp_nm 이 자동으로 필드 codeGrpNm 에 들어간다. 이름 규칙이 어긋나면 값이 null 로 남는다.
 * 2) 모델과 DTO 분리 : 모델은 "DB 모양", DTO 는 "화면 모양". 둘을 나누면 DB 가 바뀌어도 화면 API 가 흔들리지 않는다.
 * ============================================================================
 */
