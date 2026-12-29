package com.ruda.wcp.global.code;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.code.CodeKeys
 * 프로그램 목적: 공통코드(tb_cmmn_code_grp / tb_cmmn_code)의 코드그룹·코드값 '키'를 한 곳에 모은 상수 모음.
 *               분기 로직(예: 결재 상태가 PROGRESS 일 때만 승인 가능)이 가리킬 값을 코드 문자열로 흩어 쓰지 않게 한다.
 *  - 업무 설명: 값·이름·정렬·사용 여부·검증의 원본은 코드표(DB)다. 이 상수는 Java 가 코드표의 어느 행을 가리키는지만 나타낸다.
 *               코드표에 값을 추가·변경하면 이 파일과 CodeKeyChecker 점검 결과도 함께 맞춘다.
 * -----------------------------------------------------------------------
 *  - 책임      : 코드그룹 코드(GROUP)와 분기용 코드값 키의 단일 원본
 *  - 허용 의존 : 없음 (순수 상수)
 *  - 변경 영향 : 코드표 CHANGESQL 의 해당 그룹 / CodeKeyChecker 기동 점검 / 이 키를 쓰는 모든 Service
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 그룹별 중첩 클래스(GROUP + 값 키)  2) CodeProvider·@CommonCode 호출 시 그룹 코드 지정
 * 코딩 순서 : ① 코드표 CHANGESQL 에 그룹·값 등록 → ② 여기에 키 추가 → ③ 업무 코드에서 CodeKeys.그룹.값 사용
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.25  WCPS    최초작성 (코드그룹 81개: 신규 79 + 기존 USER_STATUS·MSG_TYPE_CODE 재사용)
 * ============================================================================
 * [주의] 새 코드값은 이 파일에 문자열로 직접 쓰지 말고 코드표에 먼저 등록한다. 코드표에 없는 키는 기동 시 CodeKeyChecker 가 ERROR 로그로 알린다.
 */
public final class CodeKeys {

    /** 부서 출처 (tb_dept.source_code) */
    public static final class DeptSource {
        public static final String GROUP = "DEPT_SOURCE";
        public static final String HR = "HR"; // 인사 연동
        public static final String LOCAL = "LOCAL"; // 자체 등록
        private DeptSource() {
        }
    }

    /** 부서 유형 (tb_dept.dept_type_code) */
    public static final class DeptType {
        public static final String GROUP = "DEPT_TYPE";
        public static final String HQ = "HQ"; // 본부
        public static final String DIVISION = "DIVISION"; // 부문
        public static final String TEAM = "TEAM"; // 팀
        public static final String PART = "PART"; // 파트
        public static final String TF = "TF"; // TF
        private DeptType() {
        }
    }

    /** 재직 상태 (tb_employee.status_code) */
    public static final class EmpStatus {
        public static final String GROUP = "EMP_STATUS";
        public static final String ACTIVE = "ACTIVE"; // 재직
        public static final String ON_LEAVE = "ON_LEAVE"; // 휴직
        public static final String RETIRED = "RETIRED"; // 퇴직
        private EmpStatus() {
        }
    }

    /** 권한그룹 유형 (tb_author_grp.role_type_code) */
    public static final class RoleType {
        public static final String GROUP = "ROLE_TYPE";
        public static final String SYS = "SYS"; // 시스템
        public static final String BIZ = "BIZ"; // 업무
        private RoleType() {
        }
    }

    /** 프로그램 유형 (tb_prog.prog_type_cd) */
    public static final class ProgType {
        public static final String GROUP = "PROG_TYPE";
        public static final String SCR = "SCR"; // 화면
        public static final String API = "API"; // API
        public static final String BAT = "BAT"; // 배치
        private ProgType() {
        }
    }

    /** 프로그램 업무 구분 (tb_prog.biz_cd) */
    public static final class ProgBiz {
        public static final String GROUP = "PROG_BIZ";
        public static final String FIN = "FIN"; // 재무
        public static final String SALE = "SALE"; // 영업
        public static final String PUR = "PUR"; // 구매
        public static final String LOGI = "LOGI"; // 물류
        public static final String CS = "CS"; // 고객지원
        public static final String HR = "HR"; // 인사
        public static final String SYS = "SYS"; // 시스템
        private ProgBiz() {
        }
    }

    /** 행위 권한 (tb_prog_api_map.action_cd) */
    public static final class ActionType {
        public static final String GROUP = "ACTION_TYPE";
        public static final String READ = "READ"; // 조회
        public static final String CREATE = "CREATE"; // 등록
        public static final String UPDATE = "UPDATE"; // 수정
        public static final String DELETE = "DELETE"; // 삭제
        public static final String EXCEL = "EXCEL"; // 엑셀
        private ActionType() {
        }
    }

