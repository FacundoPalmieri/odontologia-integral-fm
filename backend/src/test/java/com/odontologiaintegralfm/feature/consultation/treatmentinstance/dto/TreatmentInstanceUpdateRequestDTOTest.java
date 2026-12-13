package com.odontologiaintegralfm.feature.consultation.treatmentinstance.dto;

import com.odontologiaintegralfm.feature.consultation.scope.dto.ScopeRequestDTO;
import com.odontologiaintegralfm.feature.consultation.scope.enums.Maxillary;
import com.odontologiaintegralfm.feature.consultation.scope.enums.Quadrant;
import com.odontologiaintegralfm.feature.consultation.scope.enums.Tooth;
import com.odontologiaintegralfm.feature.consultation.treatment.enums.TreatmentConditionType;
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
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Forma de un ítem de treatmentInstance[] del PUT de corrección de la instancia de consulta (REQ-021, D-31).
 * Todos los casos pasan por un Validator real: así el test también falla si falta la anotación en el DTO
 * (o el @Valid del scope). Se afirma el propertyPath de la regla, nunca el mensaje.
 */
@Tag("unit")
class TreatmentInstanceUpdateRequestDTOTest {

    /** Ubicación válida: diente 16. */
    private static final ScopeRequestDTO SCOPE = new ScopeRequestDTO(List.of(Tooth.T16), null, null, null, null);

    private static final List<String> DTO_RULE_PATHS = List.of(
            "newNotDisabled", "disabledWithoutCondition", "newHasScope", "existingHasScope", "newConditionAllowed");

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

    private static List<String> paths(TreatmentInstanceUpdateRequestDTO dto) {
        return validator.validate(dto).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .toList();
    }

    /** Tratamiento existente 3, tipo 5, con ubicación, sin condición y vivo. */
    private static TreatmentInstanceUpdateRequestDTO existing() {
        return new TreatmentInstanceUpdateRequestDTO(3L, null, SCOPE, 5L, null, true);
    }

    /** Tratamiento que nace "t1", tipo 5, con ubicación y vivo, con la condición indicada. */
    private static TreatmentInstanceUpdateRequestDTO newOne(TreatmentConditionType condition) {
        return new TreatmentInstanceUpdateRequestDTO(null, "t1", SCOPE, 5L, condition, true);
    }

    static Stream<Arguments> missingTreatmentIdOrEnabled() {
        return Stream.of(
                Arguments.of("treatmentId = null",
                        new TreatmentInstanceUpdateRequestDTO(3L, null, SCOPE, null, null, true), "treatmentId"),
                Arguments.of("enabled = null",
                        new TreatmentInstanceUpdateRequestDTO(3L, null, SCOPE, 5L, null, null), "enabled"));
    }

    /**
     * CASO: Tratamiento existente 3 de Bety, válido en todo menos en uno de los dos campos: sin treatmentId, o sin enabled.
     * Regla: D-31 — el ítem exige treatmentId y enabled.
     * Validación: una única violación, con propertyPath treatmentId en el primero y enabled en el segundo.
     */
    @ParameterizedTest(name = "{0}")
    @MethodSource("missingTreatmentIdOrEnabled")
    void treatmentInstanceUpdateRequestDTO_nullTreatmentIdOrEnabled_isRejected(String label,
                                                                             TreatmentInstanceUpdateRequestDTO dto,
                                                                             String expectedPath) {
        assertThat(paths(dto)).containsExactly(expectedPath);
    }

    /**
     * CASO: Tratamiento nuevo (id = null) con enabled = false, treatmentCondition = null y scope del diente 16.
     * Regla: D-31 — un tratamiento no puede nacer dado de baja (alta y baja a la vez).
     * Validación: una única violación, con propertyPath newNotDisabled.
     */
    @Test
    void treatmentInstanceUpdateRequestDTO_newDisabled_isRejected() {
        TreatmentInstanceUpdateRequestDTO dto = new TreatmentInstanceUpdateRequestDTO(null, "t1", SCOPE, 5L, null, false);

        assertThat(paths(dto)).containsExactly("newNotDisabled");
    }

    /**
     * CASO: Tratamiento existente 3 con enabled = false y treatmentCondition = CANCELED, con scope.
     * Regla: D-31 — con enabled = false la condición viene en null; si viniera, pisaría la guardada.
     * Validación: una única violación, con propertyPath disabledWithoutCondition.
     */
    @Test
    void treatmentInstanceUpdateRequestDTO_disabledWithCondition_isRejected() {
        TreatmentInstanceUpdateRequestDTO dto = new TreatmentInstanceUpdateRequestDTO(3L, null, SCOPE, 5L,
                TreatmentConditionType.CANCELED, false);

        assertThat(paths(dto)).containsExactly("disabledWithoutCondition");
    }

    /**
     * CASO: Tratamiento nuevo (id = null) con enabled = false y treatmentCondition = REQUIRED, con scope.
     * Regla: D-31 — rompe a la vez newNotDisabled (nace dado de baja) y disabledWithoutCondition (dado de baja con condición).
     * No se cambia el input para esquivar una de las dos: se perdería la cobertura de cada regla por separado.
     * Validación: las dos violaciones, newNotDisabled y disabledWithoutCondition, sin importar el orden.
     */
    @Test
    void treatmentInstanceUpdateRequestDTO_newDisabledWithCondition_reportsBothViolations() {
        TreatmentInstanceUpdateRequestDTO dto = new TreatmentInstanceUpdateRequestDTO(null, "t1", SCOPE, 5L,
                TreatmentConditionType.REQUIRED, false);

        assertThat(paths(dto)).containsExactlyInAnyOrder("newNotDisabled", "disabledWithoutCondition");
    }

