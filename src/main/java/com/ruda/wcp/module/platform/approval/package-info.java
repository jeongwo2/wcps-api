/**
 * 범용 순차 전자결재 모듈.
 * <p>
 * 기안·임시저장, 결재선 지정, 결재 대기함, 승인·반려, 회수와 낙관적 잠금을 제공한다.
 * 업무 모듈은 {@code resourceType/resourceId}로 원문 리소스를 연결하며 결재 이력 정책은 이 모듈이 소유한다.
 * REST 경로는 {@code /api/platform/approvals}, SQL은
 * {@code resources/mapper/platform/approval/ApprovalMapper.xml}이다.
 */
package com.ruda.wcp.module.platform.approval;
