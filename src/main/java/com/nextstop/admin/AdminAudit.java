package com.nextstop.admin;

import com.nextstop.user.AppUser;
import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="admin_audit",indexes=@Index(name="ix_admin_audit_time",columnList="created_at"))
public class AdminAudit {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="actor_id") private AppUser actor;
    @Column(nullable=false,length=80) private String action;
    @Column(name="entity_type",nullable=false,length=40) private String entityType;
    @Column(name="entity_id",length=80) private String entityId;
    @Column(nullable=false,length=1000) private String details="";
    @Column(nullable=false,updatable=false) private Instant createdAt=Instant.now();
    protected AdminAudit(){}
    public AdminAudit(AppUser actor,String action,String type,String id,String details){this.actor=actor;this.action=action;this.entityType=type;this.entityId=id;this.details=details==null?"":details;}
    public Long getId(){return id;} public AppUser getActor(){return actor;} public String getAction(){return action;} public String getEntityType(){return entityType;} public String getEntityId(){return entityId;} public String getDetails(){return details;} public Instant getCreatedAt(){return createdAt;}
}
