package com.ruda.wcp.global.response;

import java.util.Objects;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.response.ExportFile
 * 프로그램 목적: 파일 다운로드(엑셀 등) 응답 공통 값 객체. 파일명 + 바이트를 담아 Controller 로 전달한다.
 *  - 업무 설명: 업무마다 XxxExportFile 을 따로 만들지 않고 이 record 를 재사용한다.
 *  - 책임      : 다운로드 파일 계약 (파일명 + 내용), 배열 방어적 복사
 *  - 허용 의존 : 없음 (JDK 만)
 *  - 변경 영향 : 엑셀 다운로드 Controller 전체 (file.fileName(), file.content())
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.11.21  WCPS    최초작성 (업무별 XxxExportFile 6종 통합)
 * 2026.11.25  WCPS    표준 주석 적용 (동작 변경 없음)
 * ============================================================================
 */
public record ExportFile(String fileName, byte[] content) {

    /**
     * 메소드명 : ExportFile (compact 생성자)
     * 하는 일  : 파일명 null 을 막고, 내용 배열을 복사해 보관한다.
     * @param fileName 다운로드 파일명 (null 불가)
     * @param content  파일 내용 바이트
     * @throws NullPointerException fileName 또는 content 가 null 인 경우
     */
    public ExportFile {
        Objects.requireNonNull(fileName, "fileName");
        content = content.clone(); // 외부 배열 변경이 내부에 영향을 주지 않게 복사
    }

    /**
     * 메소드명 : content
     * 하는 일  : 내용 배열의 복사본을 돌려준다 (내부 배열이 호출자에게 노출되어 바뀌는 것을 방지).
     * @return 파일 내용 바이트 복사본
     */
    @Override // record 기본 접근자를 방어적 복사 버전으로 재정의
    public byte[] content() {
        return content.clone();
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 다운로드 파일(파일명 + 바이트) 공통 전달 객체.
 * - 데이터 흐름: Service 가 ExcelUtils 로 바이트 생성 → ExportFile → Controller 가 Content-Disposition 과 함께 응답.
 * - 개선점: [주의] 대용량 파일은 바이트 배열이 메모리를 많이 쓰고 복사도 2번 일어난다. TODO:[개선안] 대용량은 스트리밍 응답 검토.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 방어적 복사 : 배열은 참조로 전달되어 외부에서 바꿀 수 있다. 넣을 때·꺼낼 때 복사하면 record 의 불변성이 지켜진다.
 * 2) compact 생성자 : record 에서 필드 대입 없이 검증·보정 코드만 쓰는 생성자 형식.
 * ============================================================================
 */
