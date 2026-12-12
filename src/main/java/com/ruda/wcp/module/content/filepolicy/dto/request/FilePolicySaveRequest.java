package com.ruda.wcp.module.content.filepolicy.dto.request;

import java.util.Arrays;
import java.util.List;

import com.ruda.wcp.global.validation.UpperSnakeCode;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.content.filepolicy.model.FilePolicy;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.filepolicy.dto.request.FilePolicySaveRequest
 * 프로그램 목적: 파일 정책 등록·수정 요청. 두 요청의 항목이 같아 DTO 하나를 공용한다
 *  - 업무 설명: 최대 크기는 MB 로 받아 바이트로 저장한다. 허용 확장자는 쉼표 문자열로 받아 확장자 테이블에 행으로 저장한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class FilePolicySaveRequest {

    private static final long BYTES_PER_MB = 1024L * 1024L;

    @UpperSnakeCode // 등록 시 필수, 수정에서는 URL 경로의 PK 로 대상을 정하므로 값을 무시한다
    @Size(max = 30)
    private String policyCode;

    @NotBlank
    @Size(max = 100)
    private String policyNm;

    @NotBlank
    @Size(max = 200)
    @Pattern(regexp = "^[a-z0-9]{1,10}(,[a-z0-9]{1,10})*$") // 쉼표로 구분한 소문자 확장자 (점·공백·경로 문자 불가)
    private String extensions;

    @NotNull
    @Min(1)
    @Max(100)
    private Integer maxFileSizeMb;

    @NotNull
    @Min(1)
    @Max(50)
    private Integer maxFileCount;

    @NotBlank
    @YesNo
    private String useYn;

    /** 쉼표 문자열을 중복 없는 확장자 목록으로 바꾼다 */
    public List<String> extensionList() {
        return Arrays.stream(extensions.split(",")).distinct().toList();
    }

    /**
     * 메소드명 : toModel
     * 하는 일  : 요청 DTO 를 저장용 모델로 변환한다. PK·감사 컬럼은 요청에서 받지 않고 Service 가 채운다.
     * @param filePolicyId 입력값
     * @return 저장용 모델
     * <pre>
     *  [사용처] Service 의 등록·수정
     * </pre>
     */
    public FilePolicy toModel(Long filePolicyId) {
        FilePolicy policy = new FilePolicy();
        policy.setFilePolicyId(filePolicyId);
        policy.setPolicyCode(policyCode);
        policy.setPolicyNm(policyNm);
        policy.setMaxFileSizeBytes(maxFileSizeMb * BYTES_PER_MB);
        policy.setMaxFileCount(maxFileCount);
        policy.setUseYn(useYn);
        return policy;
    }
}
