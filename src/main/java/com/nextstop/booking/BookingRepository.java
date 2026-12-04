package com.nextstop.booking;

import java.time.LocalDate;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface BookingRepository extends JpaRepository<Booking,Long> {
    List<Booking> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    Optional<Booking> findByPnrIgnoreCase(String pnr);
    boolean existsByPnr(String pnr);
    long countByTrainTrainNo(int trainNo);
    Optional<Booking> findByPnrIgnoreCaseAndCustomerId(String pnr,Long customerId);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select b from Booking b where lower(b.pnr)=lower(:pnr) and b.customer.id=:customerId") Optional<Booking> findLockedByPnrIgnoreCaseAndCustomerId(@Param("pnr") String pnr,@Param("customerId") Long customerId);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select b from Booking b where lower(b.pnr)=lower(:pnr)") Optional<Booking> findLockedByPnrIgnoreCase(@Param("pnr") String pnr);
    List<Booking> findByTrainTrainNoAndJourneyDateAndClassCodeAndStatusOrderByCreatedAtAscIdAsc(int trainNo,LocalDate date,String code,BookingStatus status);
    List<Booking> findByTrainTrainNoAndJourneyDateAndStatusIn(int trainNo,LocalDate date,Collection<BookingStatus> statuses);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select b from Booking b where b.train.trainNo=:train and b.status in :statuses order by b.createdAt,b.id") List<Booking> findLockedByTrainAndStatusIn(@Param("train") int trainNo,@Param("statuses") Collection<BookingStatus> statuses);
    @Query("select b from Booking b where b.train.trainNo=:train and b.journeyDate=:date and b.classCode=:code and b.status='CONFIRMED'") List<Booking> confirmedFor(@Param("train") int train,@Param("date") LocalDate date,@Param("code") String code);
    long countByTrainTrainNoAndJourneyDateAndClassCodeAndStatus(int trainNo,LocalDate date,String classCode,BookingStatus status);
}
