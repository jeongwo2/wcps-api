/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.attachment.service.AttachmentService
 * 프로그램 목적: 첨부 업로드·목록·게시글 연결.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 확장자·시그니처·개수 검증 2) UUID 저장 3) 소유 확인 후 연결
 * 코딩 순서 : upload → list → linkToPost → keepOnly
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    게시판·공지 포털 설계 구현
 * ============================================================================
 */
package com.ruda.wcp.module.content.attachment.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.HashUtils;
import com.ruda.wcp.global.util.SecureFileUtils;
import com.ruda.wcp.module.content.attachment.dto.AttachmentResponse;
import com.ruda.wcp.module.content.attachment.mapper.AttachmentMapper;
import com.ruda.wcp.module.document.shared.support.DocumentFileStore;
import com.ruda.wcp.module.document.shared.support.DocumentFileValidator;
import com.ruda.wcp.global.security.CurrentUserProvider;

import lombok.RequiredArgsConstructor;

@Service // 첨부 업로드
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AttachmentService {

    static final String REF_UPLOAD = "PORTAL_UPLOAD";   // 업로드만 하고 아직 연결 전
    static final String REF_POST = "BOARD_POST";
    private static final int MAX_FILES = 5;

    private final AttachmentMapper mapper;
    private final DocumentFileValidator validator;      // 공용 문서함과 같은 확장자·시그니처 검증
    private final DocumentFileStore store;              // 웹 루트 밖 UUID 저장, 롤백 시 삭제
    private final CurrentUserProvider currentUserProvider;

    /**
     * 메소드명 : upload
     * 하는 일  : 파일 1개를 저장하고 첨부 묶음에 추가한다.
     * @param file      업로드 파일 (10MB 이하, 허용 확장자)
     * @param fileGrpId 기존 묶음(없으면 새로 만든다)
     * @return 저장된 파일 정보
     * @throws BusinessException 확장자·내용·개수·소유자 오류
     */
    @Transactional
    public AttachmentResponse upload(MultipartFile file, Long fileGrpId) {
        String loginId = currentUserProvider.getLoginId();
        String name = file == null ? null : file.getOriginalFilename();
        validator.validateName(name);
        byte[] bytes = validator.readContent(file);
        String mimeType = validator.detectMime(name, bytes); // 확장자와 실제 내용이 다르면 거부

        Long groupId = fileGrpId == null ? createGroup(loginId) : requireMyGroup(fileGrpId, loginId);
        int count = mapper.selectFiles(groupId).size();
        if (count >= MAX_FILES) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        CamelHashMap row = new CamelHashMap();
        row.set("fileGrpId", groupId).set("sortOrdr", count + 1).set("orgnlFileNm", name)
                .set("storageKey", store.store(name, bytes)).set("fileSzCnt", (long) bytes.length)
                .set("fileExtn", SecureFileUtils.getExtension(name)).set("mimeType", mimeType)
                .set("sha256", HashUtils.sha256Hex(bytes)).set("createdBy", loginId);
        mapper.insertFile(row);
        return find(row.getLong("fileId"));
    }

    /** 묶음의 파일 목록. 묶음이 없으면 빈 목록. */
    public List<AttachmentResponse> list(Long fileGrpId) {
        if (fileGrpId == null) {
            return List.of();
        }
        return mapper.selectFiles(fileGrpId).stream().map(AttachmentResponse::from).toList();
    }

    /** 내가 올린 묶음만 내 게시글에 연결할 수 있다(남의 파일 가로채기 방지). */
    @Transactional
    public void linkToPost(Long fileGrpId, Long postId, String loginId) {
        CamelHashMap group = findGroup(fileGrpId);
        boolean mine = loginId.equals(group.getString("createdBy"));
        boolean free = REF_UPLOAD.equals(group.getString("refType"));
        if (!mine || !free) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        mapper.linkGroup(fileGrpId, REF_POST, String.valueOf(postId));
    }

    /** keepIds 에 없는 파일을 논리 삭제한다. */
    @Transactional
    public void keepOnly(Long fileGrpId, List<Long> keepIds) {
        mapper.softDeleteFilesExcept(fileGrpId, keepIds);
    }

    private AttachmentResponse find(Long fileId) {
        return mapper.selectFile(fileId).map(AttachmentResponse::from)
                .orElseThrow(() -> new BusinessException(CommonErrorCode.NOT_FOUND));
    }

    private Long createGroup(String loginId) {
        CamelHashMap group = new CamelHashMap();
        group.set("refType", REF_UPLOAD).set("refId", loginId).set("createdBy", loginId);
        mapper.insertGroup(group);
        return group.getLong("fileGrpId");
    }

    private Long requireMyGroup(Long fileGrpId, String loginId) {
        if (!loginId.equals(findGroup(fileGrpId).getString("createdBy"))) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN);
        }
        return fileGrpId;
    }

    private CamelHashMap findGroup(Long fileGrpId) {
        return mapper.selectGroup(fileGrpId).orElseThrow(() -> new BusinessException(CommonErrorCode.NOT_FOUND));
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 업로드·연결. 데이터 흐름: MultipartFile → 검증 → 저장 → tb_file. TODO:[개선안] 백신 검사 연동, 연결되지 않은 업로드 정리 배치.
 *
 * [초보자 핵심 개념]
 * 1) 시그니처 검사 : 파일 첫 바이트로 실제 형식을 확인한다.
 * 2) UUID 저장명 : 원본 이름을 경로에 쓰지 않아 경로 조작을 막는다.
 * ============================================================================
 */
