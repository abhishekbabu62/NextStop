package com.nextstop.booking;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record BookingRequest(@NotNull @Positive Integer trainNo,
 @NotNull @FutureOrPresent LocalDate journeyDate,
 @NotBlank @Size(max=24) String classCode,
 @NotBlank @Size(min=2,max=100) String passengerName,
 @Min(1) @Max(120) int passengerAge,
 @NotBlank @Pattern(regexp="Male|Female|Other|Prefer not to say") String passengerGender,
 @NotBlank @Pattern(regexp="[+0-9() -]{7,24}") String passengerPhone) { }
