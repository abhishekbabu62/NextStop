package com.nextstop.auth;

import com.nextstop.user.*;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class VerificationService {
    private final AccountTokenRepository tokens;private final UserRepository users;private final AccountDeliveryService delivery;private final Environment env;private final SecureRandom random=new SecureRandom();
    @Value("${app.base-url:http://localhost:8080}") private String baseUrl;
    @Value("${app.token-pepper:local-development-only-change-this-secret}") private String pepper;
    @Value("${app.verification.dev-codes-enabled:false}") private boolean devCodes;
    public VerificationService(AccountTokenRepository tokens,UserRepository users,AccountDeliveryService delivery,Environment env){this.tokens=tokens;this.users=users;this.delivery=delivery;this.env=env;}
    @Transactional public Map<String,Object> issueSignup(AppUser user){
        String emailToken=newToken();issue(user,AccountToken.Purpose.EMAIL_VERIFY,emailToken,Duration.ofMinutes(30));
        String phoneCode=String.format(Locale.ROOT,"%06d",random.nextInt(1_000_000));issue(user,AccountToken.Purpose.PHONE_VERIFY,phoneCode,Duration.ofMinutes(10));
        String emailLink=baseUrl.replaceAll("/$","")+"/verify-email.html?token="+URLEncoder.encode(emailToken,StandardCharsets.UTF_8);
        boolean emailSent=delivery.email(user.getEmail(),"Verify your NextStop email","Open this link and confirm to verify your email. This link expires in 30 minutes:\n\n"+emailLink);
        boolean smsSent=delivery.sms(user.getPhone(),"Your NextStop verification code is "+phoneCode+". It expires in 10 minutes.");
        Map<String,Object> response=new HashMap<>();response.put("message","Account created. Verify the email and phone number before booking.");response.put("emailSent",emailSent);response.put("smsSent",smsSent);
        if(devMode()){response.put("developmentEmailLink",emailLink);response.put("developmentPhoneCode",phoneCode);}return response;
    }
    @Transactional public void verifyEmail(String raw){AccountToken token=valid(raw,AccountToken.Purpose.EMAIL_VERIFY);AppUser u=token.getUser();u.verifyEmail();users.save(u);token.consume(Instant.now());tokens.save(token);}
    @Transactional public void verifyPhone(String username,String code){AppUser u=users.findByUsernameIgnoreCase(username.trim()).orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"Verification could not be completed."));AccountToken token=tokens.lockByHashAndPurpose(hash(code.trim()),AccountToken.Purpose.PHONE_VERIFY).orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"Verification code is invalid or expired."));if(!token.getUser().getId().equals(u.getId())||token.isConsumed()||token.isExpired(Instant.now())||token.getAttempts()>=5){if(token.getAttempts()<5){token.failAttempt();tokens.save(token);}throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Verification code is invalid or expired.");}u.verifyPhone();users.save(u);token.consume(Instant.now());tokens.save(token);}
    @Transactional public Map<String,Object> resendPhone(String username){Map<String,Object> result=new HashMap<>();result.put("message","If the account is eligible, a phone verification code will be sent.");users.findByUsernameIgnoreCase(username==null?"":username.trim()).filter(u->!u.isPhoneVerified()&&u.getPhone()!=null&&!u.getPhone().isBlank()).ifPresent(u->{String code=String.format(Locale.ROOT,"%06d",random.nextInt(1_000_000));issue(u,AccountToken.Purpose.PHONE_VERIFY,code,Duration.ofMinutes(10));delivery.sms(u.getPhone(),"Your NextStop verification code is "+code+". It expires in 10 minutes.");if(devMode())result.put("developmentPhoneCode",code);});return result;}
    @Transactional public Map<String,Object> resend(String email){Map<String,Object> result=new HashMap<>();result.put("message","If the account is eligible, new verification instructions will be sent.");if(email==null)return result;users.findByEmailIgnoreCase(email.trim().toLowerCase(Locale.ROOT)).filter(u->!u.isEmailVerified()).ifPresent(u->{String raw=newToken();issue(u,AccountToken.Purpose.EMAIL_VERIFY,raw,Duration.ofMinutes(30));String link=baseUrl.replaceAll("/$","")+"/verify-email.html?token="+URLEncoder.encode(raw,StandardCharsets.UTF_8);delivery.email(u.getEmail(),"Verify your NextStop email","Confirm your email using this link (valid for 30 minutes):\n\n"+link);if(devMode())result.put("developmentEmailLink",link);});return result;}
    @Transactional public Map<String,Object> resetRequest(String email){Map<String,Object> result=new HashMap<>();result.put("message","If an account exists for that email, password reset instructions will be sent.");if(email==null)return result;users.findByEmailIgnoreCase(email.trim().toLowerCase(Locale.ROOT)).ifPresent(u->{String raw=newToken();issue(u,AccountToken.Purpose.PASSWORD_RESET,raw,Duration.ofMinutes(20));String link=baseUrl.replaceAll("/$","")+"/reset-password.html?token="+URLEncoder.encode(raw,StandardCharsets.UTF_8);delivery.email(u.getEmail(),"Reset your NextStop password","Use this one-time link within 20 minutes to set a new password:\n\n"+link);if(devMode())result.put("developmentResetLink",link);});return result;}
    @Transactional public AppUser resetPassword(String raw,String newHash){AccountToken token=valid(raw,AccountToken.Purpose.PASSWORD_RESET);AppUser user=token.getUser();user.setPasswordHash(newHash);users.save(user);tokens.deleteByUser_IdAndPurposeAndConsumedAtIsNull(user.getId(),AccountToken.Purpose.PASSWORD_RESET);return user;}
    private AccountToken valid(String raw,AccountToken.Purpose purpose){if(raw==null||raw.length()>256)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"This link is invalid or expired.");AccountToken token=tokens.lockByHashAndPurpose(hash(raw),purpose).orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"This link is invalid or expired."));if(token.isConsumed()||token.isExpired(Instant.now()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"This link is invalid or expired.");return token;}
    private void issue(AppUser user,AccountToken.Purpose purpose,String raw,Duration lifetime){tokens.deleteByUser_IdAndPurposeAndConsumedAtIsNull(user.getId(),purpose);tokens.save(new AccountToken(user,hash(raw),purpose,Instant.now().plus(lifetime)));}
    private String newToken(){byte[] bytes=new byte[32];random.nextBytes(bytes);return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);}
    private String hash(String raw){try{Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(pepper.getBytes(StandardCharsets.UTF_8),"HmacSHA256"));return HexFormat.of().formatHex(mac.doFinal(raw.getBytes(StandardCharsets.UTF_8)));}catch(GeneralSecurityException e){throw new IllegalStateException("Token service unavailable.",e);}}
    private boolean devMode(){return devCodes&&!env.matchesProfiles("prod");}
}
