package com.xishi.helper.repository;

import com.xishi.helper.entity.SmsVerificationCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SmsVerificationCodeRepository extends JpaRepository<SmsVerificationCode, Long> {
    Optional<SmsVerificationCode> findTopByPhoneAndPurposeOrderByCreatedAtDesc(String phone, String purpose);

    Optional<SmsVerificationCode> findTopByPhoneAndPurposeAndConsumedFalseOrderByCreatedAtDesc(
            String phone,
            String purpose);
}
