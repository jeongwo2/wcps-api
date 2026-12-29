package com.ruda.wcp.module.content.survey.mapper;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;

/** 설문조사 SQL 연결 (SQL: resources/mapper/content/survey/SurveyMapper.xml). 순서: 서비스 → Mapper → XML. */
@Mapper
public interface SurveyMapper {
    /** 사용자의 원소속 부서와 유효한 겸직 부서 ID 목록(설문 대상 부서 검증용). */
    List<Long> selectUserDeptIds(@Param("userId") Long userId, @Param("today") LocalDate today);

    /** 사용자에게 보이는 설문(전사 + 대상 부서 소속)과 내 응답 상태·참여 인원·대상 인원. postId 가 있으면 1건. */
    List<CamelHashMap> selectSurveys(@Param("userId") Long userId, @Param("deptIds") List<Long> deptIds,
            @Param("keyword") String keyword, @Param("postId") Long postId);

    Optional<CamelHashMap> selectMyResponse(@Param("postId") Long postId, @Param("userId") Long userId);

    int insertResponse(@Param("postId") Long postId, @Param("userId") Long userId, @Param("answers") String answers,
            @Param("status") String status, @Param("loginId") String loginId);

    /** 임시저장 상태인 내 응답만 갱신한다(제출 완료분은 0건). */
    int updateDraft(@Param("postId") Long postId, @Param("userId") Long userId, @Param("answers") String answers, @Param("loginId") String loginId);

    /** 임시 응답 삭제는 설문 ID와 본인 ID, DRAFT 상태로 제한한다. */
    int deleteDraft(@Param("postId") Long postId, @Param("userId") Long userId);

    /** 임시저장 상태인 내 응답을 제출 완료로 바꾼다. 제출 일시는 created_at 에 다시 기록한다. */
    int submitDraft(@Param("postId") Long postId, @Param("userId") Long userId, @Param("answers") String answers, @Param("loginId") String loginId);

    /** 제출 완료된 응답 본문만 조회한다. 응답자 식별 컬럼은 조회하지 않는다. */
    List<String> selectSubmittedAnswers(@Param("postId") Long postId);
}
