package com.ruda.wcp.module.content.notification.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.apache.commons.lang3.StringUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.type.TypeReference;
import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.api.ExportFile;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.excel.ExcelUtils;
import com.ruda.wcp.global.excel.ExcelUtils.ExcelColumn;
import com.ruda.wcp.global.util.HashUtils;
import com.ruda.wcp.global.util.JsonUtils;
import com.ruda.wcp.global.util.MaskingUtils;
import com.ruda.wcp.module.content.notification.NotificationErrorCode;
import com.ruda.wcp.module.content.notification.dto.NotifTplRequests;
import com.ruda.wcp.module.content.notification.dto.NotifTplRequests.ChannelItem;
import com.ruda.wcp.module.content.notification.dto.NotifTplResponses;
import com.ruda.wcp.module.content.notification.mapper.NotifTplAdminMapper;
import com.ruda.wcp.global.security.AdministratorChecker;
import com.ruda.wcp.global.audit.HistoryRecorder;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notification.service.NotifTplAdminService
 * 프로그램 목적: 알림 템플릿 관리(CSM_MSG_TPL) 업무 로직(목록·상세·저장·사용 전환·미리보기·테스트 발송·이력·엑셀)
 *  - 업무 설명: 관리자(최고관리자)만 접근한다. 템플릿은 tb_ntcn_tmpl 한 행(한국어)에 채널별 문구 JSON(channel_body_json)을 두고,
 *    기존 단일 채널 컬럼(send_type_code, subject_tmpl, tmpl_cntnt, link_url_pat)은 첫 사용 채널 값으로 함께 채워 기존 발송 배치와 호환한다.
 *  - 낙관적 잠금 version 은 행의 updated_at 이다.
 * 주요 기능 : 1) 조회(목록·상세·사용 현황·변수·이력·엑셀)  2) 저장·사용 전환  3) 미리보기·테스트 발송(본인 고정)
 * 변경이력: 2026.12.15  WCPS    최초작성 (설계서 SDS-CSM_MSG_TPL v0.1)
 * ============================================================================
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true) // 기본은 조회 전용, 쓰기 메서드만 @Transactional
public class NotifTplAdminService {

    private static final String YES = "Y";
    private static final String NO = "N";
    private static final String ALL = "ALL";
    private static final String ACTION_USE = "USE";
    private static final String ACTION_TEST = "TEST";
    private static final int USAGE_DAYS = 30;
    private static final int EXPORT_MAX = 10_000;
    private static final int HIST_DEFAULT_MONTHS = 6;
    private static final int HIST_MAX_DAYS = 366;
    private static final int CUT = 100;
    private static final int SUBJECT_MAX = 255;
    private static final int LINK_MAX = 200;
    private static final TypeReference<Map<String, ChannelItem>> BODY_TYPE = new TypeReference<>() {
    };

    private final NotifTplAdminMapper mapper;
    private final NotifRenderService renderer;
    private final NotifChannelConfigService configService;
    private final AdministratorChecker administratorChecker;
    private final HistoryRecorder historyRecorder;

    // ================================================================== ① 조회

    /**
     * 메소드명 : getTemplates
     * 하는 일  : 템플릿 목록을 검색·페이징 조회한다(채널 조건은 저장 JSON 의 사용 여부를 본다).
     * @param c 검색 조건
     * @return 목록, 총 건수, 사용/중지 전체 건수
     * @throws BusinessException COM_403
     * <pre>
     *  [사용처] NotifTplAdminController.getTemplates
     * </pre>
     */
    public NotifTplResponses.TplList getTemplates(NotifTplRequests.TplSearch c) {
        administratorChecker.requireAdministrator();
        String ch = channelOf(c);
        String like = likeOf(ch);
        String legacy = ch == null ? null : NotifTplCatalog.SEND_TYPE.get(ch);
        long total = mapper.countTplList(c, like, legacy);
        List<NotifTplResponses.TplRow> list = total == 0 ? List.of()
                : mapper.selectTplList(c, like, legacy, c.getSize(), c.getOffset()).stream().map(NotifTplAdminService::toRow).toList();
        CamelHashMap counts = mapper.selectTplCounts().orElseGet(CamelHashMap::new);
        return new NotifTplResponses.TplList(list, total, longOf(counts, "useCnt"), longOf(counts, "stopCnt"));
    }

