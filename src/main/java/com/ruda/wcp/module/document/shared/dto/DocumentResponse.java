package com.ruda.wcp.module.document.shared.dto;
import java.util.List;
import com.ruda.wcp.module.document.shared.model.DocumentShare;
import com.ruda.wcp.module.document.shared.model.SharedDocument;
/** 저장 경로를 제외한 문서 응답. */
public record DocumentResponse(Long id, String name, long size, String createdAt, String owner,
        String permission, String expires, List<DocumentShare> shares) {
    /**
     * 메소드명 : of
     * 하는 일  : 값을 모아 DTO 를 만든다.
     * @param doc 입력값
     * @return DTO
     * <pre>
     *  [사용처] Service
     * </pre>
     */
    public static DocumentResponse of(SharedDocument doc) {
        return new DocumentResponse(doc.getId(), doc.getName(), doc.getSize(),
                doc.getCreatedAt().toString(), doc.getOwner(), doc.getPermission(), doc.getExpires(), doc.getShares());
    }
}

