package com.ruda.wcp.module.auth.service;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.SecureRandomUtils;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.auth.AuthErrorCode;
import com.ruda.wcp.module.auth.dto.response.AuthProfile;
import com.ruda.wcp.module.auth.dto.response.AuthMenuItem;
import com.ruda.wcp.module.auth.mapper.AuthMapper;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.auth.service.AuthService
 * 프로그램 목적: DB 계정 상태와 BCrypt 비밀번호를 검증한다.
 * 주요 기능 : 로그인 검증, 현재 사용자 조회
 * 코딩 순서 : 사용자 조회 → 해시 검증 → 상태 확인 → 안전한 프로필 반환
 * 변경이력 : 2026.11.12 WCPS 최초작성
 * ============================================================================
 */
@Service // 인증 업무 로직 등록
@Transactional(readOnly = true) // 로그인 검증은 DB를 수정하지 않는다
public class AuthService {
    private final AuthMapper mapper;
    private final PasswordEncoder encoder;
    private final String dummyHash;
    private final com.ruda.wcp.global.audit.LogRecorder logRecorder;

    /**
     * 메소드명 : AuthService
     * 하는 일  : 인증 서비스를 만든다. 없는 계정으로 로그인해도 비밀번호 비교 시간이 같도록 무작위 더미 해시를 미리 만들어 둔다(계정 존재 여부 추측 방지).
     * @param mapper 인증 Mapper
     * @param encoder 비밀번호 암호화·비교기
     */
    public AuthService(AuthMapper mapper, PasswordEncoder encoder, com.ruda.wcp.global.audit.LogRecorder logRecorder) {
        this.mapper = mapper;
        this.encoder = encoder;
        this.logRecorder = logRecorder;
        this.dummyHash = encoder.encode(SecureRandomUtils.urlSafeToken(32));
    }

    /**
     * 메소드명 : authenticate
     * 하는 일 : [3 단계] 자격 증명과 계정 상태를 검증한다.
     * @param loginId 로그인 ID
     * @param password 비밀번호 원문
     * @return 해시가 없는 사용자 프로필
     * @throws BusinessException 인증 실패
     * [사용처] AuthController.login
     */
    @Transactional(noRollbackFor = BusinessException.class)
    public AuthProfile authenticate(String loginId, String password) {
        return authenticateResult(loginId, password).profile();
    }

    public record AuthenticationResult(AuthProfile profile, long version) {}

