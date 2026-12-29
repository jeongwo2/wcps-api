package com.ruda.wcp.module.access.program.model;

import com.ruda.wcp.global.audit.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.program.model.Program
 * 프로그램 목적: 프로그램·API(tb_prog) 1행
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter // MyBatis 결과 매핑용. 외부 입력은 Request DTO 의 toModel() 로만 채운다
public class Program extends BaseAuditModel {

    private Long progId;
    private String progCode;
    private String progNm;
    private String progUrl;
    private String httpMethod;
    private String useYn;
    private String progTypeCd;   // SCR / API / BAT
    private String bizCd;        // 업무 구분
    private String progDesc;     // 설명
    private String btnCodes;     // 화면 지원 버튼(쉼표 구분)
    private String batchJobId;   // 배치 Job/Bean ID
    private String batchCron;    // 배치 Cron
    private String batchDesc;    // 배치 설명
    private String manualRunYn;  // 배치 수동 실행 허용
}
