package com.nextstop.rail;

import java.time.LocalTime;
import java.time.LocalDate;

public record TrainView(int trainNo,String name,String source,String destination,LocalDate serviceDate,LocalTime departureTime,LocalTime arrivalTime,String statusType,String remark,ClassView[] classes) {
 public record ClassView(String code,int totalSeats,int confirmed,int waiting,long fareMinor,int availableSeats){}
}
