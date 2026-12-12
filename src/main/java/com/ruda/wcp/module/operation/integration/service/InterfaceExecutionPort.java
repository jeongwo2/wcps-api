package com.ruda.wcp.module.operation.integration.service;

/**
 * 실제 원천 연계 실행기의 서버 내부 확장점. 운영용 빈은 기본 제공하지 않는다.
 * systemCode는 HR/GW/ATT/ERP/SSO 중 하나이며 URL·자격증명은 서버의 승인된 설정에서만 얻는다.
 * signal은 커밋된 tb_if_command를 소비하도록 알린다. 동일 command_id는 멱등하게 처리하고,
 * 성공 확인 전에는 SUCCESS로 바꾸지 않는다. 부분 재처리는 command의 record_id만 반영한다.
 * 승인된 실행기 구현·타임아웃·큐 재시작 복구가 준비된 경우에만 이 빈을 등록한다.
 */
public interface InterfaceExecutionPort {
    String systemCode();
    void signal(String requestId);
    boolean testConnection();
}
