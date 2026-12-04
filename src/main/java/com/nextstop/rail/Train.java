package com.nextstop.rail;

import jakarta.persistence.*;
import java.time.LocalTime;
import java.time.LocalDate;

@Entity @Table(name="train")
public class Train {
    @Id private Integer trainNo;
    @Column(nullable=false,length=120) private String name;
    @Column(nullable=false,length=120) private String source;
    @Column(nullable=false,length=120) private String destination;
    @Column(name="service_date",nullable=false) private LocalDate serviceDate;
    @Column(name="departure_time",nullable=false) private LocalTime departureTime;
    @Column(name="arrival_time",nullable=false) private LocalTime arrivalTime;
    @Column(name="status_type",nullable=false,length=20) private String statusType="on-time";
    @Column(nullable=false,length=500) private String remark="";
    @Column(nullable=false) private boolean active=true;
    protected Train(){}
    public Train(int no,String name,String source,String destination,LocalDate serviceDate,LocalTime departure,LocalTime arrival,String remark,String status){
        this.trainNo=no;this.name=name;this.source=source;this.destination=destination;this.serviceDate=serviceDate;this.departureTime=departure;this.arrivalTime=arrival;this.remark=remark;this.statusType=status;
    }
    public Integer getTrainNo(){return trainNo;} public String getName(){return name;} public String getSource(){return source;}
    public String getDestination(){return destination;} public LocalDate getServiceDate(){return serviceDate;} public LocalTime getDepartureTime(){return departureTime;} public LocalTime getArrivalTime(){return arrivalTime;}
    public String getStatusType(){return statusType;} public String getRemark(){return remark;} public boolean isActive(){return active;}
    public void update(String name,String source,String destination,LocalDate serviceDate,LocalTime departure,LocalTime arrival,String remark,String status){
        this.name=name;this.source=source;this.destination=destination;this.serviceDate=serviceDate;this.departureTime=departure;this.arrivalTime=arrival;this.remark=remark;this.statusType=status;
    }
    public void deactivate(){active=false;} public void activate(){active=true;} public void setRemark(String remark,String status){this.remark=remark;this.statusType=status;}
}
