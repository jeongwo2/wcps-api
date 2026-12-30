package com.ruda.wcp.module.system.organization.dto.admin;

import java.time.LocalDate;

import com.ruda.wcp.global.util.CamelHashMap;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.ruda.wcp.module.system.organization.OrgPatterns;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * 겸직·부서 책임자 입출력 모음. 같은 화면 묶음에서만 쓰는 값이라 한 파일에 둔다.
 * 요청에는 감사 값·사용 여부를 두지 않는다(서버가 정한다). 응답은 Mapper 의 CamelHashMap 결과를 from() 으로 변환한다.
 */
public final class OrgDtos {

    private OrgDtos() {
    }

    /** 겸직 등록 입력. dutyCode 는 공통코드 DUTY_CODE 값(영문 대문자·밑줄). */
    public record ConcurrentCreate(
            @NotNull @Positive Long userId,
            @NotNull @Positive Long deptId,
            @NotBlank @Size(max = 30) @Pattern(regexp = OrgPatterns.DUTY_CODE) String dutyCode,
            @NotNull LocalDate startDate,
            LocalDate endDate,
            @Size(max = 300) String remark) {
    }

    /** 겸직 수정 입력(사용자·부서는 바꾸지 않는다). */
    public record ConcurrentUpdate(
            @NotBlank @Size(max = 30) @Pattern(regexp = OrgPatterns.DUTY_CODE) String dutyCode,
            @NotNull LocalDate startDate,
            LocalDate endDate,
            @Size(max = 300) String remark) {
    }

    /** 겸직 응답. active 는 오늘 기준 적용 중 여부. */
    public record Concurrent(Long id, Long userId, String userName, Long deptId, String deptName, String dutyCode,
            LocalDate startDate, LocalDate endDate, String remark, boolean active) {
    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(OrgDtos)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @param today 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
        public static Concurrent from(CamelHashMap row, LocalDate today) {
            LocalDate start = row.getLocalDate("startDate");
            LocalDate end = row.getLocalDate("endDate");
            return new Concurrent(row.getLong("concId"), row.getLong("userId"), row.getString("userNm"), row.getLong("deptId"),
                    row.getString("deptNm"), row.getString("dutyCode"), start, end, row.getString("remark"),
                    !start.isAfter(today) && (end == null || !end.isBefore(today)));
        }
    }

    /** 부서 책임자 지정 입력. type: HEAD 부서장 / DEPUTY 부책임자 / CHARGE 담당자. */
    public record ManagerCreate(
            @NotNull @Positive Long deptId,
            @NotNull @Positive Long userId,
            @NotNull @Pattern(regexp = "HEAD|DEPUTY|CHARGE") String type,
            @NotNull LocalDate startDate,
            LocalDate endDate) {
    }

    /** 부서 책임자 응답. */
    public record Manager(Long id, Long deptId, String deptName, Long userId, String userName, String type,
            LocalDate startDate, LocalDate endDate, boolean active) {
    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(OrgDtos)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @param today 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
        public static Manager from(CamelHashMap row, LocalDate today) {
            LocalDate start = row.getLocalDate("startDate");
            LocalDate end = row.getLocalDate("endDate");
            return new Manager(row.getLong("managerId"), row.getLong("deptId"), row.getString("deptNm"), row.getLong("userId"),
                    row.getString("userNm"), row.getString("managerTypeCode"), start, end,
                    !start.isAfter(today) && (end == null || !end.isBefore(today)));
        }
    }
}