    /**
     * 메소드명 : getTemplate
     * 하는 일  : 템플릿 상세(채널별 문구, version, 최근 30일 발송 건수)를 조회한다.
     * @param tplId 템플릿 ID
     * @return 상세
     * @throws BusinessException NTF_001, COM_403
     * <pre>
     *  [사용처] NotifTplAdminController.getTemplate
     * </pre>
     */
    public NotifTplResponses.TplDetail getTemplate(Long tplId) {
        administratorChecker.requireAdministrator();
        CamelHashMap d = mapper.selectTplDetail(tplId).orElseThrow(() -> new BusinessException(NotificationErrorCode.TEMPLATE_NOT_FOUND));
        CamelHashMap u = usage(tplId);
        return new NotifTplResponses.TplDetail(d.getLong("tplId"), d.getString("tplCode"), d.getString("tplNm"), d.getString("notifTypeCode"),
                d.getString("urgentYn"), d.getString("useYn"), readBody(d), d.getLocalDateTime("updatedAt"), longOf(u, "sendCnt"), longOf(u, "failCnt"),
                d.getString("updatedByNm"), d.getLocalDateTime("updatedAt"));
    }

    /** 템플릿 코드 사용 가능 여부(중복확인) */
    public NotifTplResponses.Availability checkCode(String tplCode) {
        administratorChecker.requireAdministrator();
        return new NotifTplResponses.Availability(mapper.countByCode(tplCode) == 0);
    }

    /** 최근 30일 발송·실패·대기 건수(사용중지 확인창용) */
    public NotifTplResponses.Usage getUsage(Long tplId) {
        administratorChecker.requireAdministrator();
        mapper.selectTplDetail(tplId).orElseThrow(() -> new BusinessException(NotificationErrorCode.TEMPLATE_NOT_FOUND));
        CamelHashMap u = usage(tplId);
        return new NotifTplResponses.Usage(longOf(u, "sendCnt"), longOf(u, "failCnt"), longOf(u, "pendingCnt"));
    }

    /** 알림유형별 허용 변수(변수 칩). type 이 없으면 전체 */
    public List<NotifTplResponses.Variable> getVariables(String type) {
        administratorChecker.requireAdministrator();
        return NotifTplCatalog.variablesOf(type).stream()
                .map(v -> new NotifTplResponses.Variable(v.key(), v.label(), type != null && v.requiredFor(type), v.sample())).toList();
    }

    /**
     * 메소드명 : getHistories
     * 하는 일  : 템플릿 변경 이력을 기간·유형으로 조회한다(기본 최근 6개월, 최대 366일).
     * @param tplId 템플릿 ID
     * @param c 조회 조건
     * @return 이력 페이지
     * @throws BusinessException NTF_001, COM_400, COM_403
     * <pre>
     *  [사용처] NotifTplAdminController.getHistories
     * </pre>
     */
    public PageResponse<NotifTplResponses.HistRow> getHistories(Long tplId, NotifTplRequests.HistSearch c) {
        administratorChecker.requireAdministrator();
        mapper.selectTplDetail(tplId).orElseThrow(() -> new BusinessException(NotificationErrorCode.TEMPLATE_NOT_FOUND));
        LocalDate to = c.getTo() == null ? DateTimeUtils.today() : c.getTo();
        LocalDate from = c.getFrom() == null ? to.minusMonths(HIST_DEFAULT_MONTHS) : c.getFrom();
        if (from.isAfter(to) || from.plusDays(HIST_MAX_DAYS).isBefore(to)) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        LocalDateTime f = DateTimeUtils.startOfDay(from);
        LocalDateTime t = DateTimeUtils.startOfNextDay(to);
        long total = mapper.countHistories(tplId, c, f, t);
        List<NotifTplResponses.HistRow> rows = total == 0 ? List.of() : mapper.selectHistories(tplId, c, f, t, c.getSize(), c.getOffset()).stream()
                .map(h -> new NotifTplResponses.HistRow(h.getLong("historyId"), h.getLocalDateTime("changedAt"), h.getString("changeType"),
                        h.getString("beforeVal"), h.getString("afterVal"), h.getString("changeReason"), h.getString("changedByNm"))).toList();
        return PageResponse.of(rows, total, c);
    }

