package com.ruda.wcp.module.platform.approval;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.platform.approval.MyLineErrorCode
 * 프로그램 목적: 개인 결재선의 거부 사유를 화면설계서(APR_LINE_MGT 3.2) 코드로 구분한다
 * 변경이력
 * 2026.12.29  WCPS    최초작성
 * ============================================================================
 */
@Getter
@RequiredArgsConstructor
public enum MyLineErrorCode implements ErrorCode {
    INVALID_INPUT(HttpStatus.BAD_REQUEST, "MYLINE-E400", "결재선 이름과 구성원을 확인해 주세요."),
    INVALID_MEMBER(HttpStatus.BAD_REQUEST, "MYLINE-E400-ITEM",
            "본인·중복·재직 중이 아닌 사람은 넣을 수 없습니다. 결재·합의는 1~10단계, 참조는 30명까지입니다."),
    DUPLICATE_NAME(HttpStatus.CONFLICT, "MYLINE-E409-NAME", "같은 이름의 결재선이 있습니다. 다른 이름을 입력해 주세요."),
    LIMIT_EXCEEDED(HttpStatus.CONFLICT, "MYLINE-E409-LIMIT", "개인 결재선은 최대 20개입니다."),
    VERSION_CONFLICT(HttpStatus.CONFLICT, "MYLINE-E409-VERSION", "다른 창에서 먼저 바꿨습니다. 다시 조회해 주세요.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}

/* ============================================================================
 * [코드 리뷰] 개인 결재선 오류 코드. 데이터 흐름: MyLineService → BusinessException → GlobalExceptionHandler → 화면.
 * [초보자 핵심 개념] 1) enum 은 정해진 값 목록이다. 2) 버전 충돌은 다른 곳에서 먼저 저장했다는 뜻이다.
 * ============================================================================
 */
