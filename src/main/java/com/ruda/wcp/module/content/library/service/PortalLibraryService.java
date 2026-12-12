package com.ruda.wcp.module.content.library.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.JsonUtils;
import com.ruda.wcp.global.util.SecureFileUtils;
import com.ruda.wcp.module.content.library.LibraryErrorCode;
import com.ruda.wcp.module.content.library.dto.response.PortalLibraryResponse;
import com.ruda.wcp.module.content.library.mapper.LibraryMapper;

import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.library.service.PortalLibraryService
 * 프로그램 목적: 일반 사용자 사내 자료실 - 자료 목록 조회, 파일 다운로드
 * 주요 기능   : 1) list: 게시 중인 자료 전체(분류·검색은 화면에서 필터)  2) download: ID 로만 파일 읽기(경로 입력 금지, 저장소 밖 경로 차단)
 * 데이터      : 자료 = tb_board_post(BRD_LIBRARY, meta_json 에 분류·문서번호·주관 부서·버전·시행일·파일명·저장 키·개정 이력)
 *               실제 파일 = wcp.library.storage-path(웹 루트 밖) 아래 meta_json.storageKey 경로
 * 변경이력    : 2026.11.23 신규 작성.
 * ============================================================================
 */
@Slf4j
@Service // 사내 자료실 사용자 서비스
public class PortalLibraryService {

    public record Download(String name, byte[] bytes) {}

    private final LibraryMapper mapper;
    private final Path storage;

    public PortalLibraryService(LibraryMapper mapper,
            @Value("${wcp.library.storage-path:${user.home}/.wcps/library}") String storagePath) {
        this.mapper = mapper;
        this.storage = Path.of(storagePath).toAbsolutePath().normalize();
    }

    /**
     * 메소드명 : list
     * 하는 일  : 게시 중인 사내 자료 목록을 돌려준다. 저장 경로는 응답에 포함하지 않는다.
     * <pre>[사용처] PortalLibraryController.list</pre>
     */
    public List<PortalLibraryResponse> list() {
        return mapper.selectPortalDocs(null).stream().map(PortalLibraryResponse::from).toList();
    }

    /**
     * 메소드명 : download
     * 하는 일  : 자료 ID 로 파일을 읽어 돌려준다. 파일이 아직 올라와 있지 않으면 404.
     * @throws BusinessException LIB_001 자료 또는 파일 없음
     * <pre>[사용처] PortalLibraryController.download</pre>
     */
    public Download download(Long id) {
        CamelHashMap row = mapper.selectPortalDocs(id).stream().findFirst()
                .orElseThrow(() -> new BusinessException(LibraryErrorCode.FILE_NOT_FOUND));
        Map<String, Object> meta = JsonUtils.isValidJson(row.getString("metaJson")) ? JsonUtils.toMap(row.getString("metaJson")) : Map.of();
        String storageKey = meta.get("storageKey") == null ? null : String.valueOf(meta.get("storageKey"));
        String fileName = meta.get("fileName") == null ? null : String.valueOf(meta.get("fileName"));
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