    /**
     * CASO: Tratamiento nuevo (id = null) sin scope, vivo y sin condición.
     * Regla: D-31 — un tratamiento nuevo trae su ubicación; si no, hay un diente que nadie sabe cuál es.
     * Validación: una única violación, con propertyPath newHasScope.
     */
    @Test
    void treatmentInstanceUpdateRequestDTO_newWithoutScope_isRejected() {
        TreatmentInstanceUpdateRequestDTO dto = new TreatmentInstanceUpdateRequestDTO(null, "t1", null, 5L, null, true);

        assertThat(paths(dto)).containsExactly("newHasScope");
    }

    /**
     * CASO: Tratamiento existente 3 sin scope, vivo y sin condición.
     * Regla: D-31 (ampliación de diseño) — un tratamiento existente también manda su ubicación, porque el front manda el
     * objeto completo; sin ella no hay valor que comparar con el guardado.
     * Validación: una única violación, con propertyPath existingHasScope.
     */
    @Test
    void treatmentInstanceUpdateRequestDTO_existingWithoutScope_isRejected() {
        TreatmentInstanceUpdateRequestDTO dto = new TreatmentInstanceUpdateRequestDTO(3L, null, null, 5L, null, true);

        assertThat(paths(dto)).containsExactly("existingHasScope");
    }

    /**
     * CASO: Tratamiento nuevo (id = null) vivo, con scope, con una condición derivada: FINISHED, IN_PROGRESS, CANCELED o REPLACED.
     * Regla: D-31 — un tratamiento nuevo solo nace con REQUIRED, PREEXISTING o null; las derivadas las calcula el sistema.
     * Validación: en cada valor, una única violación, con propertyPath newConditionAllowed.
     */
    @ParameterizedTest
    @EnumSource(value = TreatmentConditionType.class, names = {"FINISHED", "IN_PROGRESS", "CANCELED", "REPLACED"})
    void treatmentInstanceUpdateRequestDTO_newWithDerivedCondition_isRejected(TreatmentConditionType condition) {
        assertThat(paths(newOne(condition))).containsExactly("newConditionAllowed");
    }

    static Stream<Arguments> validShapes() {
        Stream<Arguments> newOnes = Stream.of(
                Arguments.of("nuevo REQUIRED", newOne(TreatmentConditionType.REQUIRED)),
                Arguments.of("nuevo PREEXISTING", newOne(TreatmentConditionType.PREEXISTING)),
                Arguments.of("nuevo sin condición", newOne(null)));
        Stream<Arguments> existingOnes = Arrays.stream(TreatmentConditionType.values())
                .map(condition -> Arguments.of("existente vivo con " + condition,
                        new TreatmentInstanceUpdateRequestDTO(3L, null, SCOPE, 5L, condition, true)));
        Stream<Arguments> disabledExisting = Stream.of(
                Arguments.of("existente con enabled = false y sin condición (la baja)",
                        new TreatmentInstanceUpdateRequestDTO(3L, null, SCOPE, 5L, null, false)));
        return Stream.concat(Stream.concat(newOnes, existingOnes), disabledExisting);
    }

    /**
     * CASO: Tratamiento nuevo vivo con REQUIRED, con PREEXISTING y sin condición; y tratamiento existente 3 vivo con cada
     * una de las seis condiciones posibles; y tratamiento existente 3 con enabled = false y treatmentCondition = null (la baja).
     * Todos con scope.
     * Regla: D-31 — son las formas válidas del ítem.
     * Validación: ninguna violación tiene propertyPath de las cinco reglas del DTO (newNotDisabled, disabledWithoutCondition,
     * newHasScope, existingHasScope, newConditionAllowed).
     */
    @ParameterizedTest(name = "{0}")
    @MethodSource("validShapes")
    void treatmentInstanceUpdateRequestDTO_validShapes_areAccepted(String label, TreatmentInstanceUpdateRequestDTO dto) {
        assertThat(paths(dto)).doesNotContainAnyElementsOf(DTO_RULE_PATHS);
    }

    /**
     * CASO: Tratamiento existente 3, válido salvo un scope con cuadrante UPPER_RIGHT y maxilar UPPER poblados a la vez.
     * Regla: D-10 — un scope tiene a lo sumo un grupo de ubicación; el @Valid del ítem tiene que bajar al scope.
     * Validación: una única violación, con propertyPath scope.singleLocationGroup. Si falta @Valid en scope, no aparece.
     */
    @Test
    void treatmentInstanceUpdateRequestDTO_nestedInvalidScope_reportsFullPropertyPath() {
        ScopeRequestDTO twoGroups = new ScopeRequestDTO(null, null, Quadrant.UPPER_RIGHT, Maxillary.UPPER, null);
        TreatmentInstanceUpdateRequestDTO dto = new TreatmentInstanceUpdateRequestDTO(3L, null, twoGroups, 5L, null, true);

        assertThat(paths(dto)).containsExactly("scope.singleLocationGroup");
    }
}
