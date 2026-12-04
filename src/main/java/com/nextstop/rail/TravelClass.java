package com.nextstop.rail;

import jakarta.persistence.*;

@Entity @Table(name="travel_class",uniqueConstraints=@UniqueConstraint(columnNames={"train_no","code"}))
public class TravelClass {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="train_no") private Train train;
    @Column(nullable=false,length=24) private String code;
    @Column(nullable=false) private int totalSeats;
    @Column(nullable=false) private long fareMinor;
    protected TravelClass(){}
    public TravelClass(Train train,String code,int seats,long fareMinor){this.train=train;this.code=code;this.totalSeats=seats;this.fareMinor=fareMinor;}
    public Long getId(){return id;} public Train getTrain(){return train;} public String getCode(){return code;} public int getTotalSeats(){return totalSeats;} public long getFareMinor(){return fareMinor;}
    public void update(int seats,long fare){totalSeats=seats;fareMinor=fare;}
}
