package com.odontologiaintegralfm.feature.consultation.consultation.repository;


import com.odontologiaintegralfm.feature.consultation.consultation.enums.ConsultationStatusType;
import com.odontologiaintegralfm.feature.consultation.consultation.model.Consultation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface IConsultationRepository extends JpaRepository<Consultation, Long> {

    boolean existsByAppointmentId(Long appointmentId);

    /**
     * Hay una consulta del paciente en ese estado con id mayor que {@code consultationId} (REQ-021, D-02): una consulta
     * posterior en atención impide corregir la instancia.
     */
    boolean existsByPatientIdAndStatusAndIdGreaterThan(Long patientId, ConsultationStatusType status, Long consultationId);

    @Query("SELECT c FROM Consultation c " +
            "JOIN FETCH c.patient pat JOIN FETCH pat.person " +
            "JOIN FETCH c.dentist den JOIN FETCH den.person " +
            "WHERE c.appointment.date >= :startOfDay AND c.appointment.date < :endOfDay")
    List<Consultation> findAllByDate(@Param("startOfDay") LocalDateTime startOfDay,
                                     @Param("endOfDay") LocalDateTime endOfDay);

    @Query("SELECT c FROM Consultation c " +
            "JOIN FETCH c.appointment " +
            "JOIN FETCH c.dentist den JOIN FETCH den.person " +
            "WHERE c.patient.id = :idPatient ORDER BY c.id DESC")
    List<Consultation> findByPatientIdOrderByIdDesc(@Param("idPatient") Long idPatient);
}
