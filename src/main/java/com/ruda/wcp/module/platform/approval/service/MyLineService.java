package com.ruda.wcp.module.platform.approval.service;

import java.util.List;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.module.platform.approval.MyLineErrorCode;
import com.ruda.wcp.module.platform.approval.mapper.MyLineMapper;
import com.ruda.wcp.global.security.LoginUserResolver;
import lombok.RequiredArgsConstructor;

/** 본인 소유 개인 결재선을 저장하고 조회한다. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MyLineService {
    private final MyLineMapper mapper;
    private final LoginUserResolver userResolver;

    public List<CamelHashMap> list(Long formId) {
        return mapper.selectLines(userResolver.requireUserId(), formId);
    }

    public CamelHashMap detail(long id) {
        CamelHashMap line = mapper.selectLine(userResolver.requireUserId(), id);
        if (line == null) throw new BusinessException(CommonErrorCode.NOT_FOUND);
        List<CamelHashMap> items = mapper.selectItems(id);
        attachProxies(items);
        line.put("items", items);
        return line;
    }

    /** 구성원별 가장 가까운 대결(진행·예약)을 proxy 항목으로 붙인다. 없으면 null. */
    private void attachProxies(List<CamelHashMap> items) {
        if (items.isEmpty()) return;
        var proxies = new HashMap<Long, Map<String, Object>>();
        for (CamelHashMap row : mapper.selectItemProxies(items.stream().map(item -> item.getLong("userId")).toList())) {
            // 종료 시각은 미포함 경계(다음 날 00:00 KST)라 1나노초를 빼야 마지막 날짜가 된다
            proxies.putIfAbsent(row.getLong("userId"), Map.of("user_nm", row.getString("userNm"),
                    "from_date", seoulDate(row.getLocalDateTime("startAt")),
                    "to_date", seoulDate(row.getLocalDateTime("endAt").minusNanos(1))));
        }
        items.forEach(item -> item.put("proxy", proxies.get(item.getLong("userId"))));
    }

    private static LocalDate seoulDate(LocalDateTime utc) {
        return utc.atOffset(ZoneOffset.UTC).atZoneSameInstant(DateTimeUtils.ZONE_SEOUL).toLocalDate();
    }

    /** 결재선 템플릿 저장(id 가 null 이면 등록). 검증 → 본문 저장 → 기본값 정리 → 구성원 교체 순서. */
    @Transactional
    public CamelHashMap save(Long id, Long version, String name, Long formId, String defaultYn,
            List<Item> items) {
        requireValidInput(name, defaultYn, items);
        long owner = userResolver.requireUserId();
        mapper.lockOwner(owner);
        validateMembers(owner, items);
        requireActiveForm(formId);

        String login = userResolver.loginId();
        Long lineId = writeLine(owner, id, version, name.trim(), formId, defaultYn, login);
        if ("Y".equals(defaultYn)) {
            mapper.clearDefault(owner, lineId, formId, login); // 기본 결재선은 하나만
        }
        replaceItems(lineId, items, login);
        return mapper.selectLine(owner, lineId);
    }

    private void requireValidInput(String name, String defaultYn, List<Item> items) {
        if (name == null || name.isBlank() || name.length() > 50 || items == null || items.isEmpty()
                || !List.of("Y", "N").contains(defaultYn)) {
            throw fail(MyLineErrorCode.INVALID_INPUT);
        }
    }

    private void requireActiveForm(Long formId) {
        if (formId != null && mapper.countActiveForm(formId) == 0) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT, "사용 가능한 결재 양식을 선택해 주세요.");
        }
    }

    /** 템플릿 본문을 등록·수정하고 ID 를 돌려준다. 이름 중복, 20개 초과, version 불일치는 예외. */
    private Long writeLine(long owner, Long id, Long version, String name, Long formId, String defaultYn, String login) {
        Long lineId = id;
        int changed;
        try {
            if (id == null) {
                if (mapper.selectLines(owner, null).size() >= 20) {
                    throw fail(MyLineErrorCode.LIMIT_EXCEEDED);
                }
                changed = mapper.insertLine(owner, name, formId, defaultYn, login);
                lineId = mapper.selectLastId();
            } else {
                changed = mapper.updateLine(owner, id, version == null ? -1 : version, name, formId, defaultYn, login);
            }
        } catch (DuplicateKeyException error) {
            throw fail(MyLineErrorCode.DUPLICATE_NAME);
        }
        if (changed != 1) {
            throw fail(MyLineErrorCode.VERSION_CONFLICT);
        }
        return lineId;
    }

    /** 저장된 문서 결재선과 별개이며, 템플릿의 구성원만 같은 트랜잭션에서 교체한다. 참조(CC)는 901번부터 매긴다. */
    private void replaceItems(Long lineId, List<Item> items, String login) {
        mapper.deleteItems(lineId);
        int step = 1;
        int reference = 901;
        for (Item item : items) {
            mapper.insertItem(lineId, "CC".equals(item.type()) ? reference++ : step++, item.type(), item.userId(), login);
        }
    }

    @Transactional
    public void delete(long id, long version) {
        long owner = userResolver.requireUserId();
        mapper.lockOwner(owner);
        if (mapper.softDelete(owner, id, version, userResolver.loginId()) != 1)
            throw fail(MyLineErrorCode.VERSION_CONFLICT);
    }

    @Transactional
    public int reorder(List<OrderItem> items) {
        long owner = userResolver.requireUserId();
        mapper.lockOwner(owner);
        var requested = new HashSet<Long>();
        for (OrderItem item : items) requested.add(item.id());
        var saved = mapper.selectLines(owner, null).stream().map(row -> row.getLong("id")).toList();
        if (requested.size() != items.size() || !requested.equals(new HashSet<>(saved))) {
            throw fail(MyLineErrorCode.VERSION_CONFLICT);
        }
        for (int index = 0; index < items.size(); index++) {
            OrderItem item = items.get(index);
            if (mapper.updateOrder(owner, item.id(), item.version(), index + 1, userResolver.loginId()) != 1)
                throw fail(MyLineErrorCode.VERSION_CONFLICT);
        }
        return items.size();
    }

    private void validateMembers(long owner, List<Item> items) {
        var members = new HashSet<Long>();
        int steps = 0;
        int references = 0;
        for (Item item : items) {
            if (!List.of("APPR", "AGREE", "CC").contains(item.type()) || owner == item.userId()
                    || !members.add(item.userId()) || mapper.countActiveUser(item.userId()) == 0) {
                throw fail(MyLineErrorCode.INVALID_MEMBER);
            }
            if ("CC".equals(item.type())) references++;
            else steps++;
        }
        if (steps < 1 || steps > 10 || references > 30) {
            throw fail(MyLineErrorCode.INVALID_MEMBER);
        }
    }

    private static BusinessException fail(MyLineErrorCode error) {
        return new BusinessException(error, error.getMessage());
    }

    public record Item(long userId, String type) { }
    public record OrderItem(long id, long version) { }
}
