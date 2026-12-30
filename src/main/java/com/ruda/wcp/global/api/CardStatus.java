package com.ruda.wcp.global.api;

/** 홈 화면 카드 상태. 조회에 실패한 카드는 ERROR 이고 값이 null 이다 (실패를 0건으로 보이지 않기 위함). */
public enum CardStatus {
    OK, EMPTY, ERROR
}
