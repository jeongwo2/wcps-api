package com.ruda.wcp.module.devportal.log.dto;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.util.DateTimeUtils;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class DevLogQuery extends PageCondition {
    public static final String TRACE = "[A-Za-z0-9-]{8,64}";
    public enum Kind { AUDIT, IF_RUN, IF_IN, IF_OUT, MOCK }
    public enum Result { SUCCESS, FAIL, WAIT }

    @Pattern(regexp = "DEV|STG")
    private String env;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private OffsetDateTime from;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private OffsetDateTime to;
    @Pattern(regexp = TRACE)
    private String traceId;
    @Size(max = 5)
    private List<Kind> kind;
    private Result result;
    @Pattern(regexp = "[A-Za-z0-9_-]{1,64}")
    private String ifCode;
    @Pattern(regexp = "occurred_at,(asc|desc)")
    private String sort;
    private boolean slowOnly;

    public void setTrace_id(String value) {
        traceId = value;
    }

    public void setIf_code(String value) {
        ifCode = value;
    }

    public void setSlow_only(boolean value) {
        slowOnly = value;
    }

    public LocalDateTime getFromLocal() {
        return from.atZoneSameInstant(DateTimeUtils.ZONE_SEOUL).toLocalDateTime();
    }

    public LocalDateTime getToLocal() {
        return to.atZoneSameInstant(DateTimeUtils.ZONE_SEOUL).toLocalDateTime();
    }
}
