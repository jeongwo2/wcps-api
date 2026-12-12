package com.ruda.wcp.module.content.survey;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** 설문조사 업무 오류 코드 (SUR_001 ~ SUR_005, GlobalExceptionHandler 가 응답으로 변환). */
@Getter
@RequiredArgsConstructor
public enum SurveyErrorCode implements ErrorCode {
    NOT_FOUND(HttpStatus.NOT_FOUND, "SUR_001", "설문을 찾을 수 없습니다."),
    NOT_OPEN(HttpStatus.CONFLICT, "SUR_002", "참여 기간이 아닌 설문입니다."),
    ALREADY_SUBMITTED(HttpStatus.CONFLICT, "SUR_003", "이미 제출한 설문입니다. 제출 후에는 수정하거나 취소할 수 없습니다."),
    INVALID_ANSWER(HttpStatus.BAD_REQUEST, "SUR_004", "응답 내용을 확인해 주세요. 필수 문항과 선택 가능한 보기·글자 수를 확인합니다."),
    RESULT_NOT_OPEN(HttpStatus.FORBIDDEN, "SUR_005", "결과 통계가 공개되지 않았거나 아직 종료되지 않은 설문입니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
