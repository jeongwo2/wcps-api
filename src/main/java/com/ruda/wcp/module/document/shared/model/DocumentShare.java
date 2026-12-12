package com.ruda.wcp.module.document.shared.model;
import lombok.Data;
/** 문서별 사용자 공유 권한과 만료일. */
@Data
public class DocumentShare {
    private Long userId;
    private String name;
    private String permission;
    private String expires;
}

