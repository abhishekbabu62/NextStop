package com.nextstop.user;

import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="app_user")
public class AppUser {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false, unique=true, length=40) private String username;
    @Column(nullable=false, unique=true, length=254) private String email;
    @Column(name="display_name", nullable=false, length=100) private String displayName="";
    @Column(name="phone", unique=true, length=24) private String phone;
    @Column(name="email_verified",nullable=false) private boolean emailVerified;
    @Column(name="phone_verified",nullable=false) private boolean phoneVerified;
    @Column(name="password_hash", nullable=false, length=100) private String passwordHash;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=20) private Role role;
    @Column(nullable=false) private boolean enabled=true;
    @Column(nullable=false, updatable=false) private Instant createdAt=Instant.now();

    protected AppUser() { }
    public AppUser(String username,String email,String passwordHash,Role role) { this(username,email,passwordHash,role,null,role!=Role.CUSTOMER,false); }
    public AppUser(String username,String email,String passwordHash,Role role,String phone,boolean emailVerified,boolean phoneVerified) { this.username=username;this.email=email;this.passwordHash=passwordHash;this.role=role;this.phone=phone;this.emailVerified=emailVerified;this.phoneVerified=phoneVerified; }
    public Long getId(){return id;} public String getUsername(){return username;} public String getEmail(){return email;}
    public String getDisplayName(){return displayName;} public String getPhone(){return phone;} public boolean isEmailVerified(){return emailVerified;} public boolean isPhoneVerified(){return phoneVerified;}
    public String getPasswordHash(){return passwordHash;} public Role getRole(){return role;} public boolean isEnabled(){return enabled;}
    public void setPasswordHash(String value){passwordHash=value;} public void setRole(Role value){role=value;} public void setEnabled(boolean value){enabled=value;}
    public void verifyEmail(){emailVerified=true;} public void verifyPhone(){phoneVerified=true;}
    public void updateProfile(String name,String phone){this.displayName=name;if(!java.util.Objects.equals(this.phone,phone)){this.phone=phone;this.phoneVerified=false;}}
}
