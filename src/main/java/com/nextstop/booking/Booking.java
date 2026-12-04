package com.nextstop.booking;

import com.nextstop.rail.Train;
import com.nextstop.user.AppUser;
import jakarta.persistence.*;
import java.time.*;

@Entity @Table(name="booking", uniqueConstraints={@UniqueConstraint(name="uq_booking_seat",columnNames={"train_no","journey_date","class_code","seat_no"}),@UniqueConstraint(name="uq_booking_pnr",columnNames={"pnr"})}, indexes=@Index(name="ix_booking_queue",columnList="train_no,journey_date,class_code,status,created_at"))
public class Booking {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false,length=24) private String pnr;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="customer_id") private AppUser customer;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="train_no") private Train train;
    @Column(name="journey_date",nullable=false) private LocalDate journeyDate;
    @Column(name="class_code",nullable=false,length=24) private String classCode;
    @Column(name="seat_no") private Integer seatNo;
    @Column(name="passenger_name",nullable=false,length=100) private String passengerName;
    @Column(name="passenger_age",nullable=false) private int passengerAge;
    @Column(name="passenger_gender",nullable=false,length=20) private String passengerGender;
    @Column(name="passenger_phone",nullable=false,length=24) private String passengerPhone;
    @Column(name="fare_minor",nullable=false) private long fareMinor;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private BookingStatus status;
    @Column(nullable=false,updatable=false) private Instant createdAt=Instant.now();
    protected Booking(){}
    public Booking(String pnr,AppUser customer,Train train,LocalDate date,String classCode,Integer seat,String name,int age,String gender,String phone,long fare,BookingStatus status){
        this.pnr=pnr;this.customer=customer;this.train=train;this.journeyDate=date;this.classCode=classCode;this.seatNo=seat;this.passengerName=name;this.passengerAge=age;this.passengerGender=gender;this.passengerPhone=phone;this.fareMinor=fare;this.status=status;
    }
    public Long getId(){return id;} public String getPnr(){return pnr;} public AppUser getCustomer(){return customer;} public Train getTrain(){return train;}
    public LocalDate getJourneyDate(){return journeyDate;} public String getClassCode(){return classCode;} public Integer getSeatNo(){return seatNo;}
    public String getPassengerName(){return passengerName;} public int getPassengerAge(){return passengerAge;} public String getPassengerGender(){return passengerGender;}
    public String getPassengerPhone(){return passengerPhone;} public long getFareMinor(){return fareMinor;} public BookingStatus getStatus(){return status;} public Instant getCreatedAt(){return createdAt;}
    public void confirm(int seat){seatNo=seat;status=BookingStatus.CONFIRMED;} public void cancel(){status=BookingStatus.CANCELLED;seatNo=null;}
}
