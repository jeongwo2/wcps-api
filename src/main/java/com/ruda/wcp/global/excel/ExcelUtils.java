package com.ruda.wcp.global.excel;

import com.ruda.wcp.global.util.DateTimeUtils;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import org.apache.poi.ss.SpreadsheetVersion;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.WorkbookUtil;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;

import com.ruda.wcp.global.api.ExportFile;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.excel.ExcelUtils
 * 프로그램 목적: 목록 데이터를 xlsx 파일로 내려받게 하는 공통 엑셀 다운로드 기능을 제공한다.
 *  - 업무 설명: 컬럼 정의(헤더 + 값 추출 함수)만 넘기면 어떤 목록이든 엑셀로 만든다. 개인정보는 마스킹 후 넘긴다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 헤더 행 생성·고정  2) 타입별 셀 기록  3) 대용량 스트리밍(SXSSF)
 * 코딩 순서 : ① 컬럼 정의 record → ② 워크북·시트 → ③ 헤더 → ④ 행 반복 기록 → ⑤ 출력
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 */
/**
 * 목록 엑셀(xlsx) 다운로드. 대용량도 메모리를 적게 쓰도록 SXSSF(스트리밍)를 사용한다.
 * <pre>
 * List&lt;ExcelColumn&lt;CodeGroupResponse&gt;&gt; columns = List.of(
 *         new ExcelColumn&lt;&gt;("코드그룹 코드", CodeGroupResponse::codeGrpCode),
 *         new ExcelColumn&lt;&gt;("코드그룹명", CodeGroupResponse::codeGrpNm));
 * ExcelUtils.write(outputStream, "공통코드", columns, list);
 * </pre>
 * 문자열은 수식이 아닌 문자 셀로 기록되므로 셀 값으로 수식이 실행되지 않는다.
 * 개인정보 컬럼은 마스킹({@link MaskingUtils}) 후 넘기고, 다운로드 이력을 남긴다.
 */
public final class ExcelUtils {

    /** xlsx 최대 행 수 - 헤더 1행 */
    public static final int MAX_DATA_ROWS = SpreadsheetVersion.EXCEL2007.getMaxRows() - 1;

    public static final String XLSX_EXTENSION = ".xlsx";

    private static final int ROW_ACCESS_WINDOW = 100;
    private static final int MIN_COLUMN_WIDTH = 12;
    private static final int MAX_COLUMN_WIDTH = 60;
    private static final int WIDTH_UNIT = 256;

    /** 엑셀 컬럼 정의: 헤더명 + 값 추출 함수. */
    public record ExcelColumn<T>(String header, Function<T, ?> extractor) {
        public ExcelColumn {
            Objects.requireNonNull(header, "header");
            Objects.requireNonNull(extractor, "extractor");
        }
    }

    private ExcelUtils() {
    }

    /** rows 를 xlsx 로 out 에 기록한다. out 은 호출부가 닫는다. */
    public static <T> void write(OutputStream out, String sheetName, List<ExcelColumn<T>> columns, List<T> rows)
            throws IOException {
        if (rows.size() > MAX_DATA_ROWS) {
            throw new IllegalArgumentException("엑셀 최대 행 수를 초과했습니다.");
        }
        try (SXSSFWorkbook workbook = new SXSSFWorkbook(ROW_ACCESS_WINDOW)) {
            Sheet sheet = workbook.createSheet(WorkbookUtil.createSafeSheetName(sheetName));
            writeHeader(sheet, headerStyle(workbook), columns);
            int rowIndex = 1;
            for (T item : rows) {
                Row row = sheet.createRow(rowIndex++);
                for (int col = 0; col < columns.size(); col++) {
                    setValue(row.createCell(col), columns.get(col).extractor().apply(item));
                }
            }
            workbook.write(out);
        }
    }

    /** rows 를 xlsx 바이트로 만든다. 메모리 스트림 IO 오류는 500 으로 처리되도록 비검사 예외로 감싼다. */
    public static <T> byte[] toBytes(String sheetName, List<ExcelColumn<T>> columns, List<T> rows) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            write(out, sheetName, columns, rows);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** 고정 파일명으로 다운로드 파일을 만든다. */
    public static <T> ExportFile toExportFile(String fileName, String sheetName, List<ExcelColumn<T>> columns,
            List<T> rows) {
        return new ExportFile(fileName, toBytes(sheetName, columns, rows));
    }

    /** "{filePrefix}yyyyMMddHHmmss.xlsx" 파일명으로 다운로드 파일을 만든다. */
    public static <T> ExportFile toTimestampedExportFile(String filePrefix, String sheetName,
            List<ExcelColumn<T>> columns, List<T> rows) {
        String fileName = filePrefix + DateTimeUtils.format(DateTimeUtils.now(), DateTimeUtils.PATTERN_DATETIME)
                + XLSX_EXTENSION;
        return toExportFile(fileName, sheetName, columns, rows);
    }

    private static <T> void writeHeader(Sheet sheet, CellStyle style, List<ExcelColumn<T>> columns) {
        Row header = sheet.createRow(0);
        for (int col = 0; col < columns.size(); col++) {
            String title = columns.get(col).header();
            Cell cell = header.createCell(col);
            cell.setCellValue(title);
            cell.setCellStyle(style);
            int width = (int) Math.max(MIN_COLUMN_WIDTH,
                    Math.min(title.length() * 2L + 4, MAX_COLUMN_WIDTH));
            sheet.setColumnWidth(col, width * WIDTH_UNIT);
        }
        sheet.createFreezePane(0, 1);
    }

    private static CellStyle headerStyle(SXSSFWorkbook workbook) {
        Font font = workbook.createFont();
        font.setBold(true);
        CellStyle style = workbook.createCellStyle();
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return style;
    }

    private static void setValue(Cell cell, Object value) {
        if (value == null) {
            cell.setBlank();
        } else if (value instanceof BigDecimal decimal) {
            cell.setCellValue(decimal.doubleValue());
        } else if (value instanceof Number number) {
            cell.setCellValue(number.doubleValue());
        } else if (value instanceof Boolean bool) {
            cell.setCellValue(bool);
        } else if (value instanceof LocalDateTime dateTime) {
            cell.setCellValue(DateTimeUtils.format(dateTime, DateTimeUtils.PATTERN_DATETIME_DASH));
        } else if (value instanceof LocalDate date) {
            cell.setCellValue(DateTimeUtils.format(date, DateTimeUtils.PATTERN_DATE_DASH));
        } else {
            cell.setCellValue(value.toString());
        }
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 1) 헤더 행 생성·고정  2) 타입별 셀 기록  3) 대용량 스트리밍(SXSSF)
 * - 데이터 흐름 : 목록 + 컬럼 정의 → SXSSF(100행씩 디스크로 내보냄) → OutputStream(HTTP 응답).
 * - 개선 포인트 : 다운로드 이력(개인정보 포함 시) 기록은 호출하는 업무 Service 에서 처리한다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) SXSSF 스트리밍 : 모든 행을 메모리에 두지 않고 일정 행 수만 유지한다. 수십만 건도 메모리 부족 없이 만든다.
 * 2) 함수형 인터페이스(Function) : CodeGroupResponse::codeGrpNm 처럼 값 꺼내는 방법을 인자로 넘겨, 하나의 메서드로 모든 DTO 를 처리한다.
 * ============================================================================
 */
