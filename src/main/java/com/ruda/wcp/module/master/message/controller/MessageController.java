package com.ruda.wcp.module.master.message.controller;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import com.ruda.wcp.global.util.SecureFileUtils;
import com.ruda.wcp.global.api.AvailabilityResponse;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.master.message.dto.request.MessageUseRequest;
import com.ruda.wcp.module.master.message.dto.request.MessageBatchRequest;
import java.util.List;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.module.master.message.dto.request.MessageSaveRequest;
import com.ruda.wcp.module.master.message.dto.request.MessageSearchRequest;
import com.ruda.wcp.module.master.message.dto.response.MessageResponse;
import com.ruda.wcp.module.master.message.service.MessageService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.message.controller.MessageController
 * 프로그램 목적: 공통메시지 REST API (/api/master/messages). 경로 변수는 메시지 코드
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "공통메시지")
@Slf4j
@RestController
@RequestMapping({ "/api/master/messages", "/api/com/messages" })
@RequiredArgsConstructor
public class MessageController {

    private static final String CODE_PATTERN = com.ruda.wcp.module.master.message.MessagePatterns.CODE;

    private final MessageService messageService;

    /**
     * 메소드명 : getMessages
     * 하는 일  : GET /api/master/messages 요청을 받아 messageService.getMessages 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<MessageResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/master/messages 호출
     * </pre>
     */
    @Operation(summary = "공통메시지 목록 조회")
    @GetMapping({ "", "/codes" })
    public CommonResponse<PageResponse<MessageResponse>> getMessages(@Valid @ModelAttribute MessageSearchRequest condition) {
        log.info("[Controller] MessageController.getMessages request");
        return CommonResponse.ok(messageService.getMessages(condition));
    }

    @GetMapping("/excel")
    public ResponseEntity<byte[]> exportMessages(@Valid @ModelAttribute MessageSearchRequest condition) {
        var file = messageService.exportMessages(condition);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION, SecureFileUtils.attachmentHeader(file.fileName()))
                .body(file.content());
    }

    @GetMapping("/histories")
    public CommonResponse<PageResponse<CamelHashMap>> getHistories(
            @RequestParam("message_code") @Pattern(regexp = CODE_PATTERN) String code,
            @Valid @ModelAttribute PageCondition page) {
        return CommonResponse.ok(messageService.getHistories(code, page));
    }

    @GetMapping("/codes/{msgCode}")
    public CommonResponse<List<MessageService.Translation>> getTranslations(
            @PathVariable @Pattern(regexp = CODE_PATTERN) String msgCode) {
        return CommonResponse.ok(messageService.getTranslations(msgCode));
    }

    @PostMapping("/batch")
    public CommonResponse<List<MessageService.Translation>> saveBatch(@Valid @RequestBody MessageBatchRequest request) {
        return CommonResponse.ok(messageService.saveBatch(request));
    }

    @PatchMapping("/use")
    public CommonResponse<UseResult> updateUse(@Valid @RequestBody MessageUseRequest request) {
        return CommonResponse.ok(new UseResult(messageService.updateUse(request)));
    }

    public record UseResult(@com.fasterxml.jackson.annotation.JsonProperty("updated_cnt") int updatedCount) {}

    @GetMapping("/{msgCode}")
    public CommonResponse<MessageResponse> getMessage(@PathVariable @Pattern(regexp = CODE_PATTERN) String msgCode) {
        return CommonResponse.ok(messageService.getMessage(msgCode));
    }

    @GetMapping("/check-code")
    public CommonResponse<AvailabilityResponse> checkCode(
            @RequestParam("message_code") @Pattern(regexp = CODE_PATTERN) String msgCode) {
        return CommonResponse.ok(messageService.checkCode(msgCode));
    }

    /**
     * 메소드명 : createMessage
     * 하는 일  : POST /api/master/messages 요청을 받아 messageService.createMessage 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - MessageResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/master/messages 호출
     * </pre>
     */
    @Operation(summary = "공통메시지 등록")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<MessageResponse> createMessage(@Valid @RequestBody MessageSaveRequest request) {
        log.info("[Controller] MessageController.createMessage request");
        return CommonResponse.ok(messageService.createMessage(request));
    }

    /**
     * 메소드명 : updateMessage
     * 하는 일  : PUT /api/master/messages/{msgCode} 요청을 받아 messageService.updateMessage 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param msgCode 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - MessageResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 PUT /api/master/messages/{msgCode} 호출
     * </pre>
     */
    @Operation(summary = "공통메시지 수정")
    @PutMapping("/{msgCode}")
    public CommonResponse<MessageResponse> updateMessage(@PathVariable @Pattern(regexp = CODE_PATTERN) String msgCode,
            @Valid @RequestBody MessageSaveRequest request) {
        log.info("[Controller] MessageController.updateMessage request");
        return CommonResponse.ok(messageService.updateMessage(msgCode, request));
    }

    /**
     * 메소드명 : deleteMessage
     * 하는 일  : DELETE /api/master/messages/{msgCode} 요청을 받아 messageService.deleteMessage 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param msgCode 경로 변수
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 DELETE /api/master/messages/{msgCode} 호출
     * </pre>
     */
    @Operation(summary = "공통메시지 삭제 (한국어·영어 문구 모두)")
    @DeleteMapping("/{msgCode}")
    public CommonResponse<Void> deleteMessage(@PathVariable @Pattern(regexp = CODE_PATTERN) String msgCode) {
        log.info("[Controller] MessageController.deleteMessage request");
        messageService.deleteMessage(msgCode);
        return CommonResponse.ok();
    }
}

/* ============================================================================
 * [코드 리뷰] 공통메시지 컨트롤러(/api/master/messages). 목록·등록·수정·삭제.
 * - 사용처: 공통 메시지 관리 화면. 인가(관리자·작성자·소유자)는 Service 가 서버에서 판단한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 컨트롤러는 얇게: 요청 검증(@Valid·@Positive)과 응답 변환만 하고 업무 판단은 Service 에 둔다.
 * 2) @Valid 와 서버 검증: 화면 검증이 있어도 서버에서 Bean Validation 으로 다시 검사한다(우회 방지).
 * ============================================================================
 */
