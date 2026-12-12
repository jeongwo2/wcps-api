package com.ruda.wcp.module.document.shared.model;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;

/** 문서 메타데이터. 저장 경로는 서비스 내부에서만 사용하고 응답에는 포함하지 않는다. */
@Data
public class SharedDocument {
    private Long id;
    private Long ownerId;
    private String name;
    private String storageKey;
    private long size;
    private String mimeType;
    private LocalDateTime createdAt;
    private String owner;
    private String permission;
    private String expires;
    private List<DocumentShare> shares = List.of();
}

