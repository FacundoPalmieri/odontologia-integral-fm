package com.odontologiaintegralfm.feature.consultation.prestationinstance.repository;

import com.odontologiaintegralfm.feature.consultation.prestationinstance.model.PrestationStepInstanceHistory;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface IPrestationStepInstanceHistoryRepository extends JpaRepository<PrestationStepInstanceHistory, Long> {

    /**
     * Filas vivas de varios steps, de cualquier consulta; el {@code @Where(enabled = true)} de la entidad oculta las dadas de baja
     * (REQ-021, D-28). Trae la {@code consultationInstance} de cada fila porque su {@code createdAt} es el ancla de la ventana (D-03).
     */
    @EntityGraph(attributePaths = "consultationInstance")
    List<PrestationStepInstanceHistory> findByPrestationStepInstanceIdIn(Collection<Long> prestationStepInstanceIds);

    /**
     * Filas deshabilitadas de esta consulta para varios steps. Es nativa porque el {@code @Where(enabled = true)} de la
     * entidad las oculta; está acotada a este caso (REQ-021, D-28, ADR-0020).
     */
    @Query(value = """
     SELECT *
     FROM prestations_steps_instances_history
     WHERE enabled = false
     AND consultation_instance_id = :consultationInstanceId
     AND prestation_step_instance_id IN (:stepInstanceIds)
     """, nativeQuery = true)
    List<PrestationStepInstanceHistory> findDisabledByConsultationInstanceIdAndPrestationStepInstanceIdIn(
            @Param("consultationInstanceId") Long consultationInstanceId,
            @Param("stepInstanceIds") Collection<Long> stepInstanceIds);
}
