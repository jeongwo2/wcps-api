package com.ruda.wcp.module.content.library.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.SecureFileUtils;
import com.ruda.wcp.module.content.library.LibraryErrorCode;
import com.ruda.wcp.module.content.library.dto.response.PortalLibraryResponse;
import com.ruda.wcp.module.content.library.mapper.LibraryMapper;
import com.ruda.wcp.global.security.CurrentUserProvider;
import com.ruda.wcp.global.security.UserIdResolver;

import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.library.service.PortalLibraryService
 * 프로그램 목적: 일반 사용자 사내 자료실 - 자료 목록 조회, 파일 다운로드
 * 주요 기능   : 1) list: 로그인 사용자에게 공개된 자료 조회  2) download: 자료 소속·검사 상태를 확인한 파일 읽기
 * 데이터      : 목록 메타 = tb_board_post.meta_json, 다운로드 메타 = tb_file_grp·tb_file
 *               실제 파일 = wcp.library.storage-path(웹 루트 밖) 아래 tb_file.storage_key 경로
 * 변경이력    : 2026.11.23 신규 작성.
 * ============================================================================
 */
@Slf4j
@Service // 사내 자료실 사용자 서비스
public class PortalLibraryService {

    public record Download(String name, byte[] bytes) {}

    private final LibraryMapper mapper;
    private final CurrentUserProvider currentUserProvider;
    private final UserIdResolver userIdResolver;
    private final Path storage;

    public PortalLibraryService(LibraryMapper mapper, CurrentUserProvider currentUserProvider,
            UserIdResolver userIdResolver,
            @Value("${wcp.library.storage-path:${user.home}/.wcps/library}") String storagePath) {
        this.mapper = mapper;
        this.currentUserProvider = currentUserProvider;
        this.userIdResolver = userIdResolver;
        this.storage = Path.of(storagePath).toAbsolutePath().normalize();
    }

    /**
     * 메소드명 : list
     * 하는 일  : 게시 기간과 로그인 사용자의 부서 범위에 맞는 자료만 돌려준다. 저장 경로는 응답에 포함하지 않는다.
     * <pre>[사용처] PortalLibraryController.list</pre>
     */
    public List<PortalLibraryResponse> list() {
        Long userId = userIdResolver.requireUserId(currentUserProvider.getLoginId());
        return mapper.selectPortalDocs(null, userId).stream().map(PortalLibraryResponse::from).toList();
    }

    /**
     * 메소드명 : download
     * 하는 일  : 자료 ID로 접근 범위와 CLEAN 파일 소속을 다시 확인한 뒤 내려준다. 파일이 없으면 404.
     * @throws BusinessException LIB_001 자료 또는 파일 없음
     * <pre>[사용처] PortalLibraryController.download</pre>
     */
    public Download download(Long id) {
        Long userId = userIdResolver.requireUserId(currentUserProvider.getLoginId());
        CamelHashMap row = mapper.selectPortalDownload(id, userId);
        if (row == null) {
            throw new BusinessException(LibraryErrorCode.FILE_NOT_FOUND);
        }
        String storageKey = row.getString("storageKey");
        String fileName = row.getString("fileName");
        if (storageKey == null || fileName == null) {
            throw new BusinessException(LibraryErrorCode.FILE_NOT_FOUND);
        }
        try {
            Path target = SecureFileUtils.resolveUnder(storage, storageKey); // 저장소 밖 경로 차단
            return new Download(fileName, Files.readAllBytes(target));
        } catch (IllegalArgumentException | IOException ex) {
            log.warn("사내 자료실 파일을 읽지 못했습니다. postId={}", id); // 경로·예외 메시지는 남기지 않는다
            throw new BusinessException(LibraryErrorCode.FILE_NOT_FOUND);
        }
    }
}

/*
 * [코드 리뷰]
 * - 기능: 자료 메타는 DB(게시판 엔진), 바이너리는 웹 루트 밖 저장소에서 읽는다. 목록은 모든 로그인 사용자에게 같고 숨김 글은 나오지 않는다.
 * - 개선: 자료 업로드·개정 화면과 다운로드 이력(tb_file.dwn_cnt 연동)은 후속 작업. 관리자 자료실 관리(tb_file)와는 별도 저장 구조다.
 * [초보자 핵심 개념]
 * 1) 경로 입력 금지: 클라이언트는 ID 만 보내고 파일 경로는 서버가 DB 에서 찾는다(경로 조작 방지).
 * 2) resolveUnder: 저장소 밖으로 나가는 경로(../)는 예외로 막는다.
 * ============================================================================
 */
