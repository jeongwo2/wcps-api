package com.ruda.wcp.module.master.partner.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.ruda.wcp.global.api.PageCondition;
import org.apache.commons.lang3.StringUtils;
import com.ruda.wcp.global.validation.YesNo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 거래처 화면 계약. 관리 화면이 바꿀 수 있는 필드와 서버가 채우는 필드를 구분한다. */
public final class PartnerRequests {
    public static final String DATE_TIME = "yyyy-MM-dd HH:mm:ss.SSS";
    public static final String TYPES = "CUSTOMER|SUPPLIER|BOTH";
    public static final String USE_FILTER = "Y|N|ALL";

    private PartnerRequests() {
    }

    /** 사업자 진위확인 요청. [주의] 개인정보라 저장·로그 금지. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record BizVerify(@NotNull @Pattern(regexp = "\\d{10}") String bizRegNo,
            @NotNull @Pattern(regexp = "\\d{8}") String openDt, @NotBlank @Size(max = 30) String ceoNm) {

        @Override
        public String toString() {
            return "BizVerify[masked]";
        }
    }

    /** 사업자 상태조회 요청. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record BizStatus(@NotNull @Pattern(regexp = "\\d{10}") String bizRegNo) {
    }

    @Getter
    @Setter
    public static class Search extends PageCondition {
        @Size(max = 100)
        private String keyword;
        @Pattern(regexp = TYPES)
        private String bpTypeCode;
        @Pattern(regexp = USE_FILTER)
        private String useYn = YesNo.Y;
        // [변경 2026.12.29] 검색 팝업 전용. setter 가 없어 요청 값으로는 바꿀 수 없다.
        private boolean includeBoth;

        public void includeBoth() {
            this.includeBoth = true;
        }

        public void setBp_type_code(String value) {
            setBpTypeCode(value);
        }

        public void setUse_yn(String value) {
            setUseYn(value);
        }

        public String getKeywordPattern() {
            String value = StringUtils.trimToNull(keyword);
            return value == null ? null : "%" + value.toLowerCase(Locale.ROOT).replace("!", "!!")
                    .replace("%", "!%").replace("_", "!_") + "%";
        }

        public String getBizPrefix() {
            String value = StringUtils.trimToNull(keyword);
            return value != null && value.matches("[0-9-]+") && value.matches(".*[0-9].*")
                    ? value.replace("-", "") + "%" : null;
        }

        public String getUseFilter() {
            return "ALL".equals(useYn) ? null : StringUtils.defaultIfBlank(useYn, YesNo.Y);
        }
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Save(
            @NotBlank @Size(max = 100) String bpNm,
            @NotNull @Pattern(regexp = TYPES) String bpTypeCode,
            @NotBlank @Pattern(regexp = "[A-Z]{2}") String nationCode,
            @Size(max = 12) String bizRegNo,
            @NotBlank @Size(max = 50) String ceoNm,
            @Size(max = 100) String bizTypeNm,
            @Size(max = 100) String bizItemNm,
            @Size(max = 10) String zipCode,
            @Size(max = 200) String addr,
            @Size(max = 100) String addrDtl,
            @Size(max = 20) @Pattern(regexp = "[0-9-]*") String telNo,
            @Size(max = 10) List<@NotNull @Valid Contact> contacts,
            @JsonFormat(pattern = DATE_TIME) LocalDateTime updatedAt) {
        public List<Contact> contactRows() {
            return contacts == null ? List.of() : contacts;
        }
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Contact(@Positive Long contactId, @NotBlank @Size(max = 50) String contactNm,
            @Size(max = 100) String deptNm, @Size(max = 20) @Pattern(regexp = "[0-9-]*") String telNo,
            @Email @Size(max = 100) String email, @NotNull @YesNo String mainYn) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Use(@NotNull @YesNo String useYn, @Size(max = 200) String reason,
            @NotNull @JsonFormat(pattern = DATE_TIME) LocalDateTime updatedAt) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Export(@Size(max = 200) String reason, @Size(max = 100) String keyword,
            @Pattern(regexp = TYPES) String bpTypeCode, @Pattern(regexp = USE_FILTER) String useYn) {
        public Search toSearch() {
            Search search = new Search();
            search.setKeyword(keyword);
            search.setBpTypeCode(bpTypeCode);
            search.setUseYn(useYn);
            return search;
        }
    }
}
