package com.nextstop.booking;

import java.time.*;

public record BookingView(Long id,String pnr,String username,int trainNo,String trainName,String source,String destination,LocalDate journeyDate,String classCode,Integer seatNo,String passengerName,int passengerAge,String passengerGender,String passengerPhone,long fareMinor,BookingStatus status,Instant createdAt) {
 public static BookingView from(Booking b){var t=b.getTrain();return new BookingView(b.getId(),b.getPnr(),b.getCustomer().getUsername(),t.getTrainNo(),t.getName(),t.getSource(),t.getDestination(),b.getJourneyDate(),b.getClassCode(),b.getSeatNo(),b.getPassengerName(),b.getPassengerAge(),b.getPassengerGender(),b.getPassengerPhone(),b.getFareMinor(),b.getStatus(),b.getCreatedAt());}
}
