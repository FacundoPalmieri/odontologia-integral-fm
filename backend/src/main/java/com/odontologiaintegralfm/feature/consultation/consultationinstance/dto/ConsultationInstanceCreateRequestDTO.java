package com.odontologiaintegralfm.feature.consultation.consultationinstance.dto;

import com.odontologiaintegralfm.feature.consultation.prestationinstance.dto.PrestationInstanceCreateRequestDTO;
import com.odontologiaintegralfm.feature.consultation.treatmentinstance.dto.TreatmentInstanceCreateRequestDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Request del create: tratamientos y prestaciones de la consulta. id presente = existente; ausente = nace ahora (D-21, D-22).
 * null en cualquiera de las dos listas se trata como vacía.
 */
public record ConsultationInstanceCreateRequestDTO(

        @NotNull(message = "consultationInstanceCreateRequestDTO.id.empty")
        Long consultationId,

        String observation,

        List<@NotNull(message = "consultationInstanceCreateRequestDTO.treatmentInstance.nullItem") @Valid TreatmentInstanceCreateRequestDTO> treatmentInstance,

        List<@NotNull(message = "consultationInstanceCreateRequestDTO.prestationInstance.nullItem") @Valid PrestationInstanceCreateRequestDTO> prestationInstance
) {

    @AssertTrue(message = "consultationInstanceCreateRequestDTO.atLeastOneClinicalData")
    public boolean isAtLeastOneClinicalDataPresent() {
        return !(isEmpty(treatmentInstance) && isEmpty(prestationInstance));
    }

    /** Los tempId no nulos de los tratamientos no se repiten (D-23). */
    @AssertTrue(message = "consultationInstanceCreateRequestDTO.tempIdsUnique")
    public boolean isTempIdsUnique() {
        if (treatmentInstance == null) return true;
        Set<String> tempIds = new HashSet<>();
        for (TreatmentInstanceCreateRequestDTO item : treatmentInstance) {
            if (item != null && item.tempId() != null && !tempIds.add(item.tempId())) return false;
        }
        return true;
    }

    /** Los id no nulos no se repiten dentro de cada lista (D-23). */
    @AssertTrue(message = "consultationInstanceCreateRequestDTO.itemIdsUnique")
    public boolean isItemIdsUnique() {
        return noRepeatedIds(treatmentInstance == null ? List.of() : treatmentInstance.stream().filter(Objects::nonNull).map(TreatmentInstanceCreateRequestDTO::id).toList())
                && noRepeatedIds(prestationInstance == null ? List.of() : prestationInstance.stream().filter(Objects::nonNull).map(PrestationInstanceCreateRequestDTO::id).toList());
    }

    /**
     * Un tratamiento nuevo al que apunta el treatmentInstanceRef.tempId de alguna prestación nueva no trae condición:
     * se deriva de sus prestaciones (D-64).
     */
    @AssertTrue(message = "consultationInstanceCreateRequestDTO.referencedNewTreatmentHasNoCondition")
    public boolean isReferencedNewTreatmentHasNoCondition() {
        Set<String> referencedTempIds = referencedTreatmentTempIds();
        return newTreatments().noneMatch(item -> item.treatmentCondition() != null && isReferenced(item, referencedTempIds));
    }

    /**
     * Un tratamiento nuevo que ninguna prestación referencia con treatmentInstanceRef trae su condición; también el
     * que no tiene tempId, porque no se puede referenciar (D-64).
     */
    @AssertTrue(message = "consultationInstanceCreateRequestDTO.unreferencedNewTreatmentHasCondition")
    public boolean isUnreferencedNewTreatmentHasCondition() {
        Set<String> referencedTempIds = referencedTreatmentTempIds();
        return newTreatments().allMatch(item -> item.treatmentCondition() != null || isReferenced(item, referencedTempIds));
    }

    private Stream<TreatmentInstanceCreateRequestDTO> newTreatments() {
        if (treatmentInstance == null) return Stream.empty();
        return treatmentInstance.stream().filter(item -> item != null && item.id() == null);
    }

    /** Los tempId que apuntan a un tratamiento desde el treatmentInstanceRef de una prestación nueva; el origen no cuenta. */
    private Set<String> referencedTreatmentTempIds() {
        if (prestationInstance == null) return Set.of();
        return prestationInstance.stream()
                .filter(item -> item != null && item.id() == null && item.treatmentInstanceRef() != null && item.treatmentInstanceRef().tempId() != null)
                .map(item -> item.treatmentInstanceRef().tempId())
                .collect(Collectors.toSet());
    }

    private static boolean isReferenced(TreatmentInstanceCreateRequestDTO item, Set<String> referencedTempIds) {
        return item.tempId() != null && referencedTempIds.contains(item.tempId());
    }

    private static boolean isEmpty(List<?> list) {
        return list == null || list.isEmpty();
    }

    private static boolean noRepeatedIds(List<Long> ids) {
        Set<Long> seen = new HashSet<>();
        for (Long id : ids) {
            if (id != null && !seen.add(id)) return false;
        }
        return true;
    }
}
