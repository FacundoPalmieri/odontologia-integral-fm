package com.odontologiaintegralfm.feature.consultation.treatmentinstance.repository;

import com.odontologiaintegralfm.feature.consultation.treatmentinstance.model.TreatmentInstanceHistory;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface ITreatmentInstanceHistoryRepository extends JpaRepository<TreatmentInstanceHistory, Long> {

    /**
     * Filas vivas de varios tratamientos, de cualquier consulta; el {@code @Where(enabled = true)} de la entidad oculta las dadas de baja
     * (REQ-021, D-28). Trae la {@code consultationInstance} de cada fila porque su {@code createdAt} es el ancla de la ventana (D-03).
     */
    @EntityGraph(attributePaths = "consultationInstance")
    List<TreatmentInstanceHistory> findByTreatmentInstanceIdIn(Collection<Long> treatmentInstanceIds);

    /**
     * Filas deshabilitadas de esta consulta para varios tratamientos. Es nativa porque el {@code @Where(enabled = true)}
     * de la entidad las oculta; está acotada a este caso (REQ-021, D-28, ADR-0020).
     */
    @Query(value = """
     SELECT *
     FROM treatments_instances_history
     WHERE enabled = false
     AND consultation_instance_id = :consultationInstanceId
     AND treatment_instance_id IN (:treatmentInstanceIds)
     """, nativeQuery = true)
    List<TreatmentInstanceHistory> findDisabledByConsultationInstanceIdAndTreatmentInstanceIdIn(
            @Param("consultationInstanceId") Long consultationInstanceId,
            @Param("treatmentInstanceIds") Collection<Long> treatmentInstanceIds);
}
