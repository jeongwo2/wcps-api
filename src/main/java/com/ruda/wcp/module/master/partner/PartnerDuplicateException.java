package com.ruda.wcp.module.master.partner;

import com.ruda.wcp.global.exception.BusinessException;

/** 중복 경쟁 때 롤백을 끝낸 뒤 화면에 기존 거래처 요약을 제공할 수 있게 한다. */
public final class PartnerDuplicateException extends BusinessException {
    private static final long serialVersionUID = 1L;
    private final transient String number;

    public PartnerDuplicateException(String number) {
        super(PartnerErrorCode.DUPLICATE);
        this.number = number;
    }

    public String number() {
        return number;
    }
}
