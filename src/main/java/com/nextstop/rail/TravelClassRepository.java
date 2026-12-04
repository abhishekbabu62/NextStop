package com.nextstop.rail;

import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TravelClassRepository extends JpaRepository<TravelClass,Long> {
    List<TravelClass> findByTrainTrainNo(Integer trainNo);
    void deleteByTrainTrainNo(Integer trainNo);
    Optional<TravelClass> findByTrainTrainNoAndCodeIgnoreCase(Integer trainNo,String code);
}
