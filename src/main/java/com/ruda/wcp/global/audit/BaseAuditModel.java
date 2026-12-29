package com.ruda.wcp.global.audit;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.audit.BaseAuditModel
 * 프로그램 목적: 모든 테이블의 감사 컬럼(누가·언제 등록/변경했는지)을 부모 클래스 하나로 공유해, 모델마다 반복 선언하지 않게 한다.
 *  - 업무 설명: created_at·created_by·updated_at·updated_by. 감사 추적(누가 바꿨는지 확인)의 근거 데이터.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 감사 컬럼 4종 보관  2) 등록자·수정자 설정 메서드
 * 코딩 순서 : ① 공통 필드 선언 → ② markCreatedBy / markUpdatedBy
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 * - createdBy/updatedBy : Service 에서 CurrentUserProvider.getLoginId() 로 설정 (요청 본문으로 받지 않음 - 위조 방지)
 * - createdAt/updatedAt : DB 기본값·SQL 의 CURRENT_TIMESTAMP(3) 로 설정 (서버마다 시계가 달라도 DB 시간 하나로 통일)
 */
@Getter // getter 자동 생성
@Setter // setter 자동 생성 (MyBatis 결과 매핑용)
public abstract class BaseAuditModel { // abstract: 단독 객체로 만들지 않고 업무 모델이 상속

    private LocalDateTime createdAt;
    private String createdBy;
    private LocalDateTime updatedAt;
    private String updatedBy;

    /**
     * 메소드명 : markCreatedBy
     * 하는 일  : 등록 시 등록자·수정자를 같은 로그인 사용자로 설정 (updated_by 도 NOT NULL 이라 함께 채운다)
     * @param loginId 로그인 사용자 ID
     */
    public void markCreatedBy(String loginId) {
        this.createdBy = loginId;
        this.updatedBy = loginId;
    }

    /**
     * 메소드명 : markUpdatedBy
     * 하는 일  : 수정 시 수정자 설정
     * @param loginId 로그인 사용자 ID
     */
    public void markUpdatedBy(String loginId) {
        this.updatedBy = loginId;
    }
}

/* ============================================================================
 * [코드 리뷰] 감사 컬럼 공통 부모. 데이터 흐름: Service mark*() → Mapper INSERT/UPDATE → DB / 조회 시 MyBatis 가 setter 로 채움.
 * - TODO:[개선안] 등록·수정자 설정 누락을 막으려면 MyBatis Interceptor 로 자동 설정하는 방식을 검토할 수 있다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 추상 클래스(abstract) : 공통 필드·메서드를 물려주기 위한 부모. 직접 new 할 수 없다.
 * 2) LocalDateTime : 시간대 정보 없는 날짜+시각. DB DATETIME(3) 과 1:1 로 대응한다(밀리초까지).
 * ============================================================================
 */
