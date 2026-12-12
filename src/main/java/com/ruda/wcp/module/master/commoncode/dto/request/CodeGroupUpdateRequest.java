package com.ruda.wcp.module.master.commoncode.dto.request;

import com.ruda.wcp.module.master.commoncode.model.CodeGroup;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.commoncode.dto.request.CodeGroupUpdateRequest
 * 프로그램 목적: 코드그룹 수정 요청 데이터를 받는다. 항목·검증은 CodeGroupBaseRequest 를 그대로 사용한다.
 *  - 업무 설명: PK 는 URL 경로로 받고, 코드그룹 코드(업무 키)는 수정 대상이 아니다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 수정용 DB 모델 변환
 * 코딩 순서 : ① 부모 상속 → ② toModel(PK) 공개
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 */
public class CodeGroupUpdateRequest extends CodeGroupBaseRequest {

    /**
     * 메소드명 : toModel
     * 하는 일  : 수정용 DB 모델 생성 (부모의 protected 메서드를 Service 가 호출할 수 있게 public 으로 공개)
     * @param codeGrpId URL 경로의 코드그룹 PK
     * @return 수정 항목이 채워진 CodeGroup
     */
    @Override // 부모 메서드 재정의 (접근 범위만 넓힘)
    public CodeGroup toModel(Long codeGrpId) {
        return super.toModel(codeGrpId);
    }
}

/* ============================================================================
 * [코드 리뷰] 수정 전용 DTO. 데이터 흐름: PUT JSON → DTO → @Valid → toModel(PK) → updateCodeGroup.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) @Override : 부모 메서드를 다시 정의한다는 표시. 이름·파라미터가 틀리면 컴파일 오류로 알려 준다.
 * 2) 접근 제어자 : protected 는 같은 패키지·자식만, public 은 어디서나 호출 가능. 필요한 곳에만 공개해 잘못된 사용을 막는다.
 * ============================================================================
 */
