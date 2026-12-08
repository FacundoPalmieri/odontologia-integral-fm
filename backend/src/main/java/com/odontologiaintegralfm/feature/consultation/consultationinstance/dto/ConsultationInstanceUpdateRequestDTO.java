package com.odontologiaintegralfm.feature.consultation.consultationinstance.dto;

import com.odontologiaintegralfm.feature.consultation.prestationinstance.dto.PrestationInstanceUpdateRequestDTO;
import com.odontologiaintegralfm.feature.consultation.treatmentinstance.dto.TreatmentInstanceUpdateRequestDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Request del update (PUT): viaja el nodo completo que se corrige (ADR-0024). null en cualquiera de las dos listas
 * se trata como vacía (D-30).
 */
public record ConsultationInstanceUpdateRequestDTO(

        @NotBlank(message = "consultationInstanceUpdateRequestDTO.correctionObservation.blank")
        String correctionObservation,

        String observation,

        List<@NotNull(message = "consultationInstanceUpdateRequestDTO.treatmentInstance.nullItem") @Valid TreatmentInstanceUpdateRequestDTO> treatmentInstance,

        List<@NotNull(message = "consultationInstanceUpdateRequestDTO.prestationInstance.nullItem") @Valid PrestationInstanceUpdateRequestDTO> prestationInstance
) {

    /** Los tempId no nulos de los tratamientos no se repiten. */
    @AssertTrue(message = "consultationInstanceUpdateRequestDTO.tempIdsUnique")
    public boolean isTempIdsUnique() {
        if (treatmentInstance == null) return true;
        Set<String> tempIds = new HashSet<>();
        for (TreatmentInstanceUpdateRequestDTO item : treatmentInstance) {
            if (item != null && item.tempId() != null && !tempIds.add(item.tempId())) return false;
        }
        return true;
    }

    /** Los id no nulos no se repiten dentro de cada lista. */
    @AssertTrue(message = "consultationInstanceUpdateRequestDTO.itemIdsUnique")
    public boolean isItemIdsUnique() {
        return noRepeatedIds(treatmentInstance == null ? List.of() : treatmentInstance.stream().filter(Objects::nonNull).map(TreatmentInstanceUpdateRequestDTO::id).toList())
                && noRepeatedIds(prestationInstance == null ? List.of() : prestationInstance.stream().filter(Objects::nonNull).map(PrestationInstanceUpdateRequestDTO::id).toList());
    }

    /**
     * Un tratamiento nuevo al que apunta el treatmentInstanceRef.tempId de alguna prestación con enabled = true no trae
     * condición: se deriva de sus prestaciones (D-07).
     */
    @AssertTrue(message = "consultationInstanceUpdateRequestDTO.referencedNewTreatmentHasNoCondition")
    public boolean isReferencedNewTreatmentHasNoCondition() {
        Set<String> referencedTempIds = referencedTreatmentTempIds();
        return newTreatments().noneMatch(item -> item.treatmentCondition() != null && isReferenced(item, referencedTempIds));
    }

    /**
     * Un tratamiento nuevo que ninguna prestación con enabled = true referencia trae su condición; también el que no
     * tiene tempId, porque no se puede referenciar (D-07).
     */
    @AssertTrue(message = "consultationInstanceUpdateRequestDTO.unreferencedNewTreatmentHasCondition")
    public boolean isUnreferencedNewTreatmentHasCondition() {
        Set<String> referencedTempIds = referencedTreatmentTempIds();
        return newTreatments().allMatch(item -> item.treatmentCondition() != null || isReferenced(item, referencedTempIds));
    }

    private Stream<TreatmentInstanceUpdateRequestDTO> newTreatments() {
        if (treatmentInstance == null) return Stream.empty();
        return treatmentInstance.stream().filter(item -> item != null && item.id() == null);
    }

    /** Los tempId que apuntan a un tratamiento desde el treatmentInstanceRef de una prestación viva; el origen no cuenta. */
    private Set<String> referencedTreatmentTempIds() {
        if (prestationInstance == null) return Set.of();
        return prestationInstance.stream()
                .filter(item -> item != null && Boolean.TRUE.equals(item.enabled())
                        && item.treatmentInstanceRef() != null && item.treatmentInstanceRef().tempId() != null)
                .map(item -> item.treatmentInstanceRef().tempId())
                .collect(Collectors.toSet());
    }

    private static boolean isReferenced(TreatmentInstanceUpdateRequestDTO item, Set<String> referencedTempIds) {
        return item.tempId() != null && referencedTempIds.contains(item.tempId());
    }

    private static boolean noRepeatedIds(List<Long> ids) {
        Set<Long> seen = new HashSet<>();
        for (Long id : ids) {
            if (id != null && !seen.add(id)) return false;
        }
        return true;
    }
}
