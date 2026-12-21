package com.ruda.wcp.module.master.commoncode;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.commoncode.CommonCodeErrorCode
 * 프로그램 목적: 공통코드 업무에서 발생하는 오류를 코드(CMC_xxx)·HTTP 상태·메시지로 한곳에 정의해, 화면이 일관된 오류를 받게 한다.
 *  - 업무 설명: 접두어 CMC = CoMmon Code. 공통 오류(COM_xxx)는 global.exception.CommonErrorCode 를 사용한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 코드그룹 없음(404)  2) 코드 중복(409)  3) 사용 중 삭제 불가(409)
 * 코딩 순서 : ① 업무 오류 상황 도출 → ② 상태·코드·메시지 정의 → ③ Service 에서 throw new BusinessException(코드)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 */
@Getter // 필드 getter 자동 생성 → ErrorCode 인터페이스의 getStatus/getCode/getMessage 구현
@RequiredArgsConstructor // enum 상수의 (상태, 코드, 메시지) 값을 받는 생성자 자동 생성
public enum CommonCodeErrorCode implements ErrorCode {

    CODE_GROUP_NOT_FOUND(HttpStatus.NOT_FOUND, "CMC_001", "공통코드 그룹을 찾을 수 없습니다."),
    CODE_GROUP_DUPLICATED(HttpStatus.CONFLICT, "CMC_002", "이미 등록된 코드그룹 코드입니다."),
    CODE_GROUP_IN_USE(HttpStatus.CONFLICT, "CMC_003", "하위 코드가 있어 삭제할 수 없습니다."),
    CODE_NOT_FOUND(HttpStatus.NOT_FOUND, "CMC_004", "상세 코드를 찾을 수 없습니다."),
    CODE_DUPLICATED(HttpStatus.CONFLICT, "CMC_005", "같은 그룹에 이미 등록된 코드값입니다."),
    CODE_DELETE_FORBIDDEN(HttpStatus.CONFLICT, "CODE-E409-NO-DELETE", "저장된 코드는 삭제할 수 없습니다. 미사용으로 전환하세요."),
    CODE_VALUE_IMMUTABLE(HttpStatus.CONFLICT, "CODE-E409-IMMUTABLE", "등록된 상세코드 값은 변경할 수 없습니다.");

    private final HttpStatus status;
    private final String code;
    // [주의] 화면에 그대로 노출되므로 SQL·테이블명·입력값 같은 내부 정보를 넣지 않는다
    private final String message;
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 공통코드 업무 오류 3종 정의. 데이터 흐름: Service throw → GlobalExceptionHandler → {success:false, code, message} 응답.
 * - 개선 포인트 : 상세 코드 API 추가 시 CMC_004 이후 번호로 확장한다(기존 코드 번호는 화면이 참조하므로 바꾸지 않는다).
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) Enum : 정해진 값 목록을 타입으로 만든 것. 문자열 "CMC_001" 을 여기저기 직접 쓰면 오타가 나도 컴파일러가 못 잡지만, enum 은 잡아 준다.
 * 2) 인터페이스 구현(implements ErrorCode) : 업무마다 enum 이 달라도 "상태·코드·메시지를 준다"는 약속이 같아서 예외 처리기 하나로 모두 처리된다.
 * ============================================================================
 */
