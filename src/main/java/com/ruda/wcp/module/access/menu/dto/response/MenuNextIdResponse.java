package com.ruda.wcp.module.access.menu.dto.response;

/** 등록 전에 보여 주는 예상 ID. 실제 등록 시 동시 요청에 따라 값이 달라질 수 있다. */
public record MenuNextIdResponse(long nextMenuId, int menuLevel) {
}
