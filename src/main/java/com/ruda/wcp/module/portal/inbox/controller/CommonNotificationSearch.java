package com.ruda.wcp.module.portal.inbox.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import com.ruda.wcp.global.api.PageCondition;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 공통 알림함의 조회 조건. */
@Getter
@Setter
public class CommonNotificationSearch extends PageCondition {
    @Pattern(regexp = "ALL|APPR_LEAVE|ATT_CAL|COMM|SVC|SEC_SYS")
    private String group = "ALL";

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate from;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate to;

    @Pattern(regexp = "|Y|N")
    private String readYn = "";

    @Size(max = 100)
    private String keyword;

    @Pattern(regexp = "received_at,desc|received_at,asc")
    private String sort = "received_at,desc";
}
