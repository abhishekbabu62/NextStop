package com.nextstop.auth;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name="account_token", indexes=@Index(name="ix_account_token_user_purpose", columnList="user_id,purpose,created_at"))
public class AccountToken {
    public enum Purpose { EMAIL_VERIFY, PHONE_VERIFY, PASSWORD_RESET }
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id") private com.nextstop.user.AppUser user;
    @Column(name="token_hash",nullable=false,unique=true,length=64) private String tokenHash;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=24) private Purpose purpose;
    @Column(name="expires_at",nullable=false) private Instant expiresAt;
    @Column(nullable=false) private short attempts;
    @Column(name="consumed_at") private Instant consumedAt;
    @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt=Instant.now();
    protected AccountToken(){}
    public AccountToken(com.nextstop.user.AppUser user,String hash,Purpose purpose,Instant expiresAt){this.user=user;this.tokenHash=hash;this.purpose=purpose;this.expiresAt=expiresAt;}
    public Long getId(){return id;} public com.nextstop.user.AppUser getUser(){return user;} public String getTokenHash(){return tokenHash;} public Purpose getPurpose(){return purpose;} public Instant getExpiresAt(){return expiresAt;} public short getAttempts(){return attempts;} public Instant getConsumedAt(){return consumedAt;}
    public boolean isExpired(Instant now){return !expiresAt.isAfter(now);} public boolean isConsumed(){return consumedAt!=null;} public void consume(Instant now){consumedAt=now;} public void failAttempt(){attempts++;}
}
