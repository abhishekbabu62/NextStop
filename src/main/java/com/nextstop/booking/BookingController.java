package com.nextstop.booking;

import jakarta.validation.Valid;
import java.util.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api")
public class BookingController {
 private final BookingService service;
 public BookingController(BookingService service){this.service=service;}
 @PostMapping("/bookings") public BookingView book(@Valid @RequestBody BookingRequest request,@AuthenticationPrincipal UserDetails user){return service.book(request,user.getUsername());}
 @GetMapping("/customer/bookings") public List<BookingView> mine(@AuthenticationPrincipal UserDetails user){return service.mine(user.getUsername());}
 @GetMapping("/customer/bookings/{pnr}") public BookingView findMine(@PathVariable String pnr,@AuthenticationPrincipal UserDetails user){return service.findMine(pnr,user.getUsername());}
 @PostMapping("/customer/bookings/{pnr}/cancel") public Map<String,Object> cancel(@PathVariable String pnr,@AuthenticationPrincipal UserDetails user){return service.cancelMine(pnr,user.getUsername());}
}
