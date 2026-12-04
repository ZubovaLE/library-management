package com.zubova.library.common.logging;

import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Slf4j(topic = "audit")
public final class AuditLog {

    private AuditLog() {
    }

    public static void afterCommit(String operation, String service, Long id) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                log.info("operation={} service={} id={}", operation, service, id);
            }
        });
    }

}