package com.odontologiaintegralfm.feature.consultation.prestationinstance.dto;

import com.odontologiaintegralfm.feature.consultation.promotion.enums.DiscountType;
import com.odontologiaintegralfm.feature.consultation.scope.dto.ScopeRequestDTO;
import com.odontologiaintegralfm.feature.consultation.treatmentinstance.dto.TreatmentInstanceRefDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Ítem de prestationInstance[] del update: con id corrige una prestación existente; sin id nace una nueva.
 * Las reglas de forma entre campos corren siempre, también con id (D-14, D-16, D-32).
 */
public record PrestationInstanceUpdateRequestDTO(
        Long id,
        @NotNull(message = "prestationInstanceUpdateRequestDTO.prestationTypeId.empty")
        Long prestationTypeId,
        @Valid TreatmentInstanceRefDTO treatmentInstanceRef,
        @Valid ScopeRequestDTO scope,
        @Valid TreatmentInstanceRefDTO originTreatmentInstanceRef,
        Long promotionId,
        DiscountType discountType,
        @Positive(message = "prestationInstanceUpdateRequestDTO.discountValue.positive")
        BigDecimal discountValue,
        @NotNull(message = "prestationInstanceUpdateRequestDTO.enabled.empty")
        Boolean enabled,
        @NotEmpty(message = "prestationInstanceUpdateRequestDTO.steps.empty")
        List<@NotNull(message = "prestationInstanceUpdateRequestDTO.steps.nullItem") @Valid StepUpdateRequestDTO> steps
) {

    /** Las cuatro formas válidas: referencia sola, scope solo, referencia + origen, origen solo (D-14). */
    @AssertTrue(message = "prestationInstanceUpdateRequestDTO.locationConsistent")
    public boolean isLocationConsistent() {
        boolean hasRef = treatmentInstanceRef != null;
        boolean hasScope = hasOwnScope();
        boolean hasOrigin = originTreatmentInstanceRef != null;
        if (hasRef && hasScope) return false;
        if (hasScope && hasOrigin) return false;
        return hasRef || hasScope || hasOrigin;
    }

    @AssertTrue(message = "prestationInstanceUpdateRequestDTO.discountConsistent")
    public boolean isDiscountConsistent() {
        if (promotionId != null && discountValue != null) return false;
        return (discountType != null) == (discountValue != null);
    }

    /** Un ítem nuevo no puede venir dado de baja: sería alta y baja a la vez. */
    @AssertTrue(message = "prestationInstanceUpdateRequestDTO.newNotDisabled")
    public boolean isNewNotDisabled() {
        return id != null || !Boolean.FALSE.equals(enabled);
    }

    /** En una prestación nueva todos los steps declaran stepId y ninguno id; en una existente se pueden mezclar. */
    @AssertTrue(message = "prestationInstanceUpdateRequestDTO.newStepsDeclareCatalogStep")
    public boolean isNewStepsDeclareCatalogStep() {
        if (id != null || steps == null) return true;
        return steps.stream().allMatch(step -> step != null && step.stepId() != null && step.id() == null);
    }

    @AssertTrue(message = "prestationInstanceUpdateRequestDTO.stepsUnique")
    public boolean isStepsUnique() {
        if (steps == null) return true;
        Set<Long> stepIds = new HashSet<>();
        Set<Long> ids = new HashSet<>();
        for (StepUpdateRequestDTO step : steps) {
            if (step == null) continue;
            if (step.stepId() != null && !stepIds.add(step.stepId())) return false;
            if (step.id() != null && !ids.add(step.id())) return false;
        }
        return true;
    }

    /**
     * La baja de la prestación y la de sus steps viajan juntas: con la prestación dada de baja todos los steps vienen
     * dados de baja, y con todos los steps dados de baja la prestación también (D-16).
     */
    @AssertTrue(message = "prestationInstanceUpdateRequestDTO.disableConsistent")
    public boolean isDisableConsistent() {
        if (steps == null || steps.isEmpty() || enabled == null) return true;
        boolean allStepsDisabled = steps.stream().filter(Objects::nonNull).allMatch(step -> Boolean.FALSE.equals(step.enabled()));
        return Boolean.FALSE.equals(enabled) == allStepsDisabled;
    }

    private boolean hasOwnScope() {
        return scope != null && scope.hasAnyLocation();
    }
}