    /** HTTP 메서드 (tb_prog_api_map.http_method) */
    public static final class HttpMethod {
        public static final String GROUP = "HTTP_METHOD";
        public static final String GET = "GET"; // GET
        public static final String POST = "POST"; // POST
        public static final String PUT = "PUT"; // PUT
        public static final String PATCH = "PATCH"; // PATCH
        public static final String DELETE = "DELETE"; // DELETE
        private HttpMethod() {
        }
    }

    /** 직급·직책 기준 적용 상태 (tb_uom_position_standard.apply_status_code) */
    public static final class PosiApplyStatus {
        public static final String GROUP = "POSI_APPLY_STATUS";
        public static final String DRAFT = "DRAFT"; // 초안
        public static final String PLANNED = "PLANNED"; // 적용 예정
        public static final String ACTIVE = "ACTIVE"; // 적용 중
        public static final String ENDED = "ENDED"; // 종료
        private PosiApplyStatus() {
        }
    }

    /** 기준정보 이력 작업 (tb_uom_position_standard_his.action_code) */
    public static final class PosiStdAction {
        public static final String GROUP = "POSI_STD_ACTION";
        public static final String CREATE = "CREATE"; // 등록
        public static final String UPDATE = "UPDATE"; // 수정
        public static final String DELETE = "DELETE"; // 삭제
        public static final String USE = "USE"; // 사용 변경
        public static final String ORDER = "ORDER"; // 순서 변경
        public static final String DRAFT = "DRAFT"; // 초안 저장
        private PosiStdAction() {
        }
    }

    /** 시스템 로그 분류 (tb_sys_log.log_cat_cd) */
    public static final class LogCategory {
        public static final String GROUP = "LOG_CATEGORY";
        public static final String ACCESS = "ACCESS"; // 접속
        public static final String PII = "PII"; // 개인정보 접근
        public static final String ERR = "ERR"; // 요청·오류
        public static final String AUDIT = "AUDIT"; // 조치 이력
        public static final String DEV_TRACE = "DEV_TRACE"; // 개발 추적
        private LogCategory() {
        }
    }

    /** 시스템 로그 유형 (tb_sys_log.log_type_code) */
    public static final class LogType {
        public static final String GROUP = "LOG_TYPE";
        public static final String START = "START"; // 요청 시작
        public static final String END = "END"; // 요청 종료
        public static final String ERROR = "ERROR"; // 오류
        public static final String LOGIN = "LOGIN"; // 로그인
        public static final String LOGOUT = "LOGOUT"; // 로그아웃
        public static final String VIEW = "VIEW"; // 조회
        public static final String EXPORT = "EXPORT"; // 내려받기
        public static final String PRINT = "PRINT"; // 출력
        public static final String UPDATE = "UPDATE"; // 수정
        public static final String ACTION = "ACTION"; // 조치
        private LogType() {
        }
    }

    /** 인증 유형 (tb_user.auth_type_code) */
    public static final class AuthType {
        public static final String GROUP = "AUTH_TYPE";
        public static final String LOCAL = "LOCAL"; // 로컬 인증
        public static final String SSO = "SSO"; // SSO 인증
        private AuthType() {
        }
    }

    /** 발송 채널 (tb_ntcn_tmpl/tb_ntcn_his.send_type_code) */
    public static final class SendType {
        public static final String GROUP = "SEND_TYPE";
        public static final String SMS = "SMS"; // SMS
        public static final String EMAIL = "EMAIL"; // 이메일
        public static final String PUSH = "PUSH"; // 푸시
        private SendType() {
        }
    }

    /** 로그 처리 결과 (tb_sys_log.result_code) */
    public static final class LogResult {
        public static final String GROUP = "LOG_RESULT";
        public static final String SUCCESS = "SUCCESS"; // 성공
        public static final String FAIL = "FAIL"; // 실패
        private LogResult() {
        }
    }

    /** 로그 조치 상태 (tb_sys_log.process_status_code) */
    public static final class LogProcessStatus {
        public static final String GROUP = "LOG_PROCESS_STATUS";
        public static final String OPEN = "OPEN"; // 미처리
        public static final String IN_PROGRESS = "IN_PROGRESS"; // 처리 중
        public static final String CLOSED = "CLOSED"; // 완료
        public static final String IGNORED = "IGNORED"; // 무시
        private LogProcessStatus() {
        }
    }

    /** 일정 구분 (tb_personal_schedule.kind) */
    public static final class ScheduleKind {
        public static final String GROUP = "SCHEDULE_KIND";
        public static final String EVENT = "EVENT"; // 일정
        public static final String TODO = "TODO"; // 할 일
        private ScheduleKind() {
        }
    }

    /** 결재 유형 (tb_aprv_doc.aprv_type_code) */
    public static final class AprvType {
        public static final String GROUP = "APRV_TYPE";
        public static final String AUTH = "AUTH"; // 권한 신청
        public static final String WORK = "WORK"; // 업무
        public static final String ETC = "ETC"; // 기타
        private AprvType() {
        }
    }

    /** 결재 문서 상태 (tb_aprv_doc.status_code) */
    public static final class AprvDocStatus {
        public static final String GROUP = "APRV_DOC_STATUS";
        public static final String DRAFT = "DRAFT"; // 임시저장
        public static final String PROGRESS = "PROGRESS"; // 진행
        public static final String APPROVED = "APPROVED"; // 승인
        public static final String REJECTED = "REJECTED"; // 반려
        public static final String CANCEL = "CANCEL"; // 회수
        private AprvDocStatus() {
        }
    }

    /** 결재선 처리 상태 (tb_aprv_line.appr_stat_code) */
    public static final class AprvLineStatus {
        public static final String GROUP = "APRV_LINE_STATUS";
        public static final String READY = "READY"; // 대기 전
        public static final String WAIT = "WAIT"; // 대기
        public static final String APPR = "APPR"; // 승인
        public static final String REJ = "REJ"; // 반려
        public static final String SKIP = "SKIP"; // 건너뜀
        private AprvLineStatus() {
        }
    }

    /** 결재선 유형 (tb_aprv_line.appr_type_code) */
    public static final class AprvLineType {
        public static final String GROUP = "APRV_LINE_TYPE";
        public static final String DRAFT = "DRAFT"; // 기안
        public static final String REVIEW = "REVIEW"; // 검토
        public static final String AGREE = "AGREE"; // 합의
        public static final String APPR = "APPR"; // 결재
        public static final String CC = "CC"; // 참조
        private AprvLineType() {
        }
    }

    /** 결재 결과 (tb_aprv_line.decision_code) */
    public static final class AprvDecision {
        public static final String GROUP = "APRV_DECISION";
        public static final String APPROVE = "APPROVE"; // 승인
        public static final String REJECT = "REJECT"; // 반려
        public static final String SUPPLEMENT = "SUPPLEMENT"; // 보완요청
        private AprvDecision() {
        }
    }

    /** 신청 처리 상태 (tb_user_leave/tb_leave_request.status_code) */
    public static final class ReqStatus {
        public static final String GROUP = "REQ_STATUS";
        public static final String REQUESTED = "REQUESTED"; // 신청
        public static final String APPROVED = "APPROVED"; // 승인
        public static final String REJECTED = "REJECTED"; // 반려
        public static final String CANCELED = "CANCELED"; // 취소
        private ReqStatus() {
        }
    }

    /** 인사 신청 구분 (tb_user_leave.leave_type_code) */
    public static final class UserLeaveType {
        public static final String GROUP = "USER_LEAVE_TYPE";
        public static final String LEAVE = "LEAVE"; // 휴직
        public static final String RETURN = "RETURN"; // 복직
        public static final String RESIGN = "RESIGN"; // 퇴사
        private UserLeaveType() {
        }
    }

    /** 발령 유형 (tb_user_transfer.transfer_type_code) */
    public static final class UserTransferType {
        public static final String GROUP = "USER_TRANSFER_TYPE";
        public static final String TRANSFER = "TRANSFER"; // 전보
        public static final String CONCURRENT = "CONCURRENT"; // 겸직
        public static final String DISPATCH = "DISPATCH"; // 파견
        private UserTransferType() {
        }
    }

    /** 발령 상태 (tb_user_transfer.transfer_status_code) */
    public static final class UserTransferStatus {
        public static final String GROUP = "USER_TRANSFER_STATUS";
        public static final String PLANNED = "PLANNED"; // 예정
        public static final String DONE = "DONE"; // 완료
        private UserTransferStatus() {
        }
    }

    /** 근태 상태 (tb_attendance.status_code) */
    public static final class AttendStatus {
        public static final String GROUP = "ATTEND_STATUS";
        public static final String NORMAL = "NORMAL"; // 정상
        public static final String LATE = "LATE"; // 지각
        public static final String EARLY_LEAVE = "EARLY_LEAVE"; // 조퇴
        public static final String OVERTIME = "OVERTIME"; // 연장
        public static final String OUTSIDE = "OUTSIDE"; // 외근
        private AttendStatus() {
        }
    }

    /** 휴가·근무 신청 구분 (tb_leave_request.rec_type_code) */
    public static final class LeaveRecType {
        public static final String GROUP = "LEAVE_REC_TYPE";
        public static final String LEAVE = "LEAVE"; // 휴가
        public static final String OVERTIME = "OVERTIME"; // 연장근로
        public static final String OUTSIDE = "OUTSIDE"; // 외근
        private LeaveRecType() {
        }
    }

    /** 휴가·근무 세부 유형 (tb_leave_request.leave_type_code) */
    public static final class LeaveDetailType {
        public static final String GROUP = "LEAVE_DETAIL_TYPE";
        public static final String ANNUAL = "ANNUAL"; // 연차
        public static final String HALF_AM = "HALF_AM"; // 오전 반차
        public static final String HALF_PM = "HALF_PM"; // 오후 반차
        public static final String OT_WEEK = "OT_WEEK"; // 평일 연장
        public static final String OT_HOLI = "OT_HOLI"; // 휴일 연장
        public static final String OUT_DAY = "OUT_DAY"; // 외근
        private LeaveDetailType() {
        }
    }

    /** 문서 공유 권한 (tb_doc_share.permission_code) */
    public static final class DocPermission {
        public static final String GROUP = "DOC_PERMISSION";
        public static final String READ = "READ"; // 읽기
        public static final String EDIT = "EDIT"; // 편집
        public static final String DOWNLOAD = "DOWNLOAD"; // 내려받기
        private DocPermission() {
        }
    }

    /** 문서 범위 (tb_doc_document.scope_code) */
    public static final class DocScope {
        public static final String GROUP = "DOC_SCOPE";
        public static final String MY = "MY"; // 내 문서
        public static final String DEPT = "DEPT"; // 부서 문서
        public static final String SHARE = "SHARE"; // 공유 문서
        private DocScope() {
        }
    }

    /** 문서 보안 등급 (tb_doc_document.sec_grade_code) */
    public static final class DocSecGrade {
        public static final String GROUP = "DOC_SEC_GRADE";
        public static final String NORMAL = "NORMAL"; // 일반
        public static final String CONFIDENTIAL = "CONFIDENTIAL"; // 기밀
        private DocSecGrade() {
        }
    }

    /** 공개 범위 (tb_notice/tb_board_post.scope_code) */
    public static final class PublicScope {
        public static final String GROUP = "PUBLIC_SCOPE";
        public static final String ALL = "ALL"; // 전체
        public static final String DEPT = "DEPT"; // 부서
        private PublicScope() {
        }
    }

    /** 표준 신청 유형 (tb_std_request.req_type_code) */
    public static final class StdReqType {
        public static final String GROUP = "STD_REQ_TYPE";
        public static final String TERM = "TERM"; // 용어
        public static final String DOMAIN = "DOMAIN"; // 도메인
        private StdReqType() {
        }
    }

    /** 표준 신청 상태 (tb_std_request.status_code) */
    public static final class StdReqStatus {
        public static final String GROUP = "STD_REQ_STATUS";
        public static final String REQUESTED = "REQUESTED"; // 신청
        public static final String SUPPLEMENT = "SUPPLEMENT"; // 보완요청
        public static final String APPROVED = "APPROVED"; // 승인
        public static final String REJECTED = "REJECTED"; // 반려
        private StdReqStatus() {
        }
    }

    /** 표준 데이터 타입 (tb_std_domain.data_type) */
    public static final class StdDataType {
        public static final String GROUP = "STD_DATA_TYPE";
        public static final String VARCHAR = "VARCHAR"; // VARCHAR
        public static final String CHAR = "CHAR"; // CHAR
        public static final String INT = "INT"; // INT
        public static final String BIGINT = "BIGINT"; // BIGINT
        public static final String DECIMAL = "DECIMAL"; // DECIMAL
        public static final String DATE = "DATE"; // DATE
        public static final String DATETIME = "DATETIME"; // DATETIME
        private StdDataType() {
        }
    }

    /** 개발 문서 유형 (tb_dev_doc.doc_type_code) */
    public static final class DevDocType {
        public static final String GROUP = "DEV_DOC_TYPE";
        public static final String FUNC = "FUNC"; // 기능 명세
        public static final String IF = "IF"; // 인터페이스 명세
        public static final String UI_KIT = "UI_KIT"; // UI 킷
        public static final String GUIDE = "GUIDE"; // 가이드
        private DevDocType() {
        }
    }

    /** 개발 작업 유형 (tb_dev_task.task_type_code) */
    public static final class DevTaskType {
        public static final String GROUP = "DEV_TASK_TYPE";
        public static final String TASK = "TASK"; // 작업
        public static final String DEFECT = "DEFECT"; // 결함
        public static final String PR_REVIEW = "PR_REVIEW"; // PR 리뷰
        public static final String STD_SUPPLEMENT = "STD_SUPPLEMENT"; // 표준 보완
        private DevTaskType() {
        }
    }

    /** 개발 작업 상태 (tb_dev_task.status_code) */
    public static final class DevTaskStatus {
        public static final String GROUP = "DEV_TASK_STATUS";
        public static final String TODO = "TODO"; // 할 일
        public static final String IN_PROGRESS = "IN_PROGRESS"; // 진행 중
        public static final String DONE = "DONE"; // 완료
        private DevTaskStatus() {
        }
    }

