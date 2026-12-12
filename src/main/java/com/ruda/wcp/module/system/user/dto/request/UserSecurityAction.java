package com.ruda.wcp.module.system.user.dto.request;
import java.time.LocalDateTime;
import jakarta.validation.constraints.*;

/** 보안 조치는 조회 버전과 처리 사유가 일치할 때만 수행한다. */
public record UserSecurityAction(@NotNull LocalDateTime version, @NotBlank @Size(max=200) String reason) {}
