package com.ruda.wcp.module.master.securitypolicy.dto.response;

/** 실제로 바뀌는 보안 정책 항목의 변경 전·후 값. */
public record SecurityPolicyChange(String key, Integer previous, Integer proposed) {}
