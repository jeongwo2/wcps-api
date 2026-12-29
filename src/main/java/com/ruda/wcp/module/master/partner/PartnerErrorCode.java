package com.ruda.wcp.module.master.partner;

import org.springframework.http.HttpStatus;
import com.ruda.wcp.global.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** 거래처 화면이 입력 오류, 권한 거부, 중복, 버전 충돌을 구분하는 업무 오류다. */
@Getter
@RequiredArgsConstructor
public enum PartnerErrorCode implements ErrorCode {
    BIZ_NO(HttpStatus.BAD_REQUEST, "BP-E400-BIZNO", "사업자등록번호를 다시 확인해 주세요."),
    REASON(HttpStatus.BAD_REQUEST, "BP-E400-REASON", "사유는 2~200자로 입력해 주세요."),
    TYPE(HttpStatus.BAD_REQUEST, "BP-E400-TYPE", "사용 가능한 거래처 구분을 선택해 주세요."),
    CONTACT(HttpStatus.BAD_REQUEST, "BP-E400-CONTACT", "담당자와 대표 담당자 지정을 확인해 주세요."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "BP-E403", "거래처 관리 권한이 없습니다."),
    NOT_FOUND(HttpStatus.NOT_FOUND, "BP-E404", "거래처를 찾을 수 없습니다."),
    DUPLICATE(HttpStatus.CONFLICT, "BP-E409-DUP", "이미 등록된 거래처입니다."),
    PENDING(HttpStatus.CONFLICT, "BP-E409-PENDING", "같은 거래처의 요청이 결재 중입니다."),
    REQUEST_STATE(HttpStatus.CONFLICT, "BP-E409-REQ-STATE", "이미 처리되었거나 회수할 수 없는 요청입니다."),
    REQUEST_FORM(HttpStatus.CONFLICT, "BP-E409-FORM", "거래처 요청 양식과 기준정보 결재선 설정을 확인해 주세요."),
    NO_CHANGE(HttpStatus.BAD_REQUEST, "BP-E400-NO-CHANGE", "바뀐 거래처 정보가 없습니다."),
    CONFLICT(HttpStatus.CONFLICT, "BP-E409-CONFLICT", "다른 담당자가 먼저 바꿨습니다. 다시 조회해 주세요."),
    EXPORT_LIMIT(HttpStatus.BAD_REQUEST, "BP-E400-EXPORT", "조회 범위를 좁혀 10,000건 이하로 내려받아 주세요.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