    /** 마일스톤 유형 (tb_dev_milestone.ms_type_code) */
    public static final class DevMsType {
        public static final String GROUP = "DEV_MS_TYPE";
        public static final String DEV_DONE = "DEV_DONE"; // 개발 완료
        public static final String INTEGRATION_TEST = "INTEGRATION_TEST"; // 통합 테스트
        public static final String REVIEW = "REVIEW"; // 검수
        public static final String DEPLOY = "DEPLOY"; // 배포
        private DevMsType() {
        }
    }

    /** 마일스톤 상태 (tb_dev_milestone.status_code) */
    public static final class DevMsStatus {
        public static final String GROUP = "DEV_MS_STATUS";
        public static final String PLANNED = "PLANNED"; // 예정
        public static final String DONE = "DONE"; // 완료
        private DevMsStatus() {
        }
    }

    /** 빌드 상태 (tb_dev_build.status_code) */
    public static final class DevBuildStatus {
        public static final String GROUP = "DEV_BUILD_STATUS";
        public static final String SUCCESS = "SUCCESS"; // 성공
        public static final String FAILED = "FAILED"; // 실패
        public static final String RUNNING = "RUNNING"; // 실행 중
        private DevBuildStatus() {
        }
    }

    /** 빌드 환경 (tb_dev_build.env_code) */
    public static final class DevBuildEnv {
        public static final String GROUP = "DEV_BUILD_ENV";
        public static final String DEV = "DEV"; // 개발
        public static final String STG = "STG"; // 스테이징
        private DevBuildEnv() {
        }
    }

    /** 부서 담당자 유형 (tb_dept_manager.manager_type_code) */
    public static final class DeptMgrType {
        public static final String GROUP = "DEPT_MGR_TYPE";
        public static final String HEAD = "HEAD"; // 부서장
        public static final String DEPUTY = "DEPUTY"; // 부부서장
        public static final String CHARGE = "CHARGE"; // 담당자
        private DeptMgrType() {
        }
    }

    /** FAQ 분류 (tb_faq.category_code) */
    public static final class FaqCategory {
        public static final String GROUP = "FAQ_CATEGORY";
        public static final String HR = "HR"; // 인사·복무
        public static final String GA = "GA"; // 총무·복지
        public static final String IT = "IT"; // IT·계정·장비
        public static final String APR = "APR"; // 결재·문서
        public static final String STD = "STD"; // 데이터표준
        public static final String SEC = "SEC"; // 정보보안
        private FaqCategory() {
        }
    }

    /** 배너 유형 (tb_banner.banner_type_code) */
    public static final class BannerType {
        public static final String GROUP = "BANNER_TYPE";
        public static final String BANNER = "BANNER"; // 배너
        public static final String POPUP = "POPUP"; // 팝업
        private BannerType() {
        }
    }

    /** 배너 위치 (tb_banner.position_code) */
    public static final class BannerPosition {
        public static final String GROUP = "BANNER_POSITION";
        public static final String HOME_TOP = "HOME_TOP"; // 홈 상단
        public static final String HOME_MAIN = "HOME_MAIN"; // 홈 메인
        public static final String POPUP_CENTER = "POPUP_CENTER"; // 중앙 팝업
        private BannerPosition() {
        }
    }

    /** 배치 실행 상태 (tb_batch_run.status_code) */
    public static final class BatchRunStatus {
        public static final String GROUP = "BATCH_RUN_STATUS";
        public static final String SUCCESS = "SUCCESS"; // 성공
        public static final String FAILED = "FAILED"; // 실패
        public static final String RUNNING = "RUNNING"; // 실행 중
        public static final String RETRY_REQUESTED = "RETRY_REQUESTED"; // 재실행 요청
        private BatchRunStatus() {
        }
    }

    /** 배치 최근 결과 (tb_batch_job.last_result_code) */
    public static final class BatchLastResult {
        public static final String GROUP = "BATCH_LAST_RESULT";
        public static final String SUCCESS = "SUCCESS"; // 성공
        public static final String FAIL = "FAIL"; // 실패
        public static final String NONE = "NONE"; // 없음
        private BatchLastResult() {
        }
    }

    /** 서비스 요청 유형 (tb_svc_request.svc_type_code) */
    public static final class SvcType {
        public static final String GROUP = "SVC_TYPE";
        public static final String IT = "IT"; // IT
        public static final String GA = "GA"; // 총무
        public static final String HR = "HR"; // 인사
        public static final String ETC = "ETC"; // 기타
        private SvcType() {
        }
    }

    /** 서비스 요청 상태 (tb_svc_request.status_code) */
    public static final class SvcReqStatus {
        public static final String GROUP = "SVC_REQ_STATUS";
        public static final String REQUESTED = "REQUESTED"; // 신청
        public static final String IN_PROGRESS = "IN_PROGRESS"; // 처리 중
        public static final String COMPLETED = "COMPLETED"; // 완료
        public static final String REJECTED = "REJECTED"; // 반려
        public static final String CANCELED = "CANCELED"; // 취소
        private SvcReqStatus() {
        }
    }

