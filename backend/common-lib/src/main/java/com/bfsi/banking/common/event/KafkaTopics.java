package com.bfsi.banking.common.event;

public final class KafkaTopics {
    private KafkaTopics() {}

    public static final String TRANSACTION_INITIATED = "bfsi.transaction.initiated";
    public static final String TRANSACTION_SETTLED = "bfsi.transaction.settled";
    public static final String TRANSACTION_FAILED = "bfsi.transaction.failed";
    public static final String TRANSACTION_DLQ = "bfsi.transaction.dlq";
    public static final String FRAUD_ALERT_CREATED = "bfsi.fraud.alert";
    public static final String LOAN_STATUS_CHANGED = "bfsi.loan.status";
}
