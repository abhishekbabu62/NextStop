package com.nextstop.rail;

import java.time.LocalDate;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/trains")
public class PublicTrainController {
 private final TrainService service;
 public PublicTrainController(TrainService service){this.service=service;}
 @GetMapping public List<TrainView> search(@RequestParam(required=false)String from,@RequestParam(required=false)String to,@RequestParam(required=false)LocalDate date,@RequestParam(required=false)String travelClass){return service.search(from,to,date==null?LocalDate.now():date,travelClass);}
}
