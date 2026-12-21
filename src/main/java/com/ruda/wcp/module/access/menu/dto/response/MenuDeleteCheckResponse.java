package com.ruda.wcp.module.access.menu.dto.response;

/** 삭제 전 영향 건수. 화면 확인용이며 삭제 시 서버가 조건을 다시 검사한다. */
public record MenuDeleteCheckResponse(int childCount, int authorCount, int favoriteCount, int programCount) {
}
