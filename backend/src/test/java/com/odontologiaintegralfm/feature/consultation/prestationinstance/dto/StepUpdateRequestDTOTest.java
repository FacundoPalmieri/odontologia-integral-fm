package com.odontologiaintegralfm.feature.consultation.prestationinstance.dto;

import com.odontologiaintegralfm.feature.consultation.prestationinstance.enums.PrestationStepStatus;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Forma de un step del PUT de corrección de la instancia de consulta (REQ-021, D-33).
 * Todos los casos pasan por un Validator real: así el test también falla si falta la anotación en el DTO.
 * Se afirma el propertyPath de la regla, nunca el mensaje.
 */
@Tag("unit")
class StepUpdateRequestDTOTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidatorFactory() {
        validatorFactory.close();
    }

    private static List<String> paths(StepUpdateRequestDTO dto) {
        return validator.validate(dto).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .toList();
    }

    static Stream<Arguments> missingStatusOrEnabled() {
        return Stream.of(
                Arguments.of("status = null", new StepUpdateRequestDTO(70L, null, null, true), "status"),
                Arguments.of("enabled = null", new StepUpdateRequestDTO(70L, null, PrestationStepStatus.IN_PROGRESS, null), "enabled"));
    }

    /**
     * CASO: Step existente 70 de la prestación de Bety, válido en todo menos en uno de los dos campos: sin status, o sin enabled.
     * Regla: D-33 — el step exige status y enabled.
     * Validación: una única violación, con propertyPath status en el primero y enabled en el segundo.
     */
    @ParameterizedTest(name = "{0}")
    @MethodSource("missingStatusOrEnabled")
    void stepUpdateRequestDTO_nullStatusOrEnabled_isRejected(String label, StepUpdateRequestDTO dto, String expectedPath) {
        assertThat(paths(dto)).containsExactly(expectedPath);
    }

    static Stream<Arguments> invalidIdentification() {
        return Stream.of(
                Arguments.of("id y stepId a la vez", new StepUpdateRequestDTO(70L, 80L, PrestationStepStatus.IN_PROGRESS, true)),
                Arguments.of("ni id ni stepId", new StepUpdateRequestDTO(null, null, PrestationStepStatus.IN_PROGRESS, true)));
    }

    /**
     * CASO: Step con id 70 y stepId 80 a la vez; y step sin id ni stepId. Los dos con status IN_PROGRESS y enabled true.
     * Regla: D-33 — un step trae exactamente uno entre id y stepId.
     * Validación: una única violación, con propertyPath idXorStepId, en los dos.
     */
    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidIdentification")
    void stepUpdateRequestDTO_idAndStepIdBoth_orNeither_isRejected(String label, StepUpdateRequestDTO dto) {
        assertThat(paths(dto)).containsExactly("idXorStepId");
    }

    /**
     * CASO: Step nuevo del catálogo (id = null, stepId = 80) con enabled = false y status IN_PROGRESS.
     * Regla: D-33 — un step nuevo no puede nacer dado de baja (alta y baja a la vez).
     * Validación: una única violación, con propertyPath newNotDisabled.
     */
    @Test
    void stepUpdateRequestDTO_newDisabled_isRejected() {
        StepUpdateRequestDTO dto = new StepUpdateRequestDTO(null, 80L, PrestationStepStatus.IN_PROGRESS, false);

        assertThat(paths(dto)).containsExactly("newNotDisabled");
    }

    /**
     * CASO: Step existente 70 (stepId = null) con enabled = false y status IN_PROGRESS.
     * Regla: D-33 — dar de baja un step que ya existe es válido; la regla solo corta al step nuevo.
     * Validación: ninguna violación tiene propertyPath newNotDisabled.
     */
    @Test
    void stepUpdateRequestDTO_existingDisabled_isAccepted() {
        StepUpdateRequestDTO dto = new StepUpdateRequestDTO(70L, null, PrestationStepStatus.IN_PROGRESS, false);

        assertThat(paths(dto)).doesNotContain("newNotDisabled");
    }
}
