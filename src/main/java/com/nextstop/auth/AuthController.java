package com.nextstop.auth;

import com.nextstop.security.LoginAttemptLimiter;
import com.nextstop.user.*;
import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.http.*;
import org.springframework.security.authentication.*;
import org.springframework.security.core.*;
import org.springframework.security.core.context.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DataIntegrityViolationException;

@RestController @RequestMapping("/api/auth")
public class AuthController {
    private final UserRepository users;private final PasswordEncoder passwords;private final AuthenticationManager auth;private final LoginAttemptLimiter limiter;private final SecurityContextRepository contexts;private final VerificationService verification;
    public AuthController(UserRepository users,PasswordEncoder passwords,AuthenticationManager auth,LoginAttemptLimiter limiter,VerificationService verification){this.users=users;this.passwords=passwords;this.auth=auth;this.limiter=limiter;this.verification=verification;this.contexts=new org.springframework.security.web.context.HttpSessionSecurityContextRepository();}
    public record RegisterRequest(@NotBlank @Pattern(regexp="[A-Za-z0-9_.-]{3,40}") String username,@NotBlank @Email @Size(max=254) String email,@NotBlank @Pattern(regexp="\\+[1-9][0-9]{7,14}") String phone,@NotBlank @Size(min=12,max=72) String password){}
    public record VerifyPhoneRequest(@NotBlank @Pattern(regexp="[A-Za-z0-9_.-]{3,40}") String username,@NotBlank @Pattern(regexp="[0-9]{6}") String code){}
    public record EmailRequest(@NotBlank @Email @Size(max=254) String email){}
    public record VerifyEmailRequest(@NotBlank @Size(max=256) String token){}
    public record ResetPasswordRequest(@NotBlank @Size(max=256) String token,@NotBlank @Size(min=12,max=72) String newPassword){}
    public record LoginRequest(@NotBlank @Size(max=40) String username,@NotBlank @Size(max=72) String password){}
    public record PasswordRequest(@NotBlank String currentPassword,@NotBlank @Size(min=12,max=72) String newPassword){}
    public record ProfileRequest(@Size(max=100) String displayName,@Pattern(regexp="(?:|\\+[1-9][0-9]{7,14})") String phone){}
    @GetMapping("/csrf") public Map<String,String> csrf(CsrfToken token){return Map.of("token",token.getToken(),"headerName",token.getHeaderName());}
    @PostMapping("/register") public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest r,HttpServletRequest request){
        String registrationKey="register:"+request.getRemoteAddr();if(!limiter.allow(registrationKey))throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"Too many account requests. Try again in 15 minutes.");limiter.failed(registrationKey);
        if(r.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Password must be no more than 72 UTF-8 bytes.");
        String username=r.username().trim().toLowerCase(Locale.ROOT),email=r.email().trim().toLowerCase(Locale.ROOT);
        String phone=r.phone().replaceAll("[^+0-9]","");
        if(users.existsByUsernameIgnoreCase(username)||users.existsByEmailIgnoreCase(email)||users.existsByPhone(phone))throw new ResponseStatusException(HttpStatus.CONFLICT,"That username, email, or phone number is already registered.");
        AppUser u;try{u=users.saveAndFlush(new AppUser(username,email,passwords.encode(r.password()),Role.CUSTOMER,phone,true,true));}
        catch(DataIntegrityViolationException ex){throw new ResponseStatusException(HttpStatus.CONFLICT,"That username, email, or phone number is already registered.");}
        return ResponseEntity.status(201).body(Map.of("message","Account created. You can now sign in."));
    }
    @PostMapping("/verify-email") public ResponseEntity<Void> verifyEmail(@Valid @RequestBody VerifyEmailRequest r){verification.verifyEmail(r.token());return ResponseEntity.noContent().build();}
    @PostMapping("/verify-phone") public ResponseEntity<Void> verifyPhone(@Valid @RequestBody VerifyPhoneRequest r,HttpServletRequest request){String key="phone-verify:"+request.getRemoteAddr()+":"+r.username().toLowerCase(Locale.ROOT);if(!limiter.allow(key))throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"Too many verification attempts. Try again in 15 minutes.");try{verification.verifyPhone(r.username(),r.code());limiter.succeeded(key);return ResponseEntity.noContent().build();}catch(RuntimeException ex){limiter.failed(key);throw ex;}}
    @PostMapping("/resend-phone-verification") public Map<String,Object> resendPhone(@Valid @RequestBody Map<String,String> r,HttpServletRequest request){String key="phone-resend:"+request.getRemoteAddr();if(!limiter.allow(key))throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"Too many verification requests. Try again in 15 minutes.");limiter.failed(key);return verification.resendPhone(r.getOrDefault("username",""));}
    @PostMapping("/resend-verification") public Map<String,Object> resend(@Valid @RequestBody EmailRequest r,HttpServletRequest request){String key="email-resend:"+request.getRemoteAddr();if(!limiter.allow(key))throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"Too many verification requests. Try again in 15 minutes.");limiter.failed(key);return verification.resend(r.email());}
    @PostMapping("/forgot-password") public Map<String,Object> forgot(@Valid @RequestBody EmailRequest r,HttpServletRequest request){String key="password-reset:"+request.getRemoteAddr();if(!limiter.allow(key))throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"Too many password reset requests. Try again in 15 minutes.");limiter.failed(key);return verification.resetRequest(r.email());}
    @PostMapping("/reset-password") public ResponseEntity<Void> reset(@Valid @RequestBody ResetPasswordRequest r){if(r.newPassword().getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Password must be no more than 72 UTF-8 bytes.");verification.resetPassword(r.token(),passwords.encode(r.newPassword()));return ResponseEntity.noContent().build();}
    @PostMapping("/login") public ResponseEntity<?> login(@Valid @RequestBody LoginRequest r,HttpServletRequest request,HttpServletResponse response){
        String key=request.getRemoteAddr()+":"+r.username().toLowerCase(Locale.ROOT);if(!limiter.allow(key))throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"Too many login attempts. Try again in 15 minutes.");
        try{Authentication a=auth.authenticate(new UsernamePasswordAuthenticationToken(r.username().trim().toLowerCase(Locale.ROOT),r.password()));
          SecurityContext context=SecurityContextHolder.createEmptyContext();context.setAuthentication(a);SecurityContextHolder.setContext(context);request.getSession(true);request.changeSessionId();contexts.saveContext(context,request,response);limiter.succeeded(key);
          return ResponseEntity.ok(profile(users.findByUsernameIgnoreCase(a.getName()).orElseThrow()));
        }catch(AuthenticationException ex){limiter.failed(key);throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid username or password.");}
    }
    @GetMapping("/me") public Map<String,Object> me(@AuthenticationPrincipal UserDetails details){return profile(users.findByUsernameIgnoreCase(details.getUsername()).orElseThrow());}
    @PostMapping("/password") public ResponseEntity<?> changePassword(@AuthenticationPrincipal UserDetails details,@Valid @RequestBody PasswordRequest request){
        if(request.newPassword().getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Password must be no more than 72 UTF-8 bytes.");
        AppUser user=users.findByUsernameIgnoreCase(details.getUsername()).orElseThrow();if(!passwords.matches(request.currentPassword(),user.getPasswordHash()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Current password is incorrect.");user.setPasswordHash(passwords.encode(request.newPassword()));users.save(user);return ResponseEntity.noContent().build();
    }
    @PutMapping("/profile") public ResponseEntity<?> updateProfile(@AuthenticationPrincipal UserDetails details,@Valid @RequestBody ProfileRequest request){
        AppUser user=users.findByUsernameIgnoreCase(details.getUsername()).orElseThrow();
        user.updateProfile(request.displayName()==null?"":request.displayName().trim(),request.phone()==null?"":request.phone().replaceAll("[^+0-9]",""));
        try{users.saveAndFlush(user);}catch(DataIntegrityViolationException ex){throw new ResponseStatusException(HttpStatus.CONFLICT,"That phone number is already associated with another account.");}return ResponseEntity.ok(profile(user));
    }
    @PostMapping("/logout") public ResponseEntity<?> logout(HttpServletRequest request,HttpServletResponse response){var session=request.getSession(false);if(session!=null)session.invalidate();SecurityContextHolder.clearContext();return ResponseEntity.noContent().build();}
    private Map<String,Object> profile(AppUser user){Map<String,Object> result=new HashMap<>();result.put("username",user.getUsername());result.put("email",user.getEmail());result.put("displayName",user.getDisplayName());result.put("phone",user.getPhone()==null?"":user.getPhone());result.put("emailVerified",user.isEmailVerified());result.put("phoneVerified",user.isPhoneVerified());result.put("role",user.getRole().name());return result;}
}
