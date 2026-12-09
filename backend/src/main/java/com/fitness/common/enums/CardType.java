package com.fitness.common.enums;

/** 卡型决定有效期、次数与储值权益的校验规则。 */
public enum CardType {
    TIMES, MONTHLY, QUARTERLY, YEARLY, STORED_VALUE, PRIVATE_PACKAGE;

    public boolean usesTimes() {
        return this == TIMES || this == PRIVATE_PACKAGE;
    }

    public boolean requiresDuration() {
        return this == MONTHLY || this == QUARTERLY || this == YEARLY || this == PRIVATE_PACKAGE;
    }
}