    @Transactional(noRollbackFor = BusinessException.class)
    public AuthenticationResult authenticateResult(String loginId, String password) {
        return authenticateResult(loginId, password, "0.0.0.0");
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public AuthenticationResult authenticateResult(String loginId, String password, String clientIp) {
        // [1 단계] 존재하지 않는 계정도 해시를 검증해 응답 시간 차이를 줄인다.
        CamelHashMap user = mapper.findByLoginId(loginId).orElse(null);
        String hash = user == null || user.getString("passwordHash") == null ? dummyHash : user.getString("passwordHash");
        // [주의] BCrypt는 72바이트 이후 입력을 무시하므로 초과 입력은 거부한다.
        boolean validLength = password.getBytes(StandardCharsets.UTF_8).length <= 72;
        boolean matches = encoder.matches(password, hash);
        if (!validLength || !matches || !isActiveLocal(user)) {
            if (user != null && (!matches || !validLength)) mapper.loginFailure(loginId);
            logRecorder.recordLogin(user == null ? null : user.getLong("userId"), loginId, "FAIL", clientIp);
            throw new BusinessException(AuthErrorCode.INVALID_CREDENTIALS);
        }
        if (mapper.loginSuccess(loginId, user.getLong("authVersion", 0L)) != 1) throw new BusinessException(AuthErrorCode.INVALID_CREDENTIALS);
        logRecorder.recordLogin(user.getLong("userId"), loginId, "SUCCESS", clientIp);
        return new AuthenticationResult(profile(user), user.getLong("authVersion", 0L));
    }

    /**
     * 메소드명 : refresh
     * 하는 일  : Refresh 토큰 재발급 요청을 검증한다. 계정이 아직 사용 가능하고 토큰의 인증 버전이 DB 와 같아야 한다.
     *            (비밀번호 변경·잠금으로 auth_version 이 바뀌면 기존 토큰은 모두 거부된다)
     * @param loginId      Refresh 토큰의 로그인 ID
     * @param tokenVersion Refresh 토큰에 담긴 인증 버전
     * @return 프로필과 현재 인증 버전
     * @throws BusinessException 사용 불가 계정이거나 버전 불일치(COM_401)
     * [사용처] AuthController.refresh
     */
    public AuthenticationResult refresh(String loginId, long tokenVersion) {
        CamelHashMap user = mapper.findByLoginId(loginId).orElse(null);
        long version = user == null ? -1L : user.getLong("authVersion", 0L);
        if (!isActiveLocal(user) || version != tokenVersion) {
            throw new BusinessException(CommonErrorCode.UNAUTHORIZED);
        }
        return new AuthenticationResult(profile(user), version);
    }

    /**
     * 메소드명 : currentProfile
     * 하는 일 : [2 단계] 로그인 후에도 계정이 사용 가능한지 확인한다.
     * @param loginId 현재 인증 사용자 ID
     * @return 사용자 프로필
     * @throws BusinessException 사용 불가 계정
     * [사용처] AuthController.me
     */
    public AuthProfile currentProfile(String loginId) {
        CamelHashMap user = mapper.findByLoginId(loginId).orElse(null);
        if (!isActiveLocal(user)) {
            throw new BusinessException(CommonErrorCode.UNAUTHORIZED);
        }
        return profile(user);
    }

    /**
     * 메소드명 : isActiveLocal
     * 하는 일  : 로컬 계정이 로그인할 수 있는 상태인지 판단한다. 로컬 인증·활성 상태·잠금 아님·사용 중이어야 한다.
     * @param user 조회된 사용자(없으면 null)
     * @return 로그인 가능하면 true
     * <pre>
     *  [사용처] login
     * </pre>
     */
    private boolean isActiveLocal(CamelHashMap user) {
        return user != null && "LOCAL".equals(user.getString("authTypeCode"))
                && "ACTIVE".equals(user.getString("statusCode")) && YesNo.N.equals(user.getString("lockYn"))
                && YesNo.Y.equals(user.getString("useYn"))
                && (user.getLocalDate("validFrom") == null || !user.getLocalDate("validFrom").isAfter(com.ruda.wcp.global.util.DateTimeUtils.today()))
                && (user.getLocalDate("validTo") == null || !user.getLocalDate("validTo").isBefore(com.ruda.wcp.global.util.DateTimeUtils.today()))
                && (user.getLong("employeeId") == null || ("ACTIVE".equals(user.getString("employeeStatus")) && YesNo.Y.equals(user.getString("employeeUseYn"))));
    }

    /**
     * 메소드명 : profile
     * 하는 일  : 로그인한 사용자의 프로필을 만든다. 활성 권한 코드와 접근 가능한 메뉴를 조회하고, 화면 접근에 쓰는 권한 목록(대시보드 + 메뉴 코드)을 계산한다.
     * @param user 로그인한 사용자
     * @return 프로필(권한·메뉴 포함)
     * <pre>
     *  [사용처] login, getProfile
     * </pre>
     */
    private AuthProfile profile(CamelHashMap user) {
        List<String> roles = mapper.selectActiveRoleCodes(user.getString("loginId"));
        List<AuthMenuItem> menuItems = mapper.selectAccessibleMenus(user.getString("loginId")).stream()
                .map(AuthMenuItem::from)
                .toList();
        List<String> permissions = java.util.stream.Stream.concat(
                roles.isEmpty() ? java.util.stream.Stream.empty() : java.util.stream.Stream.of("DASHBOARD"),
                menuItems.stream()
                        .filter(menu -> "main".equals(menu.type()) || "PAGE".equals(menu.type()))
                        .map(AuthMenuItem::code))
                .distinct()
                .toList();
        return new AuthProfile(user.getLong("userId"), user.getString("loginId"), user.getString("userNm"), roles, permissions,
                menuItems, "/");
    }
}

/* [코드 리뷰] 조회 해시와 비밀번호를 비교하고 활성 LOCAL 계정만 승인한다.
 * 개선점: 승인된 권한 매핑과 별도의 실패 제한 정책을 향후 연동한다.
 * 핵심 개념: BCrypt는 저장 해시의 솔트를 사용해 matches로 비교한다. 트랜잭션은 일관된 DB 조회를 돕는다. */
