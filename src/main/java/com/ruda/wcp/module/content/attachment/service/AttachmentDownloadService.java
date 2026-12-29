/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.attachment.service.AttachmentDownloadService
 * 프로그램 목적: 첨부 다운로드·미리보기·공지 ZIP. 파일이 속한 자원을 볼 수 있을 때만 허용한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 권한 판정 2) 검사 상태 확인 3) ZIP 생성
 * 코딩 순서 : download → preview → noticeArchive
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    게시판·공지 포털 설계 구현
 * ============================================================================
 */
package com.ruda.wcp.module.content.attachment.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.api.ExportFile;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.content.attachment.dto.AttachmentResponse;
import com.ruda.wcp.module.content.attachment.mapper.AttachmentMapper;
import com.ruda.wcp.module.content.board.service.PortalPostReader;
import com.ruda.wcp.module.content.notice.service.NoticePortalService;
import com.ruda.wcp.module.document.shared.support.DocumentFileStore;
import com.ruda.wcp.global.security.UserScope;
import com.ruda.wcp.global.security.UserScopeResolver;

import lombok.RequiredArgsConstructor;

@Service // 첨부 내려받기
@RequiredArgsConstructor
@Transactional
public class AttachmentDownloadService {

    private static final long ZIP_MAX_BYTES = 50L * 1024 * 1024; // 메모리 사용 상한
    private static final Set<String> BLOCKED_SCAN = Set.of("INFECTED", "SCANNING");

    private final AttachmentMapper mapper;
    private final DocumentFileStore store;
    private final PortalPostReader postReader;
    private final NoticePortalService noticeService;
    private final UserScopeResolver userScopeResolver;

    /** 파일 내용과 원본 이름. */
    public ExportFile download(Long fileId) {
        CamelHashMap file = requireAccessible(fileId);
        return toExportFile(file);
    }

    /** 브라우저에서 바로 보는 파일(pdf·png·jpg 만). */
    public Preview preview(Long fileId) {
        CamelHashMap file = requireAccessible(fileId);
        if (!AttachmentResponse.isPreviewable(file.getString("fileExtn"))) {
            throw new BusinessException(CommonErrorCode.UNSUPPORTED_MEDIA_TYPE);
        }
        return new Preview(file.getString("mimeType"), toExportFile(file));
    }

    /**
     * 메소드명 : noticeArchive
     * 하는 일  : 공지의 첨부를 ZIP 하나로 묶는다.
     * @param noticeId 공지 ID
     * @return ZIP 파일
     * @throws BusinessException 볼 수 없는 공지, 첨부 없음, 50MB 초과
     */
    public ExportFile noticeArchive(Long noticeId) {
        List<AttachmentResponse> files = noticeService.files(noticeId); // 노출 판정 포함
        long totalBytes = files.stream().mapToLong(AttachmentResponse::size).sum();
        if (files.isEmpty()) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND);
        }
        if (totalBytes > ZIP_MAX_BYTES) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(buffer)) {
            Set<String> usedNames = new HashSet<>();
            for (AttachmentResponse file : files) {
                ExportFile content = download(file.fileId());
                // [주의] 같은 이름은 ZIP 에 두 번 넣을 수 없으므로 파일 ID 를 앞에 붙인다
                String entryName = usedNames.add(content.fileName()) ? content.fileName()
                        : file.fileId() + "_" + content.fileName();
                zip.putNextEntry(new ZipEntry(entryName));
                zip.write(content.content());
                zip.closeEntry();
            }
        } catch (IOException ex) {
            throw new BusinessException(CommonErrorCode.INTERNAL_ERROR);
        }
        return new ExportFile("notice-" + noticeId + "-files.zip", buffer.toByteArray());
    }

    private ExportFile toExportFile(CamelHashMap file) {
        byte[] bytes = store.read(file.getString("storageKey"));
        mapper.increaseDownloadCount(file.getLong("fileId"));
        return new ExportFile(file.getString("orgnlFileNm"), bytes);
    }

    /** 볼 수 없는 파일은 존재를 알리지 않고 404. */
    private CamelHashMap requireAccessible(Long fileId) {
        CamelHashMap file = mapper.selectFile(fileId)
                .filter(row -> canAccess(row.getLong("fileGrpId")))
                .orElseThrow(() -> new BusinessException(CommonErrorCode.NOT_FOUND));
        if (BLOCKED_SCAN.contains(file.getString("scanStatusCode"))) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        return file;
    }

    /** 내가 올리고 아직 연결 전이거나, 내가 볼 수 있는 공지·게시글의 첨부면 허용. */
    private boolean canAccess(Long fileGrpId) {
        UserScope scope = userScopeResolver.current();
        CamelHashMap group = mapper.selectGroup(fileGrpId).orElse(null);
        if (group == null) {
            return false;
        }
        boolean myUpload = AttachmentService.REF_UPLOAD.equals(group.getString("refType"))
                && scope.loginId().equals(group.getString("createdBy"));
        return myUpload
                || mapper.selectNoticeIds(fileGrpId).stream().anyMatch(id -> noticeService.isVisible(id, scope))
                || mapper.selectPostIds(fileGrpId).stream().anyMatch(id -> postReader.canRead(id, scope));
    }

    /** 미리보기 응답용. */
    public record Preview(String mimeType, ExportFile file) {
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 권한 확인 후 전달. 데이터 흐름: fileId → 소유 자원 판정 → 저장소 읽기. TODO:[개선안] ZIP 요청 횟수 제한, 다운로드 이력 테이블.
 *
 * [초보자 핵심 개념]
 * 1) 자원 소유 판정 : 파일 ID 만 알아서는 받을 수 없다.
 * 2) try-with-resources : ZIP 스트림을 자동으로 닫는다.
 * ============================================================================
 */
