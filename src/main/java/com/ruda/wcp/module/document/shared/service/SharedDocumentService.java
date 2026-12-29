package com.ruda.wcp.module.document.shared.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.util.SecureFileUtils;
import com.ruda.wcp.module.document.shared.dto.DocumentResponse;
import com.ruda.wcp.module.document.shared.dto.DocumentShareRequest;
import com.ruda.wcp.module.document.shared.dto.DocumentUserResponse;
import com.ruda.wcp.module.document.shared.mapper.SharedDocumentMapper;
import com.ruda.wcp.module.document.shared.model.DocumentShare;
import com.ruda.wcp.module.document.shared.model.SharedDocument;
import com.ruda.wcp.module.document.shared.support.DocumentFileStore;
import com.ruda.wcp.module.document.shared.support.DocumentFileValidator;
import com.ruda.wcp.global.security.CurrentUserProvider;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.document.shared.service.SharedDocumentService
 * 프로그램 목적: 내 문서(DOC_SHR_MGT)의 업로드·다운로드·내용 교체·삭제와 사용자별 공유 권한을 관리한다.
 *  - 업무 설명: 소유자는 공유·삭제, 유효한(만료 전) READ 공유자는 다운로드, EDIT 공유자는 같은 문서의 파일 교체가 가능하다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 권한 판단(소유자·공유 권한)  2) 문서 메타 CRUD·공유  3) 파일 검증·저장은 support 클래스에 위임
 * 코딩 순서 : ① 로그인 사용자 확인 → ② 문서 조회(필요 시 행 잠금) → ③ 권한 검사 → ④ 파일 검증·저장 → ⑤ DB 반영
 *  - 책임      : 문서 권한 규칙과 업무 흐름 (파일 형식 검증=DocumentFileValidator, 디스크 저장·정리=DocumentFileStore)
 *  - 허용 의존 : global, module.document.shared 내부 / 다른 module 참조 금지
 *  - 변경 영향 : /api/portal/documents 전체, tb_doc_document·tb_doc_share
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.11.18  WCPS    문서 저장·공유 구현
 * 2026.11.20  WCPS    파일 검증·저장을 support 로 분리, 주석 표준화 (동작 변경 없음)
 * ============================================================================
 */
@Service // 업무 로직 Bean
@Slf4j
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본은 조회 전용 트랜잭션, 변경 메서드만 @Transactional 로 덮어쓴다
public class SharedDocumentService {

    /** 공유 권한 값 (tb_doc_share.permission, DocumentShareRequest 의 READ|EDIT 와 같다). */
    private static final String PERMISSION_EDIT = "EDIT";

    private final SharedDocumentMapper mapper;
    private final CurrentUserProvider currentUser;
    private final DocumentFileValidator validator;
    private final DocumentFileStore fileStore;

    /** 다운로드 결과. 파일명과 내용을 Controller 가 응답 헤더·본문으로 사용한다. */
    public record Download(String name, byte[] bytes) {}

    // ------------------------------------------------------------------------
    // [조회] 내 문서 · 공유받은 문서 · 공유 대상 사용자
    // ------------------------------------------------------------------------

    /**
     * 메소드명 : users
     * 하는 일  : 공유 대상으로 고를 수 있는 사용자 목록 (본인 제외)
     * <pre>[사용처] SharedDocumentController.users</pre>
     */
    public List<DocumentUserResponse> users() {
        return mapper.users(requireUserId());
    }

    /**
     * 메소드명 : mine
     * 하는 일  : 내가 소유한 문서와 각 문서의 공유 현황 목록
     * <pre>[사용처] SharedDocumentController.mine</pre>
     */
    public List<DocumentResponse> mine() {
        return mapper.mine(requireUserId()).stream().map(doc -> {
            doc.setShares(mapper.shares(doc.getId())); // 문서마다 공유 목록을 채운다 (문서 수만큼 조회)
            return DocumentResponse.of(doc);
        }).toList();
    }

    /**
     * 메소드명 : shared
     * 하는 일  : 나에게 공유된 문서 목록 (만료되지 않은 공유만)
     * <pre>[사용처] SharedDocumentController.shared</pre>
     */
    public List<DocumentResponse> shared() {
        return mapper.shared(requireUserId(), today()).stream().map(DocumentResponse::of).toList();
    }

