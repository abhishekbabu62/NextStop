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
        String baseUrl=env.getProperty("APP_BASE_URL","");require(baseUrl.startsWith("https://")&&!isPlaceholder(baseUrl),"APP_BASE_URL must be the public HTTPS address used in verification links.");
        String pepper=env.getProperty("APP_TOKEN_PEPPER","");
        require(pepper.length()>=32&&!pepper.toLowerCase().contains("replace-")&&!pepper.contains("local-development"),"Set APP_TOKEN_PEPPER to a unique random secret of at least 32 characters.");
        for(String key:new String[]{"MAIL_HOST","MAIL_USERNAME","MAIL_PASSWORD","MAIL_FROM","TWILIO_ACCOUNT_SID","TWILIO_AUTH_TOKEN","TWILIO_FROM_NUMBER","INITIAL_ADMIN_USERNAME","INITIAL_ADMIN_EMAIL"})requireConfigured(key);
        String email=env.getProperty("INITIAL_ADMIN_EMAIL","");require(email.matches("(?i)^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")&&!isPlaceholder(email),"INITIAL_ADMIN_EMAIL must be a real mailbox address, not a placeholder.");
        require(env.getProperty("TWILIO_ACCOUNT_SID","").matches("AC[0-9a-fA-F]{32}"),"TWILIO_ACCOUNT_SID must be a valid Twilio account SID.");
        require(env.getProperty("TWILIO_FROM_NUMBER","").matches("\\+[1-9][0-9]{7,14}"),"TWILIO_FROM_NUMBER must be a verified E.164 sender number.");
        require(!Boolean.parseBoolean(env.getProperty("VERIFICATION_DEV_CODES","false")),"VERIFICATION_DEV_CODES must remain false in production.");
    }
    private void requireConfigured(String key){String value=env.getProperty(key,"");require(!value.isBlank()&&!isPlaceholder(value),"Set "+key+" before starting the production app.");}
    private static boolean isPlaceholder(String value){String lower=value.toLowerCase();return lower.contains("replace-")||lower.contains("example")||lower.contains("your-domain")||lower.endsWith(".invalid");}
    private static void require(boolean condition,String message){if(!condition)throw new IllegalStateException(message);}
}