    /** 알림 분류 (tb_user_ntcn_setting/tb_ntcn_his.category_code) */
    public static final class NtcnCategory {
        public static final String GROUP = "NTCN_CATEGORY";
        public static final String APPROVAL = "APPROVAL"; // 결재
        public static final String LEAVE = "LEAVE"; // 휴가
        public static final String SERVICE = "SERVICE"; // 서비스
        public static final String NOTICE = "NOTICE"; // 공지
        public static final String BOARD = "BOARD"; // 게시판
        private NtcnCategory() {
        }
    }

    /** 알림 발송 상태 (tb_ntcn_his.send_status_code) */
    public static final class NtcnSendStatus {
        public static final String GROUP = "NTCN_SEND_STATUS";
        public static final String SUCCESS = "SUCCESS"; // 성공
        public static final String FAIL = "FAIL"; // 실패
        public static final String PENDING = "PENDING"; // 대기
        private NtcnSendStatus() {
        }
    }

    /** 문의 유형 (tb_inquiry.type_code) */
    public static final class InquiryType {
        public static final String GROUP = "INQUIRY_TYPE";
        public static final String QUESTION = "QUESTION"; // 질문
        public static final String ERROR = "ERROR"; // 오류
        public static final String IMPROVEMENT = "IMPROVEMENT"; // 개선
        private InquiryType() {
        }
    }

    /** 문의 상태 (tb_inquiry.status_code) */
    public static final class InquiryStatus {
        public static final String GROUP = "INQUIRY_STATUS";
        public static final String RECEIVED = "RECEIVED"; // 접수
        public static final String IN_PROGRESS = "IN_PROGRESS"; // 처리 중
        public static final String ANSWERED = "ANSWERED"; // 답변 완료
        public static final String CLOSED = "CLOSED"; // 종료(설계서 CMN_HELP: 해결 처리·답변 후 7일 자동 종료)
        public static final String CANCELED = "CANCELED"; // 취소
        private InquiryStatus() {
        }
    }

    /** 계정 요청 유형 (tb_auth_request.request_type_code) */
    public static final class AuthReqType {
        public static final String GROUP = "AUTH_REQ_TYPE";
        public static final String SIGNUP = "SIGNUP"; // 가입
        public static final String ID_RECOVERY = "ID_RECOVERY"; // 아이디 찾기
        public static final String PASSWORD_RESET = "PASSWORD_RESET"; // 비밀번호 초기화
        private AuthReqType() {
        }
    }

    /** 계정 요청 상태 (tb_auth_request.status_code) */
    public static final class AuthReqStatus {
        public static final String GROUP = "AUTH_REQ_STATUS";
        public static final String REQUESTED = "REQUESTED"; // 신청
        public static final String IN_PROGRESS = "IN_PROGRESS"; // 처리 중
        public static final String COMPLETED = "COMPLETED"; // 완료
        public static final String REJECTED = "REJECTED"; // 반려
        private AuthReqStatus() {
        }
    }

    /** 인터페이스 방향 (tb_if_run.direction) */
    public static final class IfDirection {
        public static final String GROUP = "IF_DIRECTION";
        public static final String IN = "IN"; // 수신
        public static final String OUT = "OUT"; // 송신
        private IfDirection() {
        }
    }

    /** 인터페이스 실행 상태 (tb_if_run.status_code) */
    public static final class IfRunStatus {
        public static final String GROUP = "IF_RUN_STATUS";
        public static final String SUCCESS = "SUCCESS"; // 성공
        public static final String FAILED = "FAILED"; // 실패
        public static final String PARTIAL = "PARTIAL"; // 부분 성공
        public static final String RETRY_REQUESTED = "RETRY_REQUESTED"; // 재처리 요청
        public static final String RUNNING = "RUNNING"; // 실행 중
        public static final String DELAYED = "DELAYED"; // 지연
        private IfRunStatus() {
        }
    }

    /** 인터페이스 건별 상태 (tb_if_record.status_code) */
    public static final class IfRecordStatus {
        public static final String GROUP = "IF_RECORD_STATUS";
        public static final String SUCCESS = "SUCCESS"; // 성공
        public static final String FAILED = "FAILED"; // 실패
        public static final String RETRY_REQUESTED = "RETRY_REQUESTED"; // 재처리 요청
        public static final String RUNNING = "RUNNING"; // 실행 중
        private IfRecordStatus() {
        }
    }

    /** 인터페이스 명령 상태 (tb_if_command.status_code) */
    public static final class IfCmdStatus {
        public static final String GROUP = "IF_CMD_STATUS";
        public static final String REQUESTED = "REQUESTED"; // 요청
        public static final String RUNNING = "RUNNING"; // 실행 중
        public static final String SUCCESS = "SUCCESS"; // 성공
        public static final String FAILED = "FAILED"; // 실패
        private IfCmdStatus() {
        }
    }

    /** 인터페이스 명령 유형 (tb_if_command.command_type) */
    public static final class IfCmdType {
        public static final String GROUP = "IF_CMD_TYPE";
        public static final String SYNC = "SYNC"; // 동기화
        public static final String RETRY = "RETRY"; // 재처리
        private IfCmdType() {
        }
    }

    /** 포털 유형 (tb_menu.portal_type_code) */
    public static final class PortalType {
        public static final String GROUP = "PORTAL_TYPE";
        public static final String ADMIN = "ADMIN"; // 관리자
        public static final String USER = "USER"; // 사용자
        public static final String DEV = "DEV"; // 개발자
        private PortalType() {
        }
    }

    /** 파일 검사 상태 (tb_file.scan_status_code) */
    public static final class FileScanStatus {
        public static final String GROUP = "FILE_SCAN_STATUS";
        public static final String NONE = "NONE"; // 미검사
        public static final String PENDING = "PENDING"; // 검사 중
        public static final String CLEAN = "CLEAN"; // 정상
        public static final String INFECTED = "INFECTED"; // 감염
        private FileScanStatus() {
        }
    }

    /** 회의실 예약 상태 (tb_meet_rsv.status_code) */
    public static final class MeetRsvStatus {
        public static final String GROUP = "MEET_RSV_STATUS";
        public static final String RESERVED = "RESERVED"; // 예약
        public static final String CANCELED = "CANCELED"; // 취소
        public static final String NOSHOW = "NOSHOW"; // 미입실
        private MeetRsvStatus() {
        }
    }

    /** 설문·이벤트 응답 유형 (tb_survey_event_rsp.rsp_type_code) */
    public static final class SurveyRspType {
        public static final String GROUP = "SURVEY_RSP_TYPE";
        public static final String SURVEY = "SURVEY"; // 설문
        public static final String EVENT = "EVENT"; // 이벤트
        private SurveyRspType() {
        }
    }

    /** 설문·이벤트 응답 상태 (tb_survey_event_rsp.status_code) */
    public static final class SurveyRspStatus {
        public static final String GROUP = "SURVEY_RSP_STATUS";
        public static final String DRAFT = "DRAFT"; // 임시저장
        public static final String SUBMITTED = "SUBMITTED"; // 제출
        public static final String CANCELED = "CANCELED"; // 취소
        private SurveyRspStatus() {
        }
    }

    /** 게시물 상태 (tb_board_post.post_status_code) */
    public static final class PostStatus {
        public static final String GROUP = "POST_STATUS";
        public static final String NORMAL = "NORMAL"; // 정상
        public static final String BLIND = "BLIND"; // 블라인드
        private PostStatus() {
        }
    }

    /** 공지 게시 상태 (tb_notice.notice_status_code) */
    public static final class NoticeStatus {
        public static final String GROUP = "NOTICE_STATUS";
        public static final String PUBLISHED = "PUBLISHED"; // 게시
        public static final String HIDDEN = "HIDDEN"; // 숨김
        private NoticeStatus() {
        }
    }

    /** 업무 달력 유형 (tb_biz_calendar.cal_type_code) */
    public static final class CalType {
        public static final String GROUP = "CAL_TYPE";
        public static final String HOLIDAY = "HOLIDAY"; // 휴일
        public static final String LEGAL_HOLIDAY = "LEGAL_HOLIDAY"; // 법정 공휴일
        public static final String TEMPORARY_HOLIDAY = "TEMPORARY_HOLIDAY"; // 임시 공휴일
        public static final String FISCAL = "FISCAL"; // 회계
        public static final String DEADLINE = "DEADLINE"; // 마감
        private CalType() {
        }
    }

    /** 운영 점검 유형 (tb_ops_check.check_type_code) */
    public static final class OpsCheckType {
        public static final String GROUP = "OPS_CHECK_TYPE";
        public static final String BACKUP = "BACKUP"; // 백업
        public static final String INTEGRITY = "INTEGRITY"; // 정합성
        private OpsCheckType() {
        }
    }

    /** 운영 점검 결과 (tb_ops_check.last_result_code) */
    public static final class OpsCheckResult {
        public static final String GROUP = "OPS_CHECK_RESULT";
        public static final String OK = "OK"; // 정상
        public static final String WARN = "WARN"; // 주의
        public static final String NG = "NG"; // 이상
        public static final String NONE = "NONE"; // 미점검
        private OpsCheckResult() {
        }
    }

    /** 정합성 점검 항목 (tb_ops_check.check_code) */
    public static final class OpsCheckCode {
        public static final String GROUP = "OPS_CHECK_CODE";
        public static final String USER_DEPT = "USER_DEPT"; // 사용자-부서 참조
        public static final String MENU_AUTH = "MENU_AUTH"; // 메뉴 권한
        public static final String CODE_REF = "CODE_REF"; // 공통코드 참조
        private OpsCheckCode() {
        }
    }

    /** 사용자 권한 이력 작업 (tb_user_author_his.action_code) */
    public static final class UserAuthAction {
        public static final String GROUP = "USER_AUTH_ACTION";
        public static final String GRANT = "GRANT"; // 부여
        public static final String UPDATE_PERIOD = "UPDATE_PERIOD"; // 기간 변경
        public static final String REVOKE = "REVOKE"; // 회수
        private UserAuthAction() {
        }
    }

    /** 사용자 그룹 유형 (tb_user_group.group_type_code) */
    public static final class UserGroupType {
        public static final String GROUP = "USER_GROUP_TYPE";
        public static final String PROJECT = "PROJECT"; // 프로젝트
        public static final String TASK = "TASK"; // 업무
        public static final String DEPT = "DEPT"; // 부서
        private UserGroupType() {
        }
    }

    /** 그룹 내 역할 (tb_user_group_member.group_role_code) */
    public static final class UserGroupRole {
        public static final String GROUP = "USER_GROUP_ROLE";
        public static final String OWNER = "OWNER"; // 소유자
        public static final String MANAGER = "MANAGER"; // 관리자
        public static final String MEMBER = "MEMBER"; // 구성원
        private UserGroupRole() {
        }
    }

    /** 데이터 범위 (tb_user_group_auth.data_scope_code) */
    public static final class DataScope {
        public static final String GROUP = "DATA_SCOPE";
        public static final String ALL = "ALL"; // 전체
        public static final String DEPT = "DEPT"; // 부서
        public static final String SELF = "SELF"; // 본인
        private DataScope() {
        }
    }

    /** 기준정보 변경 대상 (tb_master_change_his.target_code) */
    public static final class MasterChgTarget {
        public static final String GROUP = "MASTER_CHG_TARGET";
        public static final String CODE = "CODE"; // 공통코드
        public static final String POSITION = "POSITION"; // 직급·직책
        public static final String ORG = "ORG"; // 조직
        public static final String USER = "USER"; // 사용자
        public static final String DEPT = "DEPT"; // 부서
        private MasterChgTarget() {
        }
    }

    /** 기준정보 변경 작업 (tb_master_change_his.action_code) */
    public static final class MasterChgAction {
        public static final String GROUP = "MASTER_CHG_ACTION";
        public static final String CREATE = "CREATE"; // 등록
        public static final String UPDATE = "UPDATE"; // 수정
        public static final String DELETE = "DELETE"; // 삭제
        public static final String REGISTER = "REGISTER"; // 사용자 등록
        public static final String MODIFY = "MODIFY"; // 사용자 수정
        public static final String LOCK = "LOCK"; // 잠금
        public static final String UNLOCK = "UNLOCK"; // 잠금 해제
        public static final String RENAME = "RENAME"; // 명칭 변경
        public static final String MOVE = "MOVE"; // 이동
        public static final String CLOSE = "CLOSE"; // 폐지
        private MasterChgAction() {
        }
    }

    /** 계정 상태 (tb_user.status_code) */
    public static final class UserStatus {
        public static final String GROUP = "USER_STATUS";
        public static final String ACTIVE = "ACTIVE"; // 정상
        public static final String LOCKED = "LOCKED"; // 잠김
        public static final String DORMANT = "DORMANT"; // 휴면
        private UserStatus() {
        }
    }

    /** 메시지 유형 (tb_cmmn_msg.msg_type_code) */
    public static final class MsgTypeCode {
        public static final String GROUP = "MSG_TYPE_CODE";
        public static final String INFO = "INFO"; // 안내
        public static final String WARN = "WARN"; // 경고
        public static final String ERROR = "ERROR"; // 오류
        public static final String NOTICE = "NOTICE"; // 공지
        private MsgTypeCode() {
        }
    }

    private CodeKeys() {
    }
}

/* ============================================================================
 * [코드 리뷰] 코드 키 상수 모음. 데이터 흐름: 업무 코드 → CodeKeys.그룹.값 → CodeProvider / SQL #{} 바인딩 → 코드표(DB) 조회·비교.
 * - 개선점: TODO:[개선안] 코드그룹이 늘면 파일이 커진다 → 모듈별 분리 또는 CHANGESQL 기반 자동 생성 도구 검토.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 값의 원본은 DB : 코드값·이름·사용 여부는 코드표에서 바꾼다. Java 상수는 "어느 행을 가리키는지"만 알려 준다.
 * 2) 중첩 정적 클래스 : CodeKeys.AprvDocStatus.PROGRESS 처럼 그룹 이름이 앞에 붙어, 다른 그룹의 같은 값(예: DRAFT)과 헷갈리지 않는다.
 * ============================================================================
 */
