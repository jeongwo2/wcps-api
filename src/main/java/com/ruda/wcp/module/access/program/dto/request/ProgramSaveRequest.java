package com.ruda.wcp.module.access.program.dto.request;

import java.time.LocalDateTime;
import java.util.List;

import org.apache.commons.lang3.StringUtils;

import com.ruda.wcp.global.validation.UpperSnakeCode;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.access.program.ProgramPatterns;
import com.ruda.wcp.module.access.program.model.Program;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.program.dto.request.ProgramSaveRequest
 * 프로그램 목적: 프로그램(화면 SCR·API·배치 BAT) 등록·수정 요청. 두 요청의 항목이 같아 DTO 하나를 공용한다
 *  - 업무 설명: 유형별 URL 형식 검증은 Service 가 유형에 맞게 다시 검사한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * 2026.11.25  WCPS    화면·배치 유형, 업무구분, 지원 버튼, 배치 명세, 화면→API 보안 매핑 추가
 * ============================================================================
 */
@Getter
@Setter
public class ProgramSaveRequest {

    private static final int MAX_MAPPINGS = 50;
    private static final int MAX_BUTTONS = 5;
    private static final String DEFAULT_TYPE = "API";

    @UpperSnakeCode // 등록 시 필수, 수정에서는 URL 경로의 PK 로 대상을 정하므로 값을 무시한다
    @Size(max = 50)
    private String progCode;
    @NotBlank
    @Size(max = 100)
    private String progNm;
    @NotBlank
    @Size(max = 200) // 화면 입력 상한 (컬럼은 255). 형식은 유형별로 Service 가 검증한다
    private String progUrl;
    @Pattern(regexp = ProgramPatterns.HTTP_METHOD) // API 유형에서만 의미가 있다(그 외는 GET 으로 저장)
    private String httpMethod;
    @Size(max = 50)
    private String menuCode; // 연결할 메뉴 코드(선택)
    @NotBlank
    @YesNo
    private String useYn;

    private LocalDateTime version; // 상세 조회 시 반환된 수정 시각
    @Pattern(regexp = ProgramPatterns.PROG_TYPE)
    private String progType; // 비어 있으면 API
    @Pattern(regexp = ProgramPatterns.BIZ_CODE)
    private String bizCd;
    @Size(max = 500)
    private String progDesc;
    @Size(max = MAX_BUTTONS)
    private List<@Pattern(regexp = ProgramPatterns.ACTION) String> buttons; // 화면 지원 버튼(SCR)
    @Size(max = 100)
    private String batchJobId; // 배치(BAT)
    @Pattern(regexp = ProgramPatterns.CRON)
    private String batchCron;
    @Size(max = 200)
    private String batchDesc;
    @YesNo
    private String manualRunYn;
    @Valid
    @Size(max = MAX_MAPPINGS)
    private List<ApiMapping> apiMappings; // 화면→API 보안 매핑(SCR)

    /** 화면 1건에 딸린 백엔드 API 보안 매핑 1행 */
    @Getter
    @Setter
    public static class ApiMapping {
        @NotBlank
        @Pattern(regexp = ProgramPatterns.HTTP_METHOD)
        private String method;
        @NotBlank
        @Size(max = 200)
        @Pattern(regexp = ProgramPatterns.MAP_PATH)
        private String path;
        @NotBlank
        @Pattern(regexp = ProgramPatterns.ACTION)
        private String action;
        @NotBlank
        @YesNo
        private String auditYn;
    }

    /**
     * 메소드명 : resolvedType
     * 하는 일  : 프로그램 유형을 돌려준다. 값이 없으면 기존 화면과의 호환을 위해 API 로 본다.
     * @return SCR / API / BAT
     * <pre>
     *  [사용처] Service 검증, toModel
     * </pre>
     */
    public String resolvedType() {
        return StringUtils.defaultIfBlank(progType, DEFAULT_TYPE);
    }

    /**
     * 메소드명 : toModel
     * 하는 일  : 요청 DTO 를 저장용 모델로 변환한다. PK·감사 컬럼은 요청에서 받지 않고 Service 가 채운다.
     *            유형에 맞지 않는 항목(예: 화면의 배치 Cron)은 저장하지 않는다.
     * @param progId 입력값
     * @return 저장용 모델
     * <pre>
     *  [사용처] Service 의 등록·수정
     * </pre>
     */
    public Program toModel(Long progId) {
        String type = resolvedType();
        boolean screen = "SCR".equals(type);
        boolean batch = "BAT".equals(type);
        Program program = new Program();
        program.setProgId(progId);
        program.setProgCode(progCode);
        program.setProgNm(progNm);
        program.setProgUrl(progUrl);
        program.setHttpMethod(DEFAULT_TYPE.equals(type) ? StringUtils.defaultIfBlank(httpMethod, "GET") : "GET");
        program.setUseYn(useYn);
        program.setProgTypeCd(type);
        program.setBizCd(StringUtils.trimToNull(bizCd));
        program.setProgDesc(StringUtils.trimToNull(progDesc));
        program.setBtnCodes(screen && buttons != null ? String.join(",", buttons.stream().distinct().toList()) : null);
        program.setBatchJobId(batch ? StringUtils.trimToNull(batchJobId) : null);
        program.setBatchCron(batch ? StringUtils.trimToNull(batchCron) : null);
        program.setBatchDesc(batch ? StringUtils.trimToNull(batchDesc) : null);
        program.setManualRunYn(batch && YesNo.Y.equals(manualRunYn) ? YesNo.Y : YesNo.N);
        return program;
    }
}
