package com.odontologiaintegralfm.feature.consultation.prestationinstance.dto;

import com.odontologiaintegralfm.feature.consultation.prestationinstance.enums.PrestationStepStatus;
import com.odontologiaintegralfm.feature.consultation.promotion.enums.DiscountType;
import com.odontologiaintegralfm.feature.consultation.scope.dto.ScopeRequestDTO;
import com.odontologiaintegralfm.feature.consultation.scope.enums.Tooth;
import com.odontologiaintegralfm.feature.consultation.treatmentinstance.dto.TreatmentInstanceRefDTO;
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
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Forma de un ítem de prestationInstance[] del PUT de corrección de la instancia de consulta (REQ-021, D-32).
 * Las reglas entre campos corren siempre, con o sin id. Todos los casos pasan por un Validator real: así el test
 * también falla si falta la anotación en el DTO. Se afirma el propertyPath de la regla, nunca el mensaje.
 */
@Tag("unit")
class PrestationInstanceUpdateRequestDTOTest {

    private static final TreatmentInstanceRefDTO REF = new TreatmentInstanceRefDTO(null, "t1");
    private static final TreatmentInstanceRefDTO ORIGIN = new TreatmentInstanceRefDTO(145L, null);
    private static final ScopeRequestDTO SCOPE = new ScopeRequestDTO(List.of(Tooth.T24), null, null, null, null);

    /** Steps de una prestación que nace: uno del catálogo (stepId 80), vivo. */
    private static final List<StepUpdateRequestDTO> NEW_STEPS =
            List.of(new StepUpdateRequestDTO(null, 80L, PrestationStepStatus.IN_PROGRESS, true));
    /** Steps de una prestación existente: el step 70, vivo. */
    private static final List<StepUpdateRequestDTO> EXISTING_STEPS =
            List.of(new StepUpdateRequestDTO(70L, null, PrestationStepStatus.FINISHED, true));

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

    private static List<String> paths(PrestationInstanceUpdateRequestDTO dto) {
        return validator.validate(dto).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .toList();
    }

    /** Steps válidos según la prestación sea nueva (id null) o existente. */
    private static List<StepUpdateRequestDTO> stepsFor(Long id) {
        return id == null ? NEW_STEPS : EXISTING_STEPS;
    }

    /** Prestación nueva, tipo 3, ubicación por referencia, vivo y con un step de catálogo: válida en todo. */
    private static PrestationInstanceUpdateRequestDTO validNew() {
        return new PrestationInstanceUpdateRequestDTO(null, 3L, REF, null, null, null, null, null, true, NEW_STEPS);
    }

    /** Prestación existente 7, tipo 3, ubicación por referencia, viva y con el step 70 vivo: válida en todo. */
    private static PrestationInstanceUpdateRequestDTO validExisting() {
        return existing(true, EXISTING_STEPS);
    }

    private static PrestationInstanceUpdateRequestDTO existing(Boolean enabled, List<StepUpdateRequestDTO> steps) {
        return new PrestationInstanceUpdateRequestDTO(7L, 3L, REF, null, null, null, null, null, enabled, steps);
    }

    private static PrestationInstanceUpdateRequestDTO withLocation(Long id, TreatmentInstanceRefDTO ref, ScopeRequestDTO scope,
                                                                   TreatmentInstanceRefDTO origin) {
        return new PrestationInstanceUpdateRequestDTO(id, 3L, ref, scope, origin, null, null, null, true, stepsFor(id));
    }

    private static PrestationInstanceUpdateRequestDTO withDiscount(Long promotionId, DiscountType type, BigDecimal value) {
        return new PrestationInstanceUpdateRequestDTO(null, 3L, REF, null, null, promotionId, type, value, true, NEW_STEPS);
    }

    static Stream<Arguments> missingRequiredFields() {
        return Stream.of(
                Arguments.of("prestationTypeId = null",
                        new PrestationInstanceUpdateRequestDTO(null, null, REF, null, null, null, null, null, true, NEW_STEPS),
                        "prestationTypeId"),
                Arguments.of("enabled = null",
                        new PrestationInstanceUpdateRequestDTO(null, 3L, REF, null, null, null, null, null, null, NEW_STEPS),
                        "enabled"),
                Arguments.of("steps = []",
                        new PrestationInstanceUpdateRequestDTO(null, 3L, REF, null, null, null, null, null, true, List.of()),
                        "steps"),
                Arguments.of("steps = null",
                        new PrestationInstanceUpdateRequestDTO(null, 3L, REF, null, null, null, null, null, true, null),
                        "steps"));
    }

