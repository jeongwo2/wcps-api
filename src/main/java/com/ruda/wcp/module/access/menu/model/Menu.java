package com.ruda.wcp.module.access.menu.model;

import com.ruda.wcp.global.model.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;

/** 메뉴(tb_menu) 등록·수정 파라미터 모델 (조회 결과는 CamelHashMap). */
@Getter
@Setter
public class Menu extends BaseAuditModel {

    private Long menuId;
    private Long sysId;
    private Long parentMenuId;
    private String menuCode;
    private String menuNm;
    private String menuTypeCode;
    private String menuUrl;
    private String iconCode;
    private Integer sortOrdr;
    private String displayYn;
    private String useYn;
}
