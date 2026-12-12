package com.ruda.wcp.module.document.shared.support;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.SecureFileUtils;

import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.document.shared.support.DocumentFileStore
 * 프로그램 목적: 문서 파일을 서버 디스크에 저장·읽기·삭제하고, DB 트랜잭션 결과와 파일 상태를 맞춘다.
 *  - 업무 설명: 파일 시스템은 DB 롤백이 되지 않는다. 그래서 "저장은 즉시, 롤백 시 정리 / 삭제는 커밋 뒤에" 규칙을 적용한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) store: 저장 + 롤백 시 자동 정리  2) read: 저장소 안 경로만 읽기  3) removeAfterCommit: 커밋 후 삭제
 * 코딩 순서 : ① 저장 경로 결정(경로 조작 차단) → ② 파일 쓰기 → ③ 트랜잭션 동기화 등록
 *  - 책임      : 문서 파일의 물리 저장·삭제 (권한·검증은 다루지 않는다)
 *  - 허용 의존 : global(exception·util) / 다른 module 참조 금지
 *  - 사용처    : SharedDocumentService (upload·replace·download·delete)
 *  - 설정      : wcp.documents.storage-path (웹 루트 밖 경로, 기본 ${user.home}/.wcps/documents)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    SharedDocumentService 에서 파일 저장 로직 분리 (동작 변경 없음)
 * ============================================================================
 */
@Slf4j
@Component // 파일 저장 Bean → SharedDocumentService 가 생성자 주입으로 사용
public class DocumentFileStore {

    private final Path storage;

    public DocumentFileStore(@Value("${wcp.documents.storage-path:${user.home}/.wcps/documents}") String path) {
        this.storage = Path.of(path).toAbsolutePath().normalize();
    }

    /**
     * 메소드명 : store
     * 하는 일  : UUID 저장명으로 파일을 쓰고 저장 키를 돌려준다. 트랜잭션이 롤백되면 방금 쓴 파일을 지운다.
     * @param originalName 원본 파일명(확장자 유지용)
     * @param bytes        파일 내용
     * @return 저장 키(DB 의 storage_key 에 기록)
     * @throws BusinessException COM_500 쓰기 실패
     */
    public String store(String originalName, byte[] bytes) {
        String key = SecureFileUtils.createStoredFileName(originalName);
        Path target = SecureFileUtils.resolveUnder(storage, key);
        try {
            Files.createDirectories(storage);
            Files.write(target, bytes, StandardOpenOption.CREATE_NEW); // 같은 이름이 이미 있으면 덮어쓰지 않고 실패
        } catch (IOException ex) {
            deleteQuietly(key);
            throw new BusinessException(CommonErrorCode.INTERNAL_ERROR);
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    deleteQuietly(key); // 롤백·실패 시 고아 파일 방지
                }
            }
        });
        return key;
    }

    /**
     * 메소드명 : read
     * 하는 일  : 저장 키의 파일 내용을 읽는다. 저장소 밖 경로는 resolveUnder 가 거부한다.
     * @throws BusinessException COM_404 파일이 없거나 읽을 수 없음
     */
    public byte[] read(String key) {
        try {
            return Files.readAllBytes(SecureFileUtils.resolveUnder(storage, key));
        } catch (IOException ex) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND);
        }
    }

    /**
     * 메소드명 : removeAfterCommit
     * 하는 일  : DB 커밋이 확정된 뒤에 파일을 삭제한다. 롤백되면 옛 파일이 그대로 남아 DB 와 일치한다.
     */
    public void removeAfterCommit(String key) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                deleteQuietly(key);
            }
        });
    }

    /** 삭제 실패는 업무를 막지 않고 경고만 남긴다(개인정보·경로는 기록하지 않는다). */
    private void deleteQuietly(String key) {
        try {
            Files.deleteIfExists(SecureFileUtils.resolveUnder(storage, key));
        } catch (IOException ex) {
            log.warn("문서 파일 정리가 완료되지 않았습니다. 저장소 점검이 필요합니다.");
        }
    }
}

/* ============================================================================
 * [코드 리뷰] 문서 파일 저장 모듈. 데이터 흐름: Service(트랜잭션) → store/removeAfterCommit → 디스크, 결과는 트랜잭션 훅이 정리.
 * - 보안 관련: 웹 루트 밖 저장·UUID 저장명·경로 조작 차단(resolveUnder) → SonarQube·ZAP 점검 대상. (동작은 분리 전과 동일)
 * - TODO:[개선안] 정리 실패 파일이 쌓일 수 있다. 저장소와 DB 를 대조해 고아 파일을 지우는 점검 배치가 필요하다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 트랜잭션 동기화(TransactionSynchronization): "커밋 후/완료 후"에 실행할 작업을 등록한다. DB 와 파일처럼 서로 다른 저장소를 맞출 때 쓴다.
 * 2) 고아 파일: DB 에는 없는데 디스크에만 남은 파일. 저장은 즉시, 삭제는 커밋 후로 두어 최대한 만들지 않는다.
 * ============================================================================
 */