    /**
     * CASO: Prestación nueva de Bety, válida en todo menos en un campo: sin prestationTypeId; sin enabled; con steps vacío; con steps null.
     * Regla: D-32 — el ítem exige prestationTypeId y enabled (@NotNull) y steps no vacío (@NotEmpty).
     * Validación: una única violación, con propertyPath prestationTypeId, enabled, steps y steps respectivamente.
     */
    @ParameterizedTest(name = "{0}")
    @MethodSource("missingRequiredFields")
    void prestationInstanceUpdateRequestDTO_missingRequiredFields_isRejected(String label,
                                                                           PrestationInstanceUpdateRequestDTO dto,
                                                                           String expectedPath) {
        assertThat(paths(dto)).containsExactly(expectedPath);
    }

    static Stream<Arguments> validLocationForms() {
        List<Arguments> args = new ArrayList<>();
        for (Long id : new Long[]{null, 7L}) {
            String suffix = id == null ? " (id = null)" : " (id = 7)";
            args.add(Arguments.of("solo scope" + suffix, withLocation(id, null, SCOPE, null)));
            args.add(Arguments.of("solo treatmentInstanceRef" + suffix, withLocation(id, REF, null, null)));
            args.add(Arguments.of("treatmentInstanceRef + origen" + suffix, withLocation(id, REF, null, ORIGIN)));
            args.add(Arguments.of("solo origen" + suffix, withLocation(id, null, null, ORIGIN)));
        }
        return args.stream();
    }

    /**
     * CASO: Las cuatro formas válidas de ubicación (solo scope; solo treatmentInstanceRef; treatmentInstanceRef más origen; solo origen),
     * cada una con id = null y con id = 7.
     * Regla: D-32 — las reglas de forma entre campos corren siempre en el update, también con id.
     * Validación: ninguna violación tiene propertyPath locationConsistent.
     */
    @ParameterizedTest(name = "{0}")
    @MethodSource("validLocationForms")
    void prestationInstanceUpdateRequestDTO_validLocationForms_areAccepted(String label, PrestationInstanceUpdateRequestDTO dto) {
        assertThat(paths(dto)).doesNotContain("locationConsistent");
    }

    static Stream<Arguments> invalidLocations() {
        return Stream.of(
                Arguments.of("scope + treatmentInstanceRef", withLocation(7L, REF, SCOPE, null)),
                Arguments.of("scope + origen", withLocation(7L, null, SCOPE, ORIGIN)),
                Arguments.of("ninguna", withLocation(7L, null, null, null)));
    }

    /**
     * CASO: Prestación existente 7 con ubicación propia más treatmentInstanceRef; con ubicación propia más origen; y sin ninguna ubicación.
     * Regla: D-32 — la regla de ubicación también corre cuando hay id.
     * Validación: una única violación, con propertyPath locationConsistent, en los tres.
     */
    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidLocations")
    void prestationInstanceUpdateRequestDTO_invalidLocation_isRejected(String label, PrestationInstanceUpdateRequestDTO dto) {
        assertThat(paths(dto)).containsExactly("locationConsistent");
    }

    static Stream<Arguments> inconsistentDiscounts() {
        return Stream.of(
                // promoción + descuento manual con tipo y valor completos, para que solo falle la exclusión entre ambos
                Arguments.of("promotionId + discountValue", withDiscount(7L, DiscountType.FIXED, BigDecimal.TEN)),
                Arguments.of("discountType sin discountValue", withDiscount(null, DiscountType.PERCENTAGE, null)),
                Arguments.of("discountValue sin discountType", withDiscount(null, null, BigDecimal.TEN)));
    }

