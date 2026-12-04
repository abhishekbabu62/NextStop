package com.nextstop.admin;

import com.nextstop.booking.*;
import com.nextstop.rail.*;
import com.nextstop.user.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

@RestController @RequestMapping("/api/admin")
public class AdminController {
 private final TrainService trains;private final BookingService bookings;private final UserRepository users;private final AdminAuditRepository audits;private final SystemSettingRepository settings;private final PasswordEncoder passwords;
 public AdminController(TrainService t,BookingService b,UserRepository u,AdminAuditRepository a,SystemSettingRepository s,PasswordEncoder p){trains=t;bookings=b;users=u;audits=a;settings=s;passwords=p;}
 public record AdminAccountRequest(@NotBlank @Pattern(regexp="[A-Za-z0-9_.-]{3,40}")String username,@NotBlank @Email @Size(max=254)String email,@NotBlank @Size(min=12,max=72)String password,@NotNull Role role){}
 public record RoleChangeRequest(@NotNull Role role,boolean enabled){}
 public record NoticeRequest(@NotBlank @Size(max=500)String remark,@NotBlank @Pattern(regexp="on-time|delayed|cancelled")String statusType){}
 public record SiteNoticeRequest(@NotBlank @Size(max=500)String notice){}
 public record ScheduleBackup(@NotEmpty @Size(max=500) java.util.List<@Valid TrainRequest> trains){}
 @GetMapping("/trains") public List<TrainView> trains(){return trains.adminList(java.time.LocalDate.now());}
 @GetMapping("/trains/export") public Map<String,Object> exportTrains(){return Map.of("schemaVersion",1,"trains",trains.adminList(java.time.LocalDate.now()));}
 @PostMapping("/trains/import") public ResponseEntity<Void> importTrains(@Valid @RequestBody ScheduleBackup backup,@AuthenticationPrincipal UserDetails u){trains.importSchedule(backup.trains(),actor(u));return ResponseEntity.noContent().build();}
 @PostMapping("/trains") public TrainView create(@Valid @RequestBody TrainRequest r,@AuthenticationPrincipal UserDetails u){return trains.create(r,actor(u));}
 @PutMapping("/trains/{id}") public TrainView update(@PathVariable int id,@Valid @RequestBody TrainRequest r,@AuthenticationPrincipal UserDetails u){return trains.update(id,r,actor(u));}
 @DeleteMapping("/trains/{id}") public ResponseEntity<Void> delete(@PathVariable int id,@AuthenticationPrincipal UserDetails u){trains.delete(id,actor(u));return ResponseEntity.noContent().build();}
 @DeleteMapping("/trains/{id}/delete") public ResponseEntity<Void> permanentlyDeleteTrain(@PathVariable int id,@AuthenticationPrincipal UserDetails u){trains.permanentlyDelete(id,actor(u));return ResponseEntity.noContent().build();}
 @Transactional @PutMapping("/trains/{id}/status") public Map<String,Object> status(@PathVariable int id,@Valid @RequestBody NoticeRequest r,@AuthenticationPrincipal UserDetails u){trains.notice(id,r.remark(),r.statusType(),actor(u));if("cancelled".equals(r.statusType()))return bookings.cancelAllForCancelledTrain(id,u.getUsername());return Map.of("trainNo",id,"status",r.statusType());}
 @GetMapping("/bookings") public List<BookingView> bookings(){return bookings.all();}
 @PostMapping("/bookings/{pnr}/cancel") public Map<String,Object> cancel(@PathVariable String pnr,@AuthenticationPrincipal UserDetails u){return bookings.cancelAdmin(pnr,u.getUsername());}
 @PostMapping("/bookings/cancel-train/{trainNo}") public Map<String,Object> cancelTrainBookings(@PathVariable int trainNo,@AuthenticationPrincipal UserDetails u){return bookings.cancelSelectedTrain(trainNo,u.getUsername());}
 @GetMapping("/cancellations") public List<Map<String,Object>> cancellations(){return bookings.cancellations();}
 public record RefundStatusRequest(@NotBlank @Pattern(regexp="INITIATED|COMPLETED")String status){}
 @PutMapping("/refunds/{id}") public Map<String,Object> refundStatus(@PathVariable long id,@Valid @RequestBody RefundStatusRequest r,@AuthenticationPrincipal UserDetails u){return bookings.updateRefundStatus(id,r.status(),u.getUsername());}
 @GetMapping("/activity") public List<Map<String,Object>> activity(){return audits.findTop200ByOrderByCreatedAtDesc().stream().map(a->Map.<String,Object>of("id",a.getId(),"actor",a.getActor()==null?"system":a.getActor().getUsername(),"action",a.getAction(),"entityType",a.getEntityType(),"entityId",a.getEntityId()==null?"":a.getEntityId(),"details",a.getDetails(),"createdAt",a.getCreatedAt())).toList();}
 @GetMapping("/settings") public Map<String,String> settings(){Map<String,String> m=new HashMap<>();settings.findAll().forEach(s->m.put(s.getKey(),s.getValue()));return m;}
 @PutMapping("/settings/notice") public ResponseEntity<Void> notice(@Valid @RequestBody SiteNoticeRequest r,@AuthenticationPrincipal UserDetails u){set("site_notice",r.notice());audits.save(new AdminAudit(actor(u),"SITE_NOTICE_UPDATED","SETTING","site_notice","Site notice changed"));return ResponseEntity.noContent().build();}
 @PostMapping("/accounts") public ResponseEntity<?> createAdmin(@Valid @RequestBody AdminAccountRequest r,@AuthenticationPrincipal UserDetails u){AppUser actor=actor(u);if(actor.getRole()!=Role.SUPER_ADMIN)throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Only a super administrator may create staff accounts.");if(r.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Password must be no more than 72 UTF-8 bytes.");String name=r.username().toLowerCase(Locale.ROOT),email=r.email().toLowerCase(Locale.ROOT);if(r.role()==Role.CUSTOMER)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Choose an administrative role.");if(users.existsByUsernameIgnoreCase(name)||users.existsByEmailIgnoreCase(email))throw new ResponseStatusException(HttpStatus.CONFLICT,"Username or email already exists.");AppUser created=users.save(new AppUser(name,email,passwords.encode(r.password()),r.role()));audits.save(new AdminAudit(actor,"STAFF_ACCOUNT_CREATED","USER",created.getId().toString(),created.getRole().name()));return ResponseEntity.status(201).body(Map.of("username",created.getUsername(),"email",created.getEmail(),"role",created.getRole()));}
 @GetMapping("/accounts") public List<Map<String,Object>> accounts(){return users.findAll().stream().filter(x->x.getRole()!=Role.CUSTOMER).map(x->Map.<String,Object>of("username",x.getUsername(),"email",x.getEmail(),"role",x.getRole(),"enabled",x.isEnabled())).toList();}
 @PutMapping("/accounts/{username}") public ResponseEntity<Void> changeAccount(@PathVariable String username,@Valid @RequestBody RoleChangeRequest r,@AuthenticationPrincipal UserDetails u){AppUser actor=actor(u);if(actor.getRole()!=Role.SUPER_ADMIN)throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Only a super administrator may manage staff roles.");AppUser target=users.findByUsernameIgnoreCase(username).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Staff account not found."));if(target.getId().equals(actor.getId())&&!r.enabled())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"You cannot disable your own account.");if(target.getRole()==Role.SUPER_ADMIN&&(!r.enabled()||r.role()!=Role.SUPER_ADMIN)&&users.findAll().stream().filter(x->x.getRole()==Role.SUPER_ADMIN&&x.isEnabled()).count()<=1)throw new ResponseStatusException(HttpStatus.CONFLICT,"At least one enabled super administrator must remain.");target.setRole(r.role());target.setEnabled(r.enabled());users.save(target);audits.save(new AdminAudit(actor,"STAFF_ROLE_CHANGED","USER",target.getId().toString(),r.role()+"; enabled="+r.enabled()));return ResponseEntity.noContent().build();}
 private AppUser actor(UserDetails d){return users.findByUsernameIgnoreCase(d.getUsername()).orElseThrow();}
 private void set(String key,String value){settings.findById(key).ifPresentOrElse(s->{s.setValue(value);settings.save(s);},()->settings.save(new SystemSetting(key,value)));}
}
