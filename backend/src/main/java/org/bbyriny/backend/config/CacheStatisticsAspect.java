package org.bbyriny.backend.config;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.PersistenceContext;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.hibernate.CacheMode;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Aspect
@Component
@Order(1)
public class CacheStatisticsAspect {
    private static final Logger log = LoggerFactory.getLogger(CacheStatisticsAspect.class);

    private final SessionFactory sessionFactory;
    private volatile boolean enabled;

    @PersistenceContext
    private EntityManager entityManager;

    public CacheStatisticsAspect(EntityManagerFactory factory,
                                 @Value("${app.cache.log-statistics:false}") boolean enabled) {
        this.sessionFactory = factory.unwrap(SessionFactory.class);
        this.enabled = enabled;
    }

    @Around("execution(public * org.bbyriny.backend.service.DragonService.*(..)) || "
            + "execution(public * org.bbyriny.backend.service.HelperService.*(..)) || "
            + "execution(public * org.bbyriny.backend.service.ImportWorker.*(..))")
    public Object observe(ProceedingJoinPoint call) throws Throwable {
        if (TransactionSynchronizationManager.isActualTransactionActive()
                && !TransactionSynchronizationManager.isCurrentTransactionReadOnly()) {
            entityManager.unwrap(Session.class).setCacheMode(CacheMode.IGNORE);
        }
        try {
            return call.proceed();
        } finally {
            if (enabled) {
                var statistics = sessionFactory.getStatistics();
                log.info("L2 cache: hits={}, misses={}", statistics.getSecondLevelCacheHitCount(),
                        statistics.getSecondLevelCacheMissCount());
            }
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