    /**
     * CASO: Prestación nueva con promotionId 7 y descuento manual (discountValue 10; se le suma discountType FIXED para que el
     * descuento manual esté completo y solo falle la mezcla con la promoción); con discountType sin discountValue; con discountValue sin discountType.
     * Regla: D-32 — promoción y descuento son excluyentes, y tipo y valor van juntos.
     * Validación: una única violación, con propertyPath discountConsistent, en los tres.
     */
    @ParameterizedTest(name = "{0}")
    @MethodSource("inconsistentDiscounts")
    void prestationInstanceUpdateRequestDTO_discountInconsistent_isRejected(String label, PrestationInstanceUpdateRequestDTO dto) {
        assertThat(paths(dto)).containsExactly("discountConsistent");
    }

    /**
     * CASO: discountValue = 0 y -5, con discountType FIXED presente.
     * Regla: D-32 — el valor del descuento manual es positivo.
     * Validación: una única violación, con propertyPath discountValue, en los dos valores.
     */
    @ParameterizedTest
    @ValueSource(ints = {0, -5})
    void prestationInstanceUpdateRequestDTO_nonPositiveDiscountValue_isRejected(int value) {
        assertThat(paths(withDiscount(null, DiscountType.FIXED, BigDecimal.valueOf(value)))).containsExactly("discountValue");
    }

    /**
     * CASO: Prestación nueva (id = null) con enabled = false y todos sus steps (uno de catálogo, stepId 80) con enabled = false.
     * Regla: D-32 — una prestación no nace dada de baja (alta y baja a la vez).
     * Los steps de una prestación nueva traen stepId, así que un step nuevo dado de baja rompe además su propia regla
     * (StepUpdateRequestDTO.newNotDisabled); usar id en el step rompería newStepsDeclareCatalogStep.
     * Validación: exactamente dos violaciones, sin importar el orden: newNotDisabled (de la prestación) y steps[0].newNotDisabled
     * (del step anidado).
     */
    @Test
    void prestationInstanceUpdateRequestDTO_newDisabled_isRejected() {
        PrestationInstanceUpdateRequestDTO dto = new PrestationInstanceUpdateRequestDTO(null, 3L, REF, null, null, null, null, null, false,
                List.of(new StepUpdateRequestDTO(null, 80L, PrestationStepStatus.IN_PROGRESS, false)));

        assertThat(paths(dto)).containsExactlyInAnyOrder("newNotDisabled", "steps[0].newNotDisabled");
    }

    /**
     * CASO: Prestación nueva (id = null) con un step que trae id 70 (y stepId null), vivo.
     * Regla: D-32 — una prestación nueva declara sus steps con stepId, nunca con id.
     * Validación: una única violación, con propertyPath newStepsDeclareCatalogStep.
     */
    @Test
    void prestationInstanceUpdateRequestDTO_newWithStepIds_isRejected() {
        PrestationInstanceUpdateRequestDTO dto = new PrestationInstanceUpdateRequestDTO(null, 3L, REF, null, null, null, null, null, true,
                List.of(new StepUpdateRequestDTO(70L, null, PrestationStepStatus.FINISHED, true)));

        assertThat(paths(dto)).containsExactly("newStepsDeclareCatalogStep");
    }

    /**
     * CASO: Prestación existente 7 con un step existente (id 70) y un step nuevo del catálogo (stepId 80), los dos vivos.
     * Regla: D-32 — una prestación existente mezcla steps con id y steps con stepId.
     * Validación: ninguna violación tiene propertyPath newStepsDeclareCatalogStep.
     */
    @Test
    void prestationInstanceUpdateRequestDTO_existingMixingStepIdAndStepId_isAccepted() {
        PrestationInstanceUpdateRequestDTO dto = existing(true, List.of(
                new StepUpdateRequestDTO(70L, null, PrestationStepStatus.FINISHED, true),
                new StepUpdateRequestDTO(null, 80L, PrestationStepStatus.IN_PROGRESS, true)));

        assertThat(paths(dto)).doesNotContain("newStepsDeclareCatalogStep");
    }

    static Stream<Arguments> repeatedSteps() {
        return Stream.of(
                Arguments.of("dos steps con id 70", List.of(
                        new StepUpdateRequestDTO(70L, null, PrestationStepStatus.FINISHED, true),
                        new StepUpdateRequestDTO(70L, null, PrestationStepStatus.CANCELED, true))),
                Arguments.of("dos steps con stepId 80", List.of(
                        new StepUpdateRequestDTO(null, 80L, PrestationStepStatus.FINISHED, true),
                        new StepUpdateRequestDTO(null, 80L, PrestationStepStatus.IN_PROGRESS, true))));
    }

    /**
     * CASO: Prestación existente 7 con dos steps con id 70; y otra con dos steps con stepId 80 (los steps nuevos de una
     * prestación existente son válidos).
     * Regla: D-32 — dentro de una prestación no se repite un id ni un stepId de step.
     * Validación: una única violación, con propertyPath stepsUnique, en los dos.
     */
    @ParameterizedTest(name = "{0}")
    @MethodSource("repeatedSteps")
    void prestationInstanceUpdateRequestDTO_repeatedStepIds_isRejected(String label, List<StepUpdateRequestDTO> steps) {
        assertThat(paths(existing(true, steps))).containsExactly("stepsUnique");
    }

    static Stream<Arguments> inconsistentDisable() {
        return Stream.of(
                Arguments.of("prestación enabled = false con un step vivo",
                        existing(false, List.of(new StepUpdateRequestDTO(70L, null, PrestationStepStatus.FINISHED, true)))),
                Arguments.of("prestación enabled = true con todos los steps enabled = false",
                        existing(true, List.of(
                                new StepUpdateRequestDTO(70L, null, PrestationStepStatus.FINISHED, false),
                                new StepUpdateRequestDTO(71L, null, PrestationStepStatus.FINISHED, false)))));
    }

    /**
     * CASO: Prestación existente 7 con enabled = false y un step enabled = true; y prestación existente 7 con enabled = true y
     * sus dos steps (70 y 71) con enabled = false.
     * Regla: D-32, D-16 — la baja es coherente: con la prestación dada de baja todos sus steps también, y con todos los steps
     * dados de baja la prestación también.
     * Validación: una única violación, con propertyPath disableConsistent, en los dos.
     */
    @ParameterizedTest(name = "{0}")
    @MethodSource("inconsistentDisable")
    void prestationInstanceUpdateRequestDTO_inconsistentDisable_isRejected(String label, PrestationInstanceUpdateRequestDTO dto) {
        assertThat(paths(dto)).containsExactly("disableConsistent");
    }

    static Stream<Arguments> consistentDisable() {
        return Stream.of(
                Arguments.of("prestación y su único step enabled = false",
                        existing(false, List.of(new StepUpdateRequestDTO(70L, null, PrestationStepStatus.FINISHED, false)))),
                Arguments.of("prestación viva con el step 1 vivo y el 2 enabled = false",
                        existing(true, List.of(
                                new StepUpdateRequestDTO(70L, null, PrestationStepStatus.FINISHED, true),
                                new StepUpdateRequestDTO(71L, null, PrestationStepStatus.FINISHED, false)))));
    }

    /**
     * CASO: Prestación existente 7 y su único step (70) con enabled = false; y prestación existente 7 con enabled = true, el
     * step 70 vivo y el step 71 con enabled = false.
     * Regla: D-32, D-16 — son las bajas coherentes.
     * Validación: ninguna violación tiene propertyPath disableConsistent.
     */
    @ParameterizedTest(name = "{0}")
    @MethodSource("consistentDisable")
    void prestationInstanceUpdateRequestDTO_consistentDisable_isAccepted(String label, PrestationInstanceUpdateRequestDTO dto) {
        assertThat(paths(dto)).doesNotContain("disableConsistent");
    }

    /**
     * CASO: Prestación existente 7, válida salvo un step (id 70, enabled true) con status = null en steps[0].
     * Regla: D-33 — el @Valid del ítem tiene que bajar a cada step.
     * Validación: una única violación, con propertyPath steps[0].status. Si falta @Valid sobre la lista de steps, no aparece.
     */
    @Test
    void prestationInstanceUpdateRequestDTO_nestedInvalidStep_reportsFullPropertyPath() {
        PrestationInstanceUpdateRequestDTO dto = existing(true, List.of(new StepUpdateRequestDTO(70L, null, null, true)));

        assertThat(paths(dto)).containsExactly("steps[0].status");
    }
}
