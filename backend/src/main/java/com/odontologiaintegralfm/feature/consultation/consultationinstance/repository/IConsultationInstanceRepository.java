package com.odontologiaintegralfm.feature.consultation.consultationinstance.repository;

import com.odontologiaintegralfm.feature.consultation.consultationinstance.model.ConsultationInstance;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IConsultationInstanceRepository extends JpaRepository<ConsultationInstance, Long> {

    ConsultationInstance findByConsultationId(Long consultationId);

    List<ConsultationInstance> findByConsultationPatientId(Long patientId);

    /** La última instancia viva del paciente: la de {@code createdAt} más nuevo; con el mismo {@code createdAt}, la de id más alto (REQ-021, D-02). */
    Optional<ConsultationInstance> findFirstByConsultationPatientIdOrderByCreatedAtDescIdDesc(Long patientId);

    /** Busca la instancia con lock pesimista de escritura: dos PUT sobre la misma instancia se serializan (REQ-021, D-41). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT ci FROM ConsultationInstance ci WHERE ci.id = :id")
    Optional<ConsultationInstance> findByIdForUpdate(@Param("id") Long id);

}
