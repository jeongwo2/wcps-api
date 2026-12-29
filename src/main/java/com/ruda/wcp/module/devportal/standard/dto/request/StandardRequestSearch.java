package com.ruda.wcp.module.devportal.standard.dto.request;

import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.util.StringUtils;
import com.ruda.wcp.global.validation.YesNo;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 내 신청은 로그인 ID에서 결정하고 조회 조건에는 사용자 ID를 받지 않는다. */
@Getter
@Setter
public class StandardRequestSearch extends PageCondition {
    @Pattern(regexp = "REQ|SUPP|APPR|REJECT|REVIEW|REQUESTED|SUPPLEMENT|APPROVED|REJECTED")
    private String status;
    @Pattern(regexp = "TERM|WORD|DOMAIN")
    private String standardType;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate from;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate to;
    @Size(max = 100)
    private String q;
    @YesNo
    private String mine;

    public void setStandard_type(String value) {
        standardType = value;
    }

    public String getKeywordPattern() {
        return StringUtils.toLikePattern(q);
    }

    public LocalDate getUntil() {
        return to == null ? null : to.plusDays(1);
    }

    public String getStoredStatus() {
        if (status == null) {
            return null;
        }
        return switch (status) {
            case "REQ", "REVIEW" -> "REQUESTED";
            case "SUPP" -> "SUPPLEMENT";
            case "APPR" -> "APPROVED";
            case "REJECT" -> "REJECTED";
            default -> status;
        };
    }
}
