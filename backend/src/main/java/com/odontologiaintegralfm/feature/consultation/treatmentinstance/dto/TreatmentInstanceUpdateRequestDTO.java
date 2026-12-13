package com.odontologiaintegralfm.feature.consultation.treatmentinstance.dto;

import com.odontologiaintegralfm.feature.consultation.scope.dto.ScopeRequestDTO;
import com.odontologiaintegralfm.feature.consultation.treatment.enums.TreatmentConditionType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

/**
 * Ítem de treatmentInstance[] del update: con id corrige un tratamiento existente; sin id nace uno nuevo.
 * {@code treatmentCondition} es opcional: solo la declara el front cuando no se puede derivar (D-09, D-17, D-31).
 */
public record TreatmentInstanceUpdateRequestDTO(
        Long id,
        String tempId,
        @Valid ScopeRequestDTO scope,
        @NotNull(message = "treatmentInstanceUpdateRequestDTO.treatmentId.empty")
        Long treatmentId,
        TreatmentConditionType treatmentCondition,
        @NotNull(message = "treatmentInstanceUpdateRequestDTO.enabled.empty")
        Boolean enabled
) {

    /** Un ítem nuevo no puede venir dado de baja: sería alta y baja a la vez. */
    @AssertTrue(message = "treatmentInstanceUpdateRequestDTO.newNotDisabled")
    public boolean isNewNotDisabled() {
        return id != null || !Boolean.FALSE.equals(enabled);
    }

    /** Un tratamiento dado de baja no declara condición. */
    @AssertTrue(message = "treatmentInstanceUpdateRequestDTO.disabledWithoutCondition")
    public boolean isDisabledWithoutCondition() {
        return !Boolean.FALSE.equals(enabled) || treatmentCondition == null;
    }

    @AssertTrue(message = "treatmentInstanceUpdateRequestDTO.newHasScope")
    public boolean isNewHasScope() {
        return id != null || hasLocation();
    }

    @AssertTrue(message = "treatmentInstanceUpdateRequestDTO.existingHasScope")
    public boolean isExistingHasScope() {
        return id == null || hasLocation();
    }

    @AssertTrue(message = "treatmentInstanceUpdateRequestDTO.newConditionAllowed")
    public boolean isNewConditionAllowed() {
        return id != null
                || treatmentCondition == null
                || treatmentCondition == TreatmentConditionType.REQUIRED
                || treatmentCondition == TreatmentConditionType.PREEXISTING;
    }

    private boolean hasLocation() {
        return scope != null && scope.hasAnyLocation();
    }
}
