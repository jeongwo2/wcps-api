package com.ruda.wcp.module.access.menu.dto.request;

import java.util.List;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 메뉴 순서 변경 요청: 같은 상위 메뉴의 하위 메뉴 전체를 최종 순서대로 전달한다. */
@Getter
@Setter
public class MenuReorderRequest {

    /** 상위 메뉴 PK (최상위 메뉴들의 순서 변경은 null) */
    @Positive
    private Long parentMenuId;

    /** 최종 순서의 메뉴 PK 목록 (앞에서부터 sort_ordr 1, 2, 3 ...) */
    @NotEmpty
    @Size(max = 500)
    private List<@NotNull @Positive Long> menuIds;
}
