package com.zubova.library.common.aop;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@Aspect
@Order(Ordered.LOWEST_PRECEDENCE - 1)
public class PerformanceLoggingAspect {

    @Around("@annotation(com.zubova.library.common.aop.LogExecutionTime)")
    public Object log(ProceedingJoinPoint proceedingJoinPoint) throws Throwable {
        long startTime = System.nanoTime();
        boolean success = false;

        try {
            Object result = proceedingJoinPoint.proceed();
            success = true;
            return result;
        } finally {
            log.info("{}.{} completed: success={}, durationMs={}",
                    proceedingJoinPoint.getTarget().getClass().getSimpleName(),
                    proceedingJoinPoint.getSignature().getName(),
                    success,
                    (System.nanoTime() - startTime) / 1_000_000);
        }
    }

}