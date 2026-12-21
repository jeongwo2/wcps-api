package com.ruda.wcp.module.mywork.workitem.dto.request;

import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** 단건 승인 본문. version 은 화면이 본 문서 버전(선택, 없으면 서버가 현재 버전 사용). */
public record WorkItemApproveRequest(@Size(max = 500) String comment, @PositiveOrZero Long version) {
}
