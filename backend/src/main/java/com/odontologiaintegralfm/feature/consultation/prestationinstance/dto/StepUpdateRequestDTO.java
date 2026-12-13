package com.odontologiaintegralfm.feature.consultation.prestationinstance.dto;

import com.odontologiaintegralfm.feature.consultation.prestationinstance.enums.PrestationStepStatus;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

/**
 * Step de una prestación en el update: con id corrige un step existente (estado o baja); con stepId nace uno nuevo
 * del catálogo (D-10, D-33).
 */
public record StepUpdateRequestDTO(
        Long id,
        Long stepId,
        @NotNull(message = "stepUpdateRequestDTO.status.empty")
        PrestationStepStatus status,
        @NotNull(message = "stepUpdateRequestDTO.enabled.empty")
        Boolean enabled
) {

    @AssertTrue(message = "stepUpdateRequestDTO.idXorStepId")
    public boolean isIdXorStepId() {
        return (id != null) != (stepId != null);
    }

    /** Un step nuevo no puede venir dado de baja: sería alta y baja a la vez. */
    @AssertTrue(message = "stepUpdateRequestDTO.newNotDisabled")
    public boolean isNewNotDisabled() {
        return id != null || !Boolean.FALSE.equals(enabled);
    }
}