    /**
     * 메소드명 : exportTemplates
     * 하는 일  : 목록 조건 그대로 엑셀(본문 제외, 최대 10,000건)을 만든다. 수식 주입을 막기 위해 = + - @ 로 시작하는 값 앞에 작은따옴표를 붙인다.
     * @param c 검색 조건(페이지 값은 무시)
     * @return 엑셀 파일
     * @throws BusinessException COM_400(10,000건 초과), COM_403
     * <pre>
     *  [사용처] NotifTplAdminController.exportTemplates
     * </pre>
     */
    public ExportFile exportTemplates(NotifTplRequests.TplSearch c) {
        administratorChecker.requireAdministrator();
        String ch = channelOf(c);
        String like = likeOf(ch);
        String legacy = ch == null ? null : NotifTplCatalog.SEND_TYPE.get(ch);
        if (mapper.countTplList(c, like, legacy) > EXPORT_MAX) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        List<NotifTplResponses.TplRow> rows = mapper.selectTplList(c, like, legacy, EXPORT_MAX, 0).stream().map(NotifTplAdminService::toRow).toList();
        List<ExcelColumn<NotifTplResponses.TplRow>> columns = List.of(
                new ExcelColumn<>("템플릿코드", r -> safe(r.tplCode())), new ExcelColumn<>("템플릿명", r -> safe(r.tplNm())),
                new ExcelColumn<>("알림유형", r -> safe(r.notifTypeNm())), new ExcelColumn<>("채널", r -> String.join(",", r.channels())),
                new ExcelColumn<>("긴급", NotifTplResponses.TplRow::urgentYn), new ExcelColumn<>("사용", NotifTplResponses.TplRow::useYn),
                new ExcelColumn<>("수정일시", NotifTplResponses.TplRow::updatedAt));
        return ExcelUtils.toTimestampedExportFile("알림템플릿", "알림템플릿", columns, rows);
    }

    // ================================================================== ② 저장·사용 전환

    /**
     * 메소드명 : saveTemplate
     * 하는 일  : 템플릿을 등록(tplId=null)하거나 수정한다. 채널 문구를 정리·검증한 뒤 JSON 과 첫 사용 채널 값을 함께 저장한다.
     * @param tplId 수정이면 템플릿 ID, 등록이면 null
     * @param req 저장 요청(수정은 version 필수, tpl_code 는 무시)
     * @return 저장 결과(ID, 새 version)
     * @throws BusinessException NTF_002(코드 중복), NTF_003, NTF_006~010, COM_409(version 충돌)
     * <pre>
     *  [사용처] NotifTplAdminController.createTemplate / updateTemplate
     *  [3 단계] 핵심 로직: 1) 정리·검증 2) 행 잠금·version 3) 저장 4) 변경 이력
     * </pre>
     */
    @Transactional
    public NotifTplResponses.SaveResult saveTemplate(Long tplId, NotifTplRequests.TplSave req) {
        String actor = administratorChecker.requireAdministrator();
        // 1) 채널 문구 정리·검증
        Map<String, ChannelItem> body = renderer.normalize(req.channelBody());
        renderer.validate(req.notifTypeCode(), body);
        // 2) 등록은 코드 중복 확인, 수정은 기존 행 잠금
        boolean creating = tplId == null;
        CamelHashMap before = creating ? null : lockForUpdate(tplId, req.version());
        if (creating) {
            requireNewCode(req.tplCode());
        }
        // 3) 저장
        CamelHashMap row = toRowValues(req, body, actor);
        Long id = creating ? insertTemplate(row, req.tplCode()) : updateTemplate(tplId, row, req.version());
        // 4) 변경 이력
        recordTemplateChange(id, before, body, req);
        CamelHashMap saved = mapper.selectTplDetail(id).orElseThrow(() -> new BusinessException(NotificationErrorCode.TEMPLATE_NOT_FOUND));
        return new NotifTplResponses.SaveResult(id, saved.getLocalDateTime("updatedAt"));
    }

    private void requireNewCode(String tplCode) {
        if (tplCode == null) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        if (mapper.countByCode(tplCode) > 0) {
            throw new BusinessException(NotificationErrorCode.TEMPLATE_DUPLICATED);
        }
    }

    private CamelHashMap lockForUpdate(Long tplId, LocalDateTime version) {
        CamelHashMap before = mapper.selectTplForUpdate(tplId)
                .orElseThrow(() -> new BusinessException(NotificationErrorCode.TEMPLATE_NOT_FOUND));
        if (version == null) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        return before;
    }

    private Long insertTemplate(CamelHashMap row, String tplCode) {
        row.set("tplCode", tplCode);
        try {
            mapper.insertTpl(row);
        } catch (DuplicateKeyException e) { // 동시 등록으로 UNIQUE 위반
            throw new BusinessException(NotificationErrorCode.TEMPLATE_DUPLICATED);
        }
        return row.getLong("tplId");
    }

    private Long updateTemplate(Long tplId, CamelHashMap row, LocalDateTime version) {
        if (mapper.updateTpl(tplId, row, version) == 0) { // version(updated_at) 불일치 → 다른 사용자가 먼저 수정
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        return tplId;
    }

    /** before 가 null 이면 신규 등록 이력. */
    private void recordTemplateChange(Long id, CamelHashMap before, Map<String, ChannelItem> body, NotifTplRequests.TplSave req) {
        boolean creating = before == null;
        historyRecorder.recordMasterChange(HistoryRecorder.TARGET_NOTIF_TPL,
                creating ? req.tplCode() : before.getString("tplCode"), StringUtils.truncate(req.tplNm(), CUT), id,
                creating ? HistoryRecorder.MASTER_CREATE : HistoryRecorder.MASTER_UPDATE,
                creating ? null : summary(before.getString("urgentYn"), readBody(before)),
                summary(req.urgentYn(), body), req.changeReason());
    }

    /**
     * 메소드명 : changeUse
     * 하는 일  : 사용중지(N)·사용재개(Y)를 한다. 중지는 사유 필수이며 긴급 템플릿이거나 대기 중 발송이 있으면 막는다.
     * @param req 전환 요청
     * @return 전환 결과
     * @throws BusinessException NTF_001, NTF_011, NTF_015, COM_409
     * <pre>
     *  [사용처] NotifTplAdminController.changeUse
     * </pre>
     */
    @Transactional
    public NotifTplResponses.UseResult changeUse(NotifTplRequests.UseChange req) {
        String actor = administratorChecker.requireAdministrator();
        CamelHashMap cur = mapper.selectTplForUpdate(req.tplId()).orElseThrow(() -> new BusinessException(NotificationErrorCode.TEMPLATE_NOT_FOUND));
        if (!req.version().equals(cur.getLocalDateTime("updatedAt"))) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        if (NO.equals(req.useYn())) {
            if (req.changeReason() == null || req.changeReason().isBlank()) {
                throw new BusinessException(NotificationErrorCode.REASON_REQUIRED);
            }
            if (YES.equals(cur.getString("urgentYn")) || longOf(usage(req.tplId()), "pendingCnt") > 0) { // 긴급 보안·대기 발송 보호
                throw new BusinessException(NotificationErrorCode.TEMPLATE_STOP_BLOCKED);
            }
        }
        if (mapper.updateTplUse(req.tplId(), req.useYn(), req.version(), actor) == 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        historyRecorder.recordMasterChange(HistoryRecorder.TARGET_NOTIF_TPL, cur.getString("tplCode"), StringUtils.truncate(cur.getString("tplNm"), CUT), req.tplId(),
                ACTION_USE, "use=" + cur.getString("useYn"), "use=" + req.useYn(), req.changeReason());
        CamelHashMap saved = mapper.selectTplDetail(req.tplId()).orElseThrow(() -> new BusinessException(NotificationErrorCode.TEMPLATE_NOT_FOUND));
        return new NotifTplResponses.UseResult(req.tplId(), req.useYn(), saved.getLocalDateTime("updatedAt"));
    }

    // ================================================================== ③ 미리보기·테스트 발송

    /**
     * 메소드명 : preview
     * 하는 일  : 편집 중인 문구(저장 전)를 서버 렌더러로 치환해 채널별 결과를 돌려준다. 저장하지 않는다.
     * @param req 미리보기 요청
     * @return 채널별 치환 결과와 경고
     * @throws BusinessException NTF_003, NTF_006~010
     * <pre>
     *  [사용처] NotifTplAdminController.preview
     * </pre>
     */
    public NotifTplResponses.PreviewResult preview(NotifTplRequests.Preview req) {
        administratorChecker.requireAdministrator();
        Map<String, ChannelItem> body = renderer.normalize(req.channelBody());
        renderer.validate(req.notifTypeCode(), body);
        return renderer.render(req.notifTypeCode(), body, req.sampleVars(), false);
    }

    /**
     * 메소드명 : getTestTargets
     * 하는 일  : 로그인한 본인의 채널별 수신처(마스킹)와 남은 테스트 횟수를 돌려준다.
     * @return 채널 목록과 남은 횟수
     * @throws BusinessException COM_403
     * <pre>
     *  [사용처] NotifTplAdminController.getTestTargets
     * </pre>
     */
    public NotifTplResponses.TestTargets getTestTargets() {
        String loginId = administratorChecker.requireAdministrator();
        CamelHashMap me = mapper.selectMe(loginId).orElseGet(CamelHashMap::new);
        Map<String, String> cfg = configService.values();
        List<NotifTplResponses.TargetChannel> channels = new ArrayList<>();
        channels.add(new NotifTplResponses.TargetChannel(NotifTplCatalog.WEB, "내 알림함", configService.channelOn(cfg, NotifTplCatalog.WEB)));
        String email = me.getString("email");
        channels.add(new NotifTplResponses.TargetChannel(NotifTplCatalog.MAIL, email == null ? null : MaskingUtils.maskEmail(email),
                email != null && configService.channelOn(cfg, NotifTplCatalog.MAIL)));
        String mobile = me.getString("mobileNo");
        channels.add(new NotifTplResponses.TargetChannel(NotifTplCatalog.SMS, mobile == null ? null : MaskingUtils.maskPhone(mobile),
                mobile != null && configService.channelOn(cfg, NotifTplCatalog.SMS)));
        channels.add(new NotifTplResponses.TargetChannel(NotifTplCatalog.PUSH, null, false)); // 푸시 토큰 저장소 없음
        return new NotifTplResponses.TestTargets(channels, remain(loginId, cfg, true), remain(loginId, cfg, false));
    }

    /**
     * 메소드명 : testSend
     * 하는 일  : 편집 중인 문구를 로그인한 본인에게만 테스트 발송으로 접수한다. 수신처는 서버가 조회하고 요청에서는 받지 않는다.
     * @param req 테스트 발송 요청
     * @return 접수 결과(채널별 상태, 남은 횟수)
     * @throws BusinessException NTF_014(수신자 항목 포함), NTF_013(한도), NTF_012(수신처 없음), NTF_003, NTF_006~010
     * <pre>
     *  [사용처] NotifTplAdminController.testSend
     *  [3 단계] 핵심 로직: 1) 위조 항목 거부 2) 검증·한도 3) 본인 수신처 4) 렌더링 5) 발송 이력(tb_ntcn_his, category TEST) 기록
     *  [주의] 실제 메일·문자 중계는 발송 배치(대기 건 처리)가 맡는다. 여기서는 접수(PENDING)와 알림함 등록만 한다.
     * </pre>
     */
    @Transactional
    public NotifTplResponses.TestResult testSend(NotifTplRequests.TestSend req) {
        String loginId = administratorChecker.requireAdministrator();
        if (!req.getExtraKeys().isEmpty()) { // user_id, addr, to 등 알 수 없는 항목은 수신자 지정 시도로 보고 거부
            throw new BusinessException(NotificationErrorCode.TEST_TARGET_FORBIDDEN);
        }
        Map<String, ChannelItem> body = renderer.normalize(req.getChannelBody());
        renderer.validate(req.getNotifTypeCode(), body);
        Map<String, String> cfg = configService.values();
        requireTestQuota(loginId, cfg);
        // 테스트 발송은 항상 본인에게만 보낸다
        CamelHashMap me = mapper.selectMe(loginId).orElseThrow(() -> new BusinessException(NotificationErrorCode.TEST_NO_ADDRESS));
        NotifTplResponses.PreviewResult rendered = renderer.render(req.getNotifTypeCode(), body, req.getSampleVars(), true);
        Long tplId = req.getTplId() != null && mapper.selectTplDetail(req.getTplId()).isPresent() ? req.getTplId() : null;
        String requestId = "TEST-" + UUID.randomUUID();

        List<NotifTplResponses.TestChannelResult> results = new ArrayList<>();
        for (String ch : req.getChannels()) {
            String addr = addressOf(ch, me, loginId);
            NotifTplResponses.Rendered message = rendered.channels().get(ch);
            if (addr == null || message == null || !configService.channelOn(cfg, ch)) { // 수신처 없음·꺼진 채널·사용 안 하는 채널은 보내지 않는다
                continue;
            }
            results.add(recordSend(ch, addr, message, tplId, me.getLong("userId"), requestId, loginId));
        }
        if (results.isEmpty()) {
            throw new BusinessException(NotificationErrorCode.TEST_NO_ADDRESS);
        }
        recordTestHistory(tplId, results);
        return new NotifTplResponses.TestResult(requestId, results, remain(loginId, cfg, true), remain(loginId, cfg, false));
    }

    /** 테스트 발송 한도(remain 의 두 기준)를 모두 만족해야 한다. */
    private void requireTestQuota(String loginId, Map<String, String> cfg) {
        if (remain(loginId, cfg, true) <= 0 || remain(loginId, cfg, false) <= 0) {
            throw new BusinessException(NotificationErrorCode.TEST_LIMIT);
        }
    }

    /** 채널 1건을 발송 이력에 남긴다. 웹 알림은 바로 성공, 나머지는 발송 대기. */
    private NotifTplResponses.TestChannelResult recordSend(String ch, String addr, NotifTplResponses.Rendered message,
            Long tplId, Long receiverId, String requestId, String loginId) {
        String status = NotifTplCatalog.WEB.equals(ch) ? "SUCCESS" : "PENDING";
        mapper.insertHis(new CamelHashMap().set("tplId", tplId).set("receiverId", receiverId).set("addr", addr)
                .set("sendTypeCode", NotifTplCatalog.SEND_TYPE.get(ch)).set("statusCode", status)
                .set("subject", cutTo(message.title(), SUBJECT_MAX)).set("content", message.body()).set("requestId", requestId)
                .set("linkPath", null).set("actor", loginId));
        return new NotifTplResponses.TestChannelResult(ch, status, maskedOf(ch, addr));
    }

    /** 저장된 템플릿으로 보낸 경우에만 변경 이력을 남긴다. */
    private void recordTestHistory(Long tplId, List<NotifTplResponses.TestChannelResult> results) {
        if (tplId == null) {
            return;
        }
        historyRecorder.recordMasterChange(HistoryRecorder.TARGET_NOTIF_TPL, String.valueOf(tplId), null, tplId, ACTION_TEST, null,
                "channels=" + results.stream().map(NotifTplResponses.TestChannelResult::channel).toList(), null);
    }

    // ================================================================== 내부 도우미

    private static String channelOf(NotifTplRequests.TplSearch c) {
        return c.getChannelCode() == null || ALL.equals(c.getChannelCode()) ? null : c.getChannelCode();
    }

    /** 저장 JSON 은 항상 use_yn 이 첫 항목(@JsonPropertyOrder)이라 이 형태로 채널 사용 여부를 찾는다 */
    private static String likeOf(String ch) {
        return ch == null ? null : "%\"" + ch + "\":{\"use_yn\":\"Y\"%";
    }

    /** 남은 횟수: perMinute=true 면 1분 한도, false 면 오늘 한도 */
    private long remain(String loginId, Map<String, String> cfg, boolean perMinute) {
        LocalDateTime since = perMinute ? DateTimeUtils.now().minusMinutes(1) : DateTimeUtils.startOfDay(DateTimeUtils.today());
        int limit = perMinute ? configService.testLimitMin(cfg) : configService.testLimitDay(cfg);
        return Math.max(0, limit - mapper.countTestSend(loginId, since));
    }

    private static String addressOf(String ch, CamelHashMap me, String loginId) {
        return switch (ch) {
            case NotifTplCatalog.WEB -> loginId; // 알림함은 본인 계정에 쌓는다
            case NotifTplCatalog.MAIL -> me.getString("email");
            case NotifTplCatalog.SMS -> me.getString("mobileNo");
            default -> null;
        };
    }

    private static String maskedOf(String ch, String addr) {
        return switch (ch) {
            case NotifTplCatalog.MAIL -> MaskingUtils.maskEmail(addr);
            case NotifTplCatalog.SMS -> MaskingUtils.maskPhone(addr);
            default -> null;
        };
    }

    private CamelHashMap usage(Long tplId) {
        return mapper.selectTplUsage(tplId, DateTimeUtils.now().minusDays(USAGE_DAYS)).orElseGet(CamelHashMap::new);
    }

    /** 저장 값 조립: 채널 JSON 과 첫 사용 채널(WEB→MAIL→SMS)의 값을 기존 단일 채널 컬럼용으로 채운다 */
    private CamelHashMap toRowValues(NotifTplRequests.TplSave req, Map<String, ChannelItem> body, String actor) {
        String primary = NotifTplCatalog.CHANNELS.stream().filter(c -> YES.equals(body.get(c).useYn())).findFirst().orElseThrow();
        ChannelItem p = body.get(primary);
        ChannelItem web = body.get(NotifTplCatalog.WEB);
        return new CamelHashMap().set("tplNm", req.tplNm().strip()).set("notifTypeCode", req.notifTypeCode()).set("urgentYn", req.urgentYn())
                .set("sendTypeCode", NotifTplCatalog.SEND_TYPE.get(primary)).set("subject", cutTo(p.title(), SUBJECT_MAX)).set("content", p.body())
                .set("linkUrl", YES.equals(web.useYn()) ? cutTo(web.linkUrl(), LINK_MAX) : null)
                .set("channelBodyJson", JsonUtils.toJson(body)).set("actor", actor);
    }

    /** 저장된 채널 문구를 읽는다. JSON 이 없는(기존) 행은 단일 채널 컬럼에서 만들어 준다 */
    private static Map<String, ChannelItem> readBody(CamelHashMap d) {
        String json = d.getString("channelBodyJson");
        Map<String, ChannelItem> saved = json == null || json.isBlank() ? Map.of() : JsonUtils.fromJson(json, BODY_TYPE);
        String legacyCh = legacyChannel(d.getString("sendTypeCode"));
        Map<String, ChannelItem> out = new LinkedHashMap<>();
        for (String ch : NotifTplCatalog.CHANNELS) {
            ChannelItem item = saved.get(ch);
            if (item == null) {
                item = saved.isEmpty() && ch.equals(legacyCh) ? legacyItem(ch, d) : new ChannelItem(NO, null, null, null, null, null, null, null);
            }
            out.put(ch, item);
        }
        return out;
    }

    private static String legacyChannel(String sendType) {
        return NotifTplCatalog.SEND_TYPE.entrySet().stream().filter(e -> e.getValue().equals(sendType)).map(Map.Entry::getKey).findFirst().orElse(null);
    }

    private static ChannelItem legacyItem(String ch, CamelHashMap d) {
        String title = d.getString("subjectTmpl");
        String text = d.getString("tmplCntnt");
        return switch (ch) {
            case NotifTplCatalog.WEB -> new ChannelItem(YES, title, text, d.getString("linkUrlPat"), null, null, null, null);
            case NotifTplCatalog.MAIL -> new ChannelItem(YES, title, text, null, "TEXT", null, null, null);
            default -> new ChannelItem(YES, null, text, null, null, "SMS_ONLY", null, null);
        };
    }

    private static NotifTplResponses.TplRow toRow(CamelHashMap r) {
        Map<String, ChannelItem> body = readBody(r);
        List<String> on = NotifTplCatalog.CHANNELS.stream().filter(c -> YES.equals(body.get(c).useYn())).toList();
        String type = r.getString("notifTypeCode");
        return new NotifTplResponses.TplRow(r.getLong("tplId"), r.getString("tplCode"), r.getString("tplNm"), type,
                type == null ? null : NotifTplCatalog.TYPES.get(type), r.getString("urgentYn"), r.getString("useYn"), on, r.getString("updatedByNm"),
                r.getLocalDateTime("updatedAt"));
    }

    /** 이력용 요약: 사용 채널, 긴급 여부, 채널 JSON 해시(본문 전체는 500자 컬럼에 들어가지 않아 해시로 변경 여부만 남긴다) */
    private static String summary(String urgentYn, Map<String, ChannelItem> body) {
        List<String> on = NotifTplCatalog.CHANNELS.stream().filter(c -> YES.equals(body.get(c).useYn())).toList();
        String hash = HashUtils.sha256Hex(JsonUtils.toJson(body));
        return "ch=" + String.join(",", on) + ", urgent=" + urgentYn + ", sha=" + hash.substring(0, 12);
    }

    private static String safe(String s) {
        return s != null && !s.isEmpty() && "=+-@".indexOf(s.charAt(0)) >= 0 ? "'" + s : s;
    }

    private static long longOf(CamelHashMap m, String key) {
        Long v = m.getLong(key);
        return v == null ? 0L : v;
    }

    private static String cutTo(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max);
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 템플릿 조회·저장·사용 전환·미리보기·테스트 발송·이력·엑셀. 모든 진입점에서 관리자 확인(AdministratorChecker)을 한다.
 * - 데이터 흐름: 요청 → normalize/validate(NotifRenderService) → 행 잠금·version(updated_at) 비교 → tb_ntcn_tmpl 저장(JSON + 대표 채널 컬럼) → tb_master_change_his.
 * - 개선점: TODO:[개선안] 역할 세분화(OPS/AUDITOR), 변경 전후 본문 보관(이력 컬럼 500자 한계), 실발송 연동·캐시 무효화는 추후.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 하위 호환 저장: 새 JSON 컬럼과 기존 컬럼을 함께 채워 기존 발송 로직을 고치지 않고 새 기능을 얹는다.
 * 2) 수신자 고정: 테스트 발송은 요청에서 받는 사람을 받지 않고 서버가 로그인 사용자로 정해 오남용을 막는다.
 * ============================================================================
 */
