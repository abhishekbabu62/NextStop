package com.nextstop.auth;

import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class AccountDeliveryService {
    private static final Logger log=LoggerFactory.getLogger(AccountDeliveryService.class);
    private final ObjectProvider<JavaMailSender> mailSenders;
    private final HttpClient http=HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(5)).build();
    @Value("${app.mail-from:no-reply@nextstop.local}") private String from;
    @Value("${spring.mail.host:}") private String mailHost;
    @Value("${app.sms.account-sid:}") private String sid;
    @Value("${app.sms.auth-token:}") private String authToken;
    @Value("${app.sms.from-number:}") private String smsFrom;
    public AccountDeliveryService(ObjectProvider<JavaMailSender> senders){mailSenders=senders;}
    public boolean email(String to,String subject,String body){
        if(mailHost.isBlank())return false;
        try{JavaMailSender sender=mailSenders.getIfAvailable();if(sender==null)return false;SimpleMailMessage message=new SimpleMailMessage();message.setFrom(from);message.setTo(to);message.setSubject(subject);message.setText(body);sender.send(message);return true;}
        catch(Exception e){log.warn("Email delivery failed (recipient redacted): {}",e.getClass().getSimpleName());return false;}
    }
    public boolean sms(String to,String body){
        if(sid.isBlank()||authToken.isBlank()||smsFrom.isBlank())return false;
        try{
            String form="To="+enc(to)+"&From="+enc(smsFrom)+"&Body="+enc(body);
            String basic=Base64.getEncoder().encodeToString((sid+":"+authToken).getBytes(StandardCharsets.UTF_8));
            HttpRequest request=HttpRequest.newBuilder(URI.create("https://api.twilio.com/2010-04-01/Accounts/"+sid+"/Messages.json"))
                .timeout(java.time.Duration.ofSeconds(10)).header("Authorization","Basic "+basic).header("Content-Type","application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form)).build();
            HttpResponse<Void> response=http.send(request,HttpResponse.BodyHandlers.discarding());
            if(response.statusCode()<200||response.statusCode()>=300){log.warn("SMS delivery failed with provider status {}",response.statusCode());return false;}return true;
        }catch(Exception e){log.warn("SMS delivery failed: {}",e.getClass().getSimpleName());return false;}
    }
    private static String enc(String value){return URLEncoder.encode(value,StandardCharsets.UTF_8);}
}
