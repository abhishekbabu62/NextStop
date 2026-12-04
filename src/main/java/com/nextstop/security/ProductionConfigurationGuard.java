package com.nextstop.security;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
public class ProductionConfigurationGuard implements ApplicationRunner {
    private final Environment env;
    public ProductionConfigurationGuard(Environment env){this.env=env;}
    @Override public void run(ApplicationArguments args){
        if(!env.matchesProfiles("prod"))return;
        require(env.getProperty("DATABASE_URL","").startsWith("jdbc:postgresql:"),"DATABASE_URL must point to PostgreSQL in production.");
        require(Boolean.parseBoolean(env.getProperty("COOKIE_SECURE","false")),"COOKIE_SECURE must be true behind HTTPS.");
        requireConfigured("INITIAL_ADMIN_USERNAME");
    }
    private void requireConfigured(String key){String value=env.getProperty(key,"");require(!value.isBlank()&&!isPlaceholder(value),"Set "+key+" before starting the production app.");}
    private static boolean isPlaceholder(String value){String lower=value.toLowerCase();return lower.contains("replace-")||lower.contains("example")||lower.contains("your-domain")||lower.endsWith(".invalid");}
    private static void require(boolean condition,String message){if(!condition)throw new IllegalStateException(message);}
}
