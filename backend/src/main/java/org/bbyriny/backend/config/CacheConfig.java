package org.bbyriny.backend.config;

import org.bbyriny.backend.entity.Dragon;
import org.bbyriny.backend.entity.Coordinates;
import org.bbyriny.backend.entity.DragonCave;
import org.bbyriny.backend.entity.DragonHead;
import org.bbyriny.backend.entity.Location;
import org.bbyriny.backend.entity.Person;
import org.ehcache.config.builders.CacheConfigurationBuilder;
import org.ehcache.config.builders.ResourcePoolsBuilder;
import org.ehcache.config.builders.ExpiryPolicyBuilder;
import org.ehcache.jsr107.Eh107Configuration;
import org.ehcache.jsr107.EhcacheCachingProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.hibernate.cache.jcache.ConfigSettings;
import javax.cache.CacheManager;
import javax.cache.Caching;
import java.time.Duration;

@Configuration
public class CacheConfig {
    @Bean(destroyMethod = "close")
    public CacheManager cacheManager(@Value("${app.cache.entries}") long entries,
                                     @Value("${app.cache.ttl-seconds}") long ttlSeconds) {
        CacheManager manager = Caching.getCachingProvider(EhcacheCachingProvider.class.getName())
                .getCacheManager();
        var configuration = CacheConfigurationBuilder.newCacheConfigurationBuilder(
                        Object.class, Object.class, ResourcePoolsBuilder.heap(entries))
                .withExpiry(ExpiryPolicyBuilder.timeToLiveExpiration(Duration.ofSeconds(ttlSeconds)))
                .build();
        for (Class<?> entity : new Class<?>[]{Dragon.class, Coordinates.class, DragonCave.class,
                Person.class, Location.class, DragonHead.class}) {
            if (manager.getCache(entity.getName()) == null) {
                manager.createCache(entity.getName(), Eh107Configuration.fromEhcacheCacheConfiguration(configuration));
            }
        }
        return manager;
    }

    @Bean
    public HibernatePropertiesCustomizer cacheProperties(CacheManager cacheManager) {
        return properties -> properties.put(ConfigSettings.CACHE_MANAGER, cacheManager);
    }
}
