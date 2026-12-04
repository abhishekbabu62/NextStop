package com.nextstop.booking;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalTime;
import java.time.LocalDate;
import java.util.List;

public record TrainRequest(@NotNull @Positive Integer trainNo,@NotBlank @Size(max=120) String name,
 @NotBlank @Size(max=120) String source,@NotBlank @Size(max=120) String destination,
 @NotNull @FutureOrPresent LocalDate serviceDate,@NotNull LocalTime departureTime,@NotNull LocalTime arrivalTime,
 @NotBlank @Pattern(regexp="on-time|delayed|cancelled") String statusType,
 @Size(max=500) String remark,@NotEmpty @Size(max=6) List<@Valid ClassRequest> classes) {
 public record ClassRequest(@NotBlank @Size(max=24) String code,@Min(1) @Max(10000) int totalSeats,@Positive long fareMinor){}
}