    /** 소유자 또는 유효한 공유 권한자에게 문서 메타데이터를 반환한다. */
    public DocumentResponse detail(Long id) {
        Long userId = requireUserId();
        SharedDocument doc = findOrThrow(id, false);
        requireAccess(doc, userId, false);
        if (doc.getOwnerId().equals(userId)) {
            doc.setShares(mapper.shares(id));
        } else {
            DocumentShare grant = mapper.grant(id, userId, today());
            if (grant == null) throw new BusinessException(CommonErrorCode.FORBIDDEN);
            doc.setPermission(grant.getPermission());
            doc.setExpires(grant.getExpires());
        }
        return DocumentResponse.of(doc);
    }

    // ------------------------------------------------------------------------
    // [변경] 업로드 · 공유 · 공유 해제 · 삭제 · 내용 교체 · 다운로드
    // ------------------------------------------------------------------------

    /**
     * 메소드명 : upload
     * 하는 일  : 파일을 검증·저장하고 소유자를 로그인 사용자로 하여 문서를 등록한다.
     * @throws BusinessException 검증 실패(400/415), 같은 이름 중복(409)
     * <pre>[사용처] SharedDocumentController.upload</pre>
     */
    @Transactional
    public DocumentResponse upload(MultipartFile file) {
        Long ownerId = requireUserId();
        String name = file.getOriginalFilename();
        validator.validateName(name);
        byte[] content = validator.readContent(file);
        String mime = validator.detectMime(name, content);
        String storageKey = fileStore.store(name, content); // DB 가 롤백되면 이 파일도 자동 삭제된다

        SharedDocument doc = new SharedDocument();
        doc.setOwnerId(ownerId);
        doc.setName(name);
        doc.setStorageKey(storageKey);
        doc.setSize(content.length);
        doc.setMimeType(mime);
        try {
            mapper.insert(doc);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        return DocumentResponse.of(findOrThrow(doc.getId(), false));
    }

    /**
     * 메소드명 : share
     * 하는 일  : 소유자가 다른 사용자에게 문서를 공유한다. 이미 공유 중이면 권한·만료일을 새 값으로 바꾼다.
     * @throws BusinessException 소유자 아님(403), 본인에게 공유·지난 만료일·공유 대상 아님(400)
     * <pre>[사용처] SharedDocumentController.share</pre>
     */
    @Transactional
    public void share(Long id, DocumentShareRequest input) {
        Long ownerId = requireUserId();
        requireOwner(findOrThrow(id, true), ownerId);
        boolean toSelf = ownerId.equals(input.userId());
        boolean alreadyExpired = input.expires() != null && input.expires().isBefore(today());
        boolean notShareable = mapper.users(ownerId).stream().noneMatch(user -> user.id().equals(input.userId()));
        if (toSelf || alreadyExpired || notShareable) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        // 문서 행 잠금(findOrThrow lock=true)으로 공유 추가·변경·해제와 삭제의 경합을 직렬화한다.
        mapper.deleteShare(id, input.userId()); // 삭제 후 다시 넣는 방식으로 "추가·변경"을 한 경로로 처리
        mapper.insertShare(id, input.userId(), input.permission(), input.expires(), currentUser.getLoginId());
        log.info("[문서공유] 공유 설정 완료: docId={}, targetUserId={}, permission={}", id, input.userId(), input.permission());
    }

    /**
     * 메소드명 : unshare
     * 하는 일  : 소유자가 특정 사용자의 공유를 해제한다.
     * <pre>[사용처] SharedDocumentController.unshare</pre>
     */
    @Transactional
    public void unshare(Long id, Long targetUserId) {
        requireOwner(findOrThrow(id, true), requireUserId());
        mapper.deleteShare(id, targetUserId);
        log.info("[문서공유] 공유 해제 완료: docId={}, targetUserId={}", id, targetUserId);
    }

    /**
     * 메소드명 : delete
     * 하는 일  : 소유자가 문서를 삭제한다. 실제 파일은 DB 커밋이 확정된 뒤에 지운다.
     * <pre>[사용처] SharedDocumentController.delete</pre>
     */
    @Transactional
    public void delete(Long id) {
        Long ownerId = requireUserId();
        SharedDocument doc = findOrThrow(id, true);
        requireOwner(doc, ownerId);
        mapper.delete(id, ownerId);
        log.info("[문서공유] 문서 삭제 완료: docId={}", id);
        fileStore.removeAfterCommit(doc.getStorageKey());
    }

    /**
     * 메소드명 : replace
     * 하는 일  : 소유자 또는 EDIT 공유자가 문서의 파일 내용만 교체한다. 문서 이름·확장자는 유지한다.
     * @throws BusinessException 권한 없음(403), 확장자 불일치·검증 실패(400/415)
     * <pre>[사용처] SharedDocumentController.replace</pre>
     */
    @Transactional
    public void replace(Long id, MultipartFile file) {
        Long userId = requireUserId();
        SharedDocument doc = findOrThrow(id, true);
        requireAccess(doc, userId, true);
        String oldExtension = SecureFileUtils.getExtension(doc.getName());
        if (!oldExtension.equals(SecureFileUtils.getExtension(file.getOriginalFilename()))) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        byte[] bytes = validator.readContent(file);
        String mime = validator.detectMime(doc.getName(), bytes);
        String newKey = fileStore.store(doc.getName(), bytes);
        mapper.updateContent(id, newKey, bytes.length, mime, currentUser.getLoginId());
        log.info("[문서공유] 문서 교체 완료: docId={}, sizeBytes={}", id, bytes.length);
        fileStore.removeAfterCommit(doc.getStorageKey()); // 옛 파일은 커밋 뒤 삭제 → 롤백되면 그대로 유지
    }

    /**
     * 메소드명 : download
     * 하는 일  : 소유자 또는 유효한 공유자가 파일을 내려받는다.
     * @throws BusinessException 권한 없음(403), 문서·파일 없음(404)
     * <pre>[사용처] SharedDocumentController.download</pre>
     */
    @Transactional
    public Download download(Long id) {
        Long userId = requireUserId();
        // 공유 해제·삭제와 파일 읽기가 경합하지 않도록 같은 문서를 잠근다.
        SharedDocument doc = findOrThrow(id, true);
        requireAccess(doc, userId, false);
        return new Download(doc.getName(), fileStore.read(doc.getStorageKey()));
    }

    // ------------------------------------------------------------------------
    // [내부] 사용자·문서 조회와 권한 검사
    // ------------------------------------------------------------------------

    /**
     * 메소드명 : today
     * 하는 일  : 오늘 날짜(Asia/Seoul)를 돌려준다.
     * @return 오늘 날짜
     * <pre>
     *  [사용처] 문서 공유 기간 검증
     * </pre>
     */
    private LocalDate today() {
        return DateTimeUtils.today();
    }

    /** 로그인 ID → 사용자 PK. 사용자 행이 없으면 403. */
    private Long requireUserId() {
        Long id = mapper.findUser(currentUser.getLoginId());
        if (id == null) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN);
        }
        return id;
    }

    /** 문서 조회. lock=true 이면 행 잠금(SELECT ... FOR UPDATE)으로 조회한다. 없으면 404. */
    private SharedDocument findOrThrow(Long id, boolean lock) {
        SharedDocument doc = lock ? mapper.lock(id) : mapper.find(id);
        if (doc == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND);
        }
        return doc;
    }

    /** 소유자만 허용. 아니면 403. */
    private void requireOwner(SharedDocument doc, Long userId) {
        if (!doc.getOwnerId().equals(userId)) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN);
        }
    }

    /** 소유자이거나 유효한 공유 권한이 있으면 허용. needEdit=true 이면 EDIT 권한만 허용. 아니면 403. */
    private void requireAccess(SharedDocument doc, Long userId, boolean needEdit) {
        if (doc.getOwnerId().equals(userId)) {
            return;
        }
        DocumentShare grant = mapper.grant(doc.getId(), userId, today());
        if (grant == null || (needEdit && !PERMISSION_EDIT.equals(grant.getPermission()))) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN);
        }
    }
}

/* ============================================================================
 * [코드 리뷰] 내 문서 업무 서비스. 데이터 흐름: Controller → 사용자 확인 → 문서 잠금 조회 → 권한 검사 → 검증·저장(support) → DB 반영.
 * - 보안 관련: 소유자·공유 권한 서버 검증(IDOR 방지), 파일 업로드 검증 → SonarQube·ZAP 점검 대상. (동작은 분리 전과 동일)
 * - TODO:[개선안] mine() 은 문서마다 공유 목록을 조회한다(N+1). 문서가 많아지면 한 번에 조회하도록 바꾼다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 행 잠금(SELECT ... FOR UPDATE): 같은 문서를 두 사람이 동시에 바꾸거나 삭제하지 못하게 순서대로 처리한다.
 * 2) 책임 분리: 권한은 Service, 파일 검증·저장은 support 클래스가 맡아 규칙을 바꿀 때 영향 범위를 줄인다.
 * ============================================================================
 */
