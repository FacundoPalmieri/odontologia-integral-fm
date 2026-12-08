package com.odontologiaintegralfm.feature.consultation.payment.repository;

import com.odontologiaintegralfm.feature.consultation.payment.model.PaymentDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

@Repository
public interface IPaymentDetailRepository extends JpaRepository<PaymentDetail, Long> {

    @Query("""
            SELECT COALESCE(SUM(pd.amount), 0)
            FROM PaymentDetail pd
            WHERE pd.prestationInstance.id = :prestationInstanceId
    """)
    BigDecimal sumAmountByPrestationInstanceId(@Param("prestationInstanceId") Long prestationInstanceId);

    /** De las prestaciones pedidas, los ids de las que tienen algún {@code PaymentDetail}, sin repetir; una sola consulta para todas (REQ-021, D-13, T-08). */
    @Query("""
            SELECT DISTINCT pd.prestationInstance.id
            FROM PaymentDetail pd
            WHERE pd.prestationInstance.id IN :prestationInstanceIds
    """)
    List<Long> findPrestationInstanceIdsWithPayment(@Param("prestationInstanceIds") Collection<Long> prestationInstanceIds);

    boolean existsByPrestationInstanceIdAndAmountAndCreatedAtAfter(Long prestationInstanceId, BigDecimal amount, LocalDateTime threshold);
}
