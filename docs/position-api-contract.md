# 직급직무 기준 API 엔드포인트 계약 (구현 대조)

설계서의 `/api/admin/positions` 계약에 `Service.Method`를 추가한 대조표입니다. 현재 서버의 기존 공개 경로는 `/api/hr/position`이며, 아래 설계 경로 중 유형별 요약만 새로 등록되었습니다. `Service.Method`의 메서드명은 현재 코드에 존재하는 경우만 적었습니다.

| Method | 설계 URL | 권한(행위) | Service.Method | 현재 구현 상태 |
| --- | --- | --- | --- | --- |
| GET | `/api/admin/positions/summary` | READ | `PositionService.getTypeSummary` | 구현, 조회 조건과 무관한 4개 유형 전체 건수 |
| GET | `/api/admin/positions` | READ | `PositionService.searchPositions` | `/api/hr/position` GET, 요청 필드·응답 구조 다름 |
| GET | `/api/admin/positions/{id}` | READ | `PositionService.getPosition` | `/api/hr/position/{positionId}` GET |
| GET | `/api/admin/positions/code-availability` | READ | `PositionService.checkCode` | `/api/hr/position/code-availability` GET, 요청 필드 다름 |
| POST | `/api/admin/positions` | CREATE | `PositionService.createPosition` | `/api/hr/position` POST, 요청 필드·저장 구조 다름 |
| PUT | `/api/admin/positions/{id}` | UPDATE | `PositionService.updatePosition` | `/api/hr/position/{positionId}` PUT, 요청 필드 다름 |
| PATCH | `/api/admin/positions/order` | UPDATE | `PositionService.saveSortOrder` | `/api/hr/position/sort-order` PUT, 요청 필드·응답 구조 다름 |
| PATCH | `/api/admin/positions/use` | UPDATE | `PositionService.changeUseStatus` | `/api/hr/position/use-status` PATCH, 일괄 전체 성공/실패 및 정수 응답 |
| DELETE | `/api/admin/positions/{id}` | DELETE | `PositionService.deletePosition` | `/api/hr/position/{positionId}` DELETE, JSON 본문에 version·사유 |
| GET | `/api/admin/positions/{id}/usages` | READ | 미구현 | 사용현황 목록 API 없음 |
| GET | `/api/admin/positions/{id}/histories` | READ | `PositionService.getHistories` | `/api/hr/position/{positionId}/histories` GET, 별도 이력 테이블 사용 |
| POST | `/api/admin/positions/export` | EXCEL | `PositionService.exportPositions` | `/api/hr/position/export` GET, 검색 조건 쿼리 파라미터 |
| GET | `/api/com/codes/combo` | READ | 미구현 | 제안된 재사용 계약 미확정 |

추가 구현된 현재 API: `GET /api/hr/position/systems` → `PositionService.getSystems` (READ).

현재 데이터 원본은 `tb_cmmn_code`, `tb_uom_position_standard`, `tb_uom_position_standard_sys`, `tb_uom_position_standard_his`입니다. 설계서의 `tb_position`, `tb_position_sys`, `tb_user_dept_map`, `tb_audit_log`로 전환하는 범위는 확정 전입니다.
