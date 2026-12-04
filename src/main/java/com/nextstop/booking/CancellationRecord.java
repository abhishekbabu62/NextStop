package com.nextstop.booking;

import com.nextstop.user.AppUser;
import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="cancellation_record")
public class CancellationRecord {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="booking_id") private Booking booking;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="cancelled_by") private AppUser cancelledBy;
    @Column(name="cancelled_at",nullable=false) private Instant cancelledAt=Instant.now();
    @Column(name="refund_minor",nullable=false) private long refundMinor;
    @Column(name="refund_percent",nullable=false) private short refundPercent;
    @Column(name="refund_status",nullable=false,length=20) private String refundStatus;
    @Column(name="cancellation_reason",nullable=false,length=32) private String cancellationReason;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="promoted_booking_id") private Booking promotedBooking;
    protected CancellationRecord(){}
    public CancellationRecord(Booking booking,AppUser user,long refund,int percent,String status,String reason,Booking promoted){this.booking=booking;this.cancelledBy=user;this.refundMinor=refund;this.refundPercent=(short)percent;this.refundStatus=status;this.cancellationReason=reason;this.promotedBooking=promoted;}
    public Long getId(){return id;} public Booking getBooking(){return booking;} public AppUser getCancelledBy(){return cancelledBy;} public Instant getCancelledAt(){return cancelledAt;} public long getRefundMinor(){return refundMinor;} public int getRefundPercent(){return refundPercent;} public String getRefundStatus(){return refundStatus;} public String getCancellationReason(){return cancellationReason;} public Booking getPromotedBooking(){return promotedBooking;} public void updateRefundStatus(String status){refundStatus=status;}
}
