package com.ruda.wcp.module.operation.history.dto.request;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ruda.wcp.global.validation.UpperSnakeCode;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.operation.log.dto.request.LogSearchRequest;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 사용자 및 인사 변경 이력의 기간·대상 검색 조건. */
@Getter
@Setter
public class AdminHistorySearchRequest extends LogSearchRequest {

    @Positive
    private Long userId;

    @Positive
    private Long deptId;

    @YesNo
    private String includeSub;

    @YesNo
    private String includeCanceled;

    @UpperSnakeCode
    @Size(max = 20)
    private String apptType;

    @Pattern(regexp = "ALL|USER|USER_AUTH|USER_AUTHOR|ACCESS")
    private String category;

    @Pattern(regexp = "ALL|APPT|EMP|HR|LOCAL")
    private String srcType;

    // Spring MVC는 쿼리 파라미터를 setter로 바인딩한다.
    @JsonIgnore
    public void setFrom(@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate value) { setFromDate(value); }

    @JsonIgnore
    public void setTo(@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate value) { setToDate(value); }

    public void setUser_id(Long value) { setUserId(value); }
    public void setDept_id(Long value) { setDeptId(value); }
    public void setInclude_sub(String value) { setIncludeSub(value); }
    public void setInclude_canceled(String value) { setIncludeCanceled(value); }
    public void setAppt_type(String value) { setApptType(value); }
    public void setSrc_type(String value) { setSrcType(value); }
    public void setKind(String value) { setCode(value); }
    public void setAction(String value) { setCode(value); }
}
