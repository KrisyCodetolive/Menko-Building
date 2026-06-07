package com.menko.building.infrastructure.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

@Configuration
@EnableCaching
public class CacheConfig {

    public static final String KPI_CACHE        = "dashboard_kpi";
    public static final String ALERTES_CACHE    = "dashboard_alertes";
    public static final String AVANCEMENT_CACHE = "dashboard_avancement";

    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager manager = new CaffeineCacheManager();
        // KPIs globaux — agrégat unique, TTL 5 min
        manager.registerCustomCache(KPI_CACHE,
                Caffeine.newBuilder()
                        .expireAfterWrite(5, TimeUnit.MINUTES)
                        .maximumSize(1)
                        .build());
        // Alertes globales — agrégat unique, TTL 2 min (données plus volatiles)
        manager.registerCustomCache(ALERTES_CACHE,
                Caffeine.newBuilder()
                        .expireAfterWrite(2, TimeUnit.MINUTES)
                        .maximumSize(1)
                        .build());
        // Avancement par projet — clé = projectId, TTL 5 min
        manager.registerCustomCache(AVANCEMENT_CACHE,
                Caffeine.newBuilder()
                        .expireAfterWrite(5, TimeUnit.MINUTES)
                        .maximumSize(500)
                        .build());
        return manager;
    }
}
