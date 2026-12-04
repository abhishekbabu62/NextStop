package com.nextstop.admin;

import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="system_setting")
public class SystemSetting {
    @Id @Column(name="setting_key",length=80) private String key;
    @Column(name="setting_value",nullable=false,length=2000) private String value;
    @Column(name="updated_at",nullable=false) private Instant updatedAt=Instant.now();
    protected SystemSetting(){}
    public SystemSetting(String key,String value){this.key=key;this.value=value;}
    public String getKey(){return key;} public String getValue(){return value;} public void setValue(String value){this.value=value;this.updatedAt=Instant.now();}
}
