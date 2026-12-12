package com.ruda.wcp.global.exception;

import lombok.Getter;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.exception.BusinessException
 * 프로그램 목적: 업무 규칙 위반(중복 등록, 대상 없음, 사용 중 삭제 등)을 알리는 공통 예외. 오류 코드를 담아 던지면 응답은 자동 변환된다.
 *  - 업무 설명: Service 에서 throw → GlobalExceptionHandler 가 HTTP 상태·코드·메시지로 응답. Controller 에서 try-catch 하지 않는다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) ErrorCode 보관  2) 트랜잭션 롤백 유발(RuntimeException)
 * 코딩 순서 : ① RuntimeException 상속 → ② ErrorCode 필드 → ③ 생성자
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 */
@Getter // getErrorCode() 자동 생성
public class BusinessException extends RuntimeException {

    private static final long serialVersionUID = 1L;
    // 이미 하위 계층에서 로깅되었는지 여부를 판별하는 플래그 (중복 로깅 완벽 차단용)
    private final boolean alreadyLogged;

    // transient: 예외 직렬화 대상에서 제외 (enum 이 아닌 구현체가 들어와도 직렬화 오류가 나지 않게)
    private final transient ErrorCode errorCode;

    /**
     * 메소드명 : BusinessException (생성자)
     * 하는 일  : 오류 코드를 담은 업무 예외 생성. 예외 메시지에는 코드만 넣는다(입력값·개인정보 금지).
     * @param errorCode 공통(CommonErrorCode) 또는 업무별 오류 코드
     */
    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getCode());
        this.errorCode = errorCode;
        this.alreadyLogged = false;
    }

    /**
     * 메소드명 : BusinessException (생성자)
     * 하는 일  : 오류 코드와 서버 로그용 상세 메시지를 담은 업무 예외 생성
     * @param errorCode     공통 또는 업무별 오류 코드
     * @param detailMessage 로그용 상세 메시지
     * [주의] 응답에는 ErrorCode 메시지만 나간다. 상세 메시지에도 입력값·개인정보를 넣지 않는다.
     */
    public BusinessException(ErrorCode errorCode, String detailMessage) {
        super(detailMessage);
        this.errorCode = errorCode;
        this.alreadyLogged = false;
    }

    /**
     * 메소드명 : BusinessException (생성자)
     * 하는 일  : 원인 예외를 감싸 업무 예외 생성. 하위 계층에서 상세 컨텍스트와 함께 이미 로깅한 경우 사용
     * @param errorCode     공통 또는 업무별 오류 코드
     * @param cause         원인 예외 (서버 로그 분석용, 응답에는 노출하지 않음)
     * @param alreadyLogged 이미 로깅했으면 true (중복 로깅 방지)
     */
    public BusinessException(ErrorCode errorCode, Throwable cause, boolean alreadyLogged) {
        super(errorCode.getMessage(), cause);
        this.errorCode = errorCode;
        this.alreadyLogged = alreadyLogged;
    }
}

/* ============================================================================
 * [코드 리뷰] 업무 예외 단일 클래스. 데이터 흐름: Service throw → (트랜잭션 롤백) → GlobalExceptionHandler → CommonResponse.error.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) RuntimeException(Unchecked) : throws 선언 없이 던질 수 있고, @Transactional 은 이 예외가 나면 자동 롤백한다.
 *    Exception(Checked) 을 상속하면 기본 설정에서는 롤백되지 않으니 주의한다.
 * 2) 예외 클래스를 늘리지 않는 이유 : 오류 종류는 ErrorCode enum 으로 구분하므로 예외 클래스는 하나로 충분하다.
 * ============================================================================
 */
