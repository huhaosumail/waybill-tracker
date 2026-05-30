package com.ximalaya.waybill.repository;

import com.ximalaya.waybill.entity.Waybill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface WaybillRepository extends JpaRepository<Waybill, Long> {

    @Query("SELECT w FROM Waybill w LEFT JOIN FETCH w.nodes WHERE w.trackingNo = :trackingNo")
    Optional<Waybill> findByTrackingNo(@Param("trackingNo") String trackingNo);

    @Query("SELECT DISTINCT w FROM Waybill w LEFT JOIN FETCH w.nodes ORDER BY w.updatedAt DESC")
    List<Waybill> findAllWithNodes();

    @Query("SELECT w FROM Waybill w LEFT JOIN FETCH w.nodes WHERE w.id = :id")
    Optional<Waybill> findByIdWithNodes(@Param("id") Long id);

    boolean existsByTrackingNo(String trackingNo);

    boolean existsByTrackingNoAndIdNot(String trackingNo, Long id);
}
