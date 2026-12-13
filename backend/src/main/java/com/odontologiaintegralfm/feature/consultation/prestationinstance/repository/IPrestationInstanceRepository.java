package com.odontologiaintegralfm.feature.consultation.prestationinstance.repository;

import com.odontologiaintegralfm.feature.consultation.prestationinstance.model.PrestationInstance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface IPrestationInstanceRepository extends JpaRepository<PrestationInstance, Long> {

    /** Todas las prestaciones de un tratamiento, no solo las del request (D-28). */
    List<PrestationInstance> findByTreatmentInstanceId(Long treatmentInstanceId);

    /** Prestaciones IN_PROGRESS del paciente (D-37). */
    @Query("""
     SELECT pi
     FROM PrestationInstance pi
     WHERE pi.patient.id = :patientId
     AND pi.status = com.odontologiaintegralfm.feature.consultation.prestationinstance.enums.PrestationInstanceStatus.IN_PROGRESS
     """)
    List<PrestationInstance> findInProgressByPatientId(@Param("patientId") Long patientId);

    /** Devuelve vacío tanto si el id no existe como si es de otro paciente (D-60, ADR-0027). */
    Optional<PrestationInstance> findByIdAndPatientId(Long id, Long patientId);

    /**
     * Las prestaciones de la lista que son de este paciente, con el tipo, el tratamiento padre y el origen en la misma
     * consulta; una prestación con ubicación propia no tiene padre ni origen, por eso son {@code LEFT JOIN}
     * (REQ-021, D-40, T-02). La que no existe o es de otro paciente no aparece.
     */
    @Query("""
     SELECT pi
     FROM PrestationInstance pi
     JOIN FETCH pi.type
     LEFT JOIN FETCH pi.treatmentInstance
     LEFT JOIN FETCH pi.originTreatmentInstance
     WHERE pi.id IN :ids
     AND pi.patient.id = :patientId
     """)
    List<PrestationInstance> findByIdInAndPatientId(@Param("ids") Collection<Long> ids, @Param("patientId") Long patientId);

    /** Prestaciones vivas de varios tratamientos, con el tipo cargado en la misma consulta (REQ-021, D-19, T-02). */
    @Query("""
     SELECT pi
     FROM PrestationInstance pi
     JOIN FETCH pi.type
     WHERE pi.treatmentInstance.id IN :treatmentInstanceIds
     """)
    List<PrestationInstance> findByTreatmentInstanceIdIn(@Param("treatmentInstanceIds") Collection<Long> treatmentInstanceIds);

    /** Prestaciones vivas que usan alguno de estos tratamientos como origen (REQ-021, D-19). */
    List<PrestationInstance> findByOriginTreatmentInstanceIdIn(Collection<Long> originTreatmentInstanceIds);

    /** Prestaciones habilitadas del paciente, de cualquier estado (D-04, D-07). */
    List<PrestationInstance> findByPatientIdAndEnabledTrue(Long patientId);
}