package com.ruda.wcp.module.master.commoncode.controller;

import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import com.ruda.wcp.global.util.SecureFileUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import jakarta.validation.Valid;
import com.ruda.wcp.module.master.commoncode.dto.request.CodeBatchSaveRequest;
import com.ruda.wcp.module.master.commoncode.dto.response.CodeResponse;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.code.CodeItem;
import com.ruda.wcp.global.code.CodeProvider;
import com.ruda.wcp.module.master.commoncode.service.CommonCodeService;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;

/** 업무 화면에서 인증 후 사용할 수 있는 활성 공통코드 목록. */
@RestController
@Validated
@RequestMapping("/api/com/codes")
@RequiredArgsConstructor
public class CodeComboController {

    private final CodeProvider codeProvider;
    private final CommonCodeService commonCodeService;

    @GetMapping
    public CommonResponse<List<CodeResponse>> getCodes(@RequestParam("code_grp_id") @Positive Long groupId) {
        return CommonResponse.ok(commonCodeService.getAdminCodes(groupId));
    }

    @GetMapping("/{codeId}")
    public CommonResponse<CodeResponse> getCode(@RequestParam("code_grp_id") @Positive Long groupId,
            @PathVariable @Positive Long codeId) {
        return CommonResponse.ok(commonCodeService.getAdminCode(groupId, codeId));
    }

    @GetMapping("/excel")
    public ResponseEntity<byte[]> exportCodes(@RequestParam("code_grp_id") @Positive Long groupId) {
        var file = commonCodeService.exportCodes(groupId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION, SecureFileUtils.attachmentHeader(file.fileName()))
                .body(file.content());
    }

    @PostMapping("/cache/refresh")
    public CommonResponse<Void> refreshCache() {
        commonCodeService.refreshCache();
        return CommonResponse.ok();
    }

    @GetMapping("/combo")
    public CommonResponse<List<CodeItem>> getCombo(
            @RequestParam("grp_code") @Pattern(regexp = "^[A-Z0-9_]{2,50}$") String groupCode) {
        return CommonResponse.ok(codeProvider.getCodes(groupCode));
    }

    @GetMapping("/check-code")
    public CommonResponse<DuplicateCheck> checkCode(
            @RequestParam("code_grp_id") @Positive Long groupId,
            @RequestParam("code") @Pattern(regexp = "^[A-Z0-9_]{2,30}$") String code) {
        return CommonResponse.ok(new DuplicateCheck(commonCodeService.isCodeDuplicated(groupId, code)));
    }

    @PostMapping("/batch")
    public CommonResponse<List<CodeResponse>> saveCodes(@RequestParam("code_grp_id") @Positive Long groupId,
            @Valid @RequestBody CodeBatchSaveRequest request) {
        return CommonResponse.ok(commonCodeService.saveCodes(groupId, request));
    }

    public record DuplicateCheck(boolean duplicated) {
    }
}
