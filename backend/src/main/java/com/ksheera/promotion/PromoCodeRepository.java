package com.ksheera.promotion;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PromoCodeRepository extends JpaRepository<PromoCode, UUID> {
    Optional<PromoCode> findByCodeIgnoreCase(String code);
    List<PromoCode> findByActiveTrue();

    /** Atomic, race-free redemption: increments only while under the usage limit. */
    @Modifying
    @Query("UPDATE PromoCode p SET p.timesUsed = p.timesUsed + 1 " +
           "WHERE LOWER(p.code) = LOWER(:code) AND (p.usageLimit IS NULL OR p.timesUsed < p.usageLimit)")
    int incrementUsage(String code);
}
