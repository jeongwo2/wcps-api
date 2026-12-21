package com.ruda.wcp.module.platform.approval.model;

import java.time.LocalDate;

/** 포털 문서함의 서버 검증이 끝난 조회 조건. */
public record PortalBoxQuery(Long userId, String box, String scope, LocalDate from, LocalDate to,
        String keyword, String urgent, int limit, long offset, String sort) { }
