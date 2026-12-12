package com.ruda.wcp.module.devportal.standard.dto.request;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 표준 등록 신청(최초 신청·보완 후 재신청 공통) 입력. 신청자·상태·검토 값은 받지 않는다(서버가 정한다).
 *  - TERM   : 용어 + 컬럼명 + 기존 도메인(domainId) 필요
 *  - DOMAIN : 도메인명 + 데이터 타입(+길이) 필요
 */
public record StandardRequestSaveRequest(
        @NotNull @Pattern(regexp = "TERM|DOMAIN") String type,
        @NotBlank @Size(max = 100) String name,
        @Pattern(regexp = "^$|[a-z][a-z0-9_]{1,99}") String eng,
        Long domainId,
        @Pattern(regexp = "^$|VARCHAR|CHAR|INT|BIGINT|DECIMAL|DATE|DATETIME|TIME") String dataType,
        @Min(1) @Max(4000) Integer dataLength,
        @Min(0) @Max(30) Integer decimalLen,
        @NotBlank @Size(max = 500) String description) {

    /** 용어 신청은 컬럼명과 도메인이 필요하다. */
    @AssertTrue(message = "용어 신청은 컬럼명과 도메인이 필요합니다.")
    public boolean isTermValid() {
        return !"TERM".equals(type) || (eng != null && !eng.isBlank() && domainId != null);
    }

    /** 도메인 신청은 데이터 타입이 필요하다. */
    @AssertTrue(message = "도메인 신청은 데이터 타입이 필요합니다.")
    public boolean isDomainValid() {
        return !"DOMAIN".equals(type) || (dataType != null && !dataType.isBlank());
    }
}
