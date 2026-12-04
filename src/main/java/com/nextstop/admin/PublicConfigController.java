package com.nextstop.admin;

import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/public")
public class PublicConfigController {
 private final SystemSettingRepository settings;
 public PublicConfigController(SystemSettingRepository settings){this.settings=settings;}
 @GetMapping("/config") public Map<String,Object> config(){return Map.of("notice",settings.findById("site_notice").map(SystemSetting::getValue).orElse("Welcome to NextStop."),"refundPercent",Integer.parseInt(settings.findById("cancellation_refund_percent").map(SystemSetting::getValue).orElse("100")),"cutoffHours",Integer.parseInt(settings.findById("cancellation_cutoff_hours").map(SystemSetting::getValue).orElse("0")));}
}
