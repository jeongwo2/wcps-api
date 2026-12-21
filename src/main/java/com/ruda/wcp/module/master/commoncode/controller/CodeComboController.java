package com.ruda.wcp.module.master.commoncode.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;

import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.shared.code.CodeItem;
import com.ruda.wcp.shared.code.CodeProvider;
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

    public record DuplicateCheck(boolean duplicated) {
    }
}
