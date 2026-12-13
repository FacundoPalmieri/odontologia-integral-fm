package com.odontologiaintegralfm.feature.consultation.consultationinstance.dto;

import com.odontologiaintegralfm.feature.consultation.prestationinstance.dto.PrestationInstanceUpdateRequestDTO;
import com.odontologiaintegralfm.feature.consultation.prestationinstance.dto.StepUpdateRequestDTO;
import com.odontologiaintegralfm.feature.consultation.prestationinstance.enums.PrestationStepStatus;
import com.odontologiaintegralfm.feature.consultation.scope.dto.ScopeRequestDTO;
import com.odontologiaintegralfm.feature.consultation.scope.enums.Tooth;
import com.odontologiaintegralfm.feature.consultation.treatment.enums.TreatmentConditionType;
import com.odontologiaintegralfm.feature.consultation.treatmentinstance.dto.TreatmentInstanceRefDTO;
import com.odontologiaintegralfm.feature.consultation.treatmentinstance.dto.TreatmentInstanceUpdateRequestDTO;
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
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Forma del request del PUT de corrección de la instancia de consulta (REQ-021, D-07, D-30), sin Spring ni Mockito.
 * Todos los casos pasan por un Validator real: así se prueba también que la anotación existe y que @Valid baja a los
 * ítems anidados. Los ítems de cada caso son válidos por sí mismos, para que la única violación posible sea la regla
 * del request que se prueba. Se afirma el propertyPath, nunca el mensaje.
 */
@Tag("unit")
class ConsultationInstanceUpdateRequestDTOTest {

    private static final ScopeRequestDTO SCOPE = new ScopeRequestDTO(List.of(Tooth.T16), null, null, null, null);
    /** Referencia a un tratamiento ya persistido (id 145). */
    private static final TreatmentInstanceRefDTO EXISTING_REF = new TreatmentInstanceRefDTO(145L, null);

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

    private static List<String> paths(ConsultationInstanceUpdateRequestDTO dto) {
        return validator.validate(dto).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .toList();
    }

    private static ConsultationInstanceUpdateRequestDTO request(List<TreatmentInstanceUpdateRequestDTO> treatments,
                                                                List<PrestationInstanceUpdateRequestDTO> prestations) {
        return new ConsultationInstanceUpdateRequestDTO("Se cargó mal el diente", null, treatments, prestations);
    }

    /** Tratamiento que nace: diente 16, tipo 5, vivo, con el tempId y la condición indicados. */
    private static TreatmentInstanceUpdateRequestDTO newTreatment(String tempId, TreatmentConditionType condition) {
        return new TreatmentInstanceUpdateRequestDTO(null, tempId, SCOPE, 5L, condition, true);
    }

    /** Tratamiento existente con el id indicado, vivo, sin condición. */
    private static TreatmentInstanceUpdateRequestDTO existingTreatment(Long id) {
        return new TreatmentInstanceUpdateRequestDTO(id, null, SCOPE, 5L, null, true);
    }

    /** Prestación que nace sobre el tratamiento naciente "tempId": tipo 3, viva, con un step de catálogo vivo. */
    private static PrestationInstanceUpdateRequestDTO newPrestationOnTemp(String tempId) {
        return new PrestationInstanceUpdateRequestDTO(null, 3L, new TreatmentInstanceRefDTO(null, tempId), null, null,
                null, null, null, true,
                List.of(new StepUpdateRequestDTO(null, 80L, PrestationStepStatus.IN_PROGRESS, true)));
    }

    /** Prestación existente con el id indicado, tipo 3, sobre la referencia indicada, con el step 70 en el estado de vida indicado. */
    private static PrestationInstanceUpdateRequestDTO existingPrestation(Long id, TreatmentInstanceRefDTO ref, boolean enabled) {
        return new PrestationInstanceUpdateRequestDTO(id, 3L, ref, null, null, null, null, null, enabled,
                List.of(new StepUpdateRequestDTO(70L, null, PrestationStepStatus.FINISHED, enabled)));
    }

    /**
     * CASO: Request de corrección de Bety, válido en todo, con correctionObservation en null, en "" y en "   ".
     * Regla: D-30 — sin motivo de la corrección no se acepta el request.
     * Validación: en los tres valores, una única violación con propertyPath correctionObservation.
     */
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void consultationInstanceUpdateRequestDTO_blankCorrectionObservation_isRejected(String correctionObservation) {
        ConsultationInstanceUpdateRequestDTO dto = new ConsultationInstanceUpdateRequestDTO(correctionObservation, null,
                List.of(newTreatment("t1", TreatmentConditionType.REQUIRED)), List.of());

        assertThat(paths(dto)).containsExactly("correctionObservation");
    }

    /**
     * CASO: Dos tratamientos nuevos con el mismo tempId "t1", los dos con condición REQUIRED (sin prestación, D-07).
     * Regla: D-30 — los tempId de un mismo request son únicos, si no una prestación queda con referencia ambigua.
     * Validación: una única violación con propertyPath tempIdsUnique.
     */
    @Test
    void consultationInstanceUpdateRequestDTO_duplicatedTempIds_isRejected() {
        ConsultationInstanceUpdateRequestDTO dto = request(
                List.of(newTreatment("t1", TreatmentConditionType.REQUIRED), newTreatment("t1", TreatmentConditionType.REQUIRED)),
                List.of());

        assertThat(paths(dto)).containsExactly("tempIdsUnique");
    }

    static Stream<Arguments> duplicatedItemIds() {
        return Stream.of(
                Arguments.of("dos tratamientos con id 3",
                        request(List.of(existingTreatment(3L), existingTreatment(3L)), List.of())),
                Arguments.of("dos prestaciones con id 7",
                        request(List.of(), List.of(existingPrestation(7L, EXISTING_REF, true), existingPrestation(7L, EXISTING_REF, true)))));
    }

    /**
     * CASO: Dos ítems de treatmentInstance con id 3; y dos ítems de prestationInstance con id 7.
     * Regla: D-30 — un id repetido da órdenes contradictorias sobre el mismo nodo, en cualquiera de las dos listas.
     * Validación: en cada caso, una única violación con propertyPath itemIdsUnique.
     */
    @ParameterizedTest(name = "{0}")
    @MethodSource("duplicatedItemIds")
    void consultationInstanceUpdateRequestDTO_duplicatedItemIds_isRejected(String label, ConsultationInstanceUpdateRequestDTO dto) {
        assertThat(paths(dto)).containsExactly("itemIdsUnique");
    }

    /**
     * CASO: Tratamiento nuevo "Caries" con tempId "t1" y treatmentCondition null; ninguna prestación.
     * Regla: D-07 — sin prestación que lo referencie no hay de dónde derivar la condición, así que la trae.
     * Validación: una única violación con propertyPath unreferencedNewTreatmentHasCondition.
     */
    @Test
    void consultationInstanceUpdateRequestDTO_newTreatmentWithoutConditionAndWithoutPrestation_isRejected() {
        ConsultationInstanceUpdateRequestDTO dto = request(List.of(newTreatment("t1", null)), List.of());

        assertThat(paths(dto)).containsExactly("unreferencedNewTreatmentHasCondition");
    }

    /**
     * CASO: Tratamiento nuevo sin tempId y sin condición; hay una prestación nueva que referencia "t1".
     * Regla: D-07 — un tratamiento sin tempId no se puede referenciar, así que necesita condición aunque haya prestaciones.
     * Validación: una única violación con propertyPath unreferencedNewTreatmentHasCondition.
     */
    @Test
    void consultationInstanceUpdateRequestDTO_newTreatmentWithoutTempIdAndWithoutCondition_isRejected() {
        ConsultationInstanceUpdateRequestDTO dto = request(
                List.of(newTreatment(null, null)), List.of(newPrestationOnTemp("t1")));

        assertThat(paths(dto)).containsExactly("unreferencedNewTreatmentHasCondition");
    }

    /**
     * CASO: Tratamiento nuevo "t1" con condición PREEXISTING; una prestación nueva con enabled = true y treatmentInstanceRef.tempId "t1".
     * Regla: D-07 — el tratamiento nuevo que una prestación referencia deriva su condición y no la declara.
     * Validación: una única violación con propertyPath referencedNewTreatmentHasNoCondition.
     */
    @Test
    void consultationInstanceUpdateRequestDTO_newTreatmentReferencedWithCondition_isRejected() {
        ConsultationInstanceUpdateRequestDTO dto = request(
                List.of(newTreatment("t1", TreatmentConditionType.PREEXISTING)), List.of(newPrestationOnTemp("t1")));

        assertThat(paths(dto)).containsExactly("referencedNewTreatmentHasNoCondition");
    }

    /**
     * CASO: Tratamiento nuevo "t1" con condición null; la única prestación que lo referencia (id 7, existente) está con enabled = false
     * y su step 70 también con enabled = false. Se usa una prestación existente porque una nueva con enabled = false rompería
     * además sus propias reglas de ítem.
     * Regla: D-07 — una prestación dada de baja no cuenta como referencia.
     * Validación: una única violación con propertyPath unreferencedNewTreatmentHasCondition.
     */
    @Test
    void consultationInstanceUpdateRequestDTO_newTreatmentReferencedOnlyByDisabledPrestation_requiresCondition() {
        ConsultationInstanceUpdateRequestDTO dto = request(
                List.of(newTreatment("t1", null)),
                List.of(existingPrestation(7L, new TreatmentInstanceRefDTO(null, "t1"), false)));

        assertThat(paths(dto)).containsExactly("unreferencedNewTreatmentHasCondition");
    }

    /**
     * CASO: Tratamiento nuevo "t1" con condición null; prestación existente id 7, con enabled = true y treatmentInstanceRef.tempId "t1"
     * (cambia de padre al tratamiento nuevo).
     * Regla: D-07 — una prestación existente que se mueve al tratamiento nuevo también lo referencia.
     * Validación: ninguna violación con propertyPath referencedNewTreatmentHasNoCondition ni unreferencedNewTreatmentHasCondition.
     */
    @Test
    void consultationInstanceUpdateRequestDTO_newTreatmentReferencedByExistingPrestation_isAccepted() {
        ConsultationInstanceUpdateRequestDTO dto = request(
                List.of(newTreatment("t1", null)),
                List.of(existingPrestation(7L, new TreatmentInstanceRefDTO(null, "t1"), true)));

        assertThat(paths(dto)).doesNotContain("referencedNewTreatmentHasNoCondition", "unreferencedNewTreatmentHasCondition");
    }

    /**
     * CASO: Tratamiento nuevo "t1" con condición null; una prestación nueva cuyo originTreatmentInstanceRef.tempId es "t1" y sin
     * treatmentInstanceRef (la ubicación válida es solo el origen).
     * Regla: D-07 — el origen no cuenta como referencia, porque no deriva la condición del tratamiento.
     * Validación: una única violación con propertyPath unreferencedNewTreatmentHasCondition.
     */
    @Test
    void consultationInstanceUpdateRequestDTO_originRefDoesNotCountAsReference_requiresCondition() {
        PrestationInstanceUpdateRequestDTO onlyOrigin = new PrestationInstanceUpdateRequestDTO(null, 3L, null, null,
                new TreatmentInstanceRefDTO(null, "t1"), null, null, null, true,
                List.of(new StepUpdateRequestDTO(null, 80L, PrestationStepStatus.IN_PROGRESS, true)));

        ConsultationInstanceUpdateRequestDTO dto = request(List.of(newTreatment("t1", null)), List.of(onlyOrigin));

        assertThat(paths(dto)).containsExactly("unreferencedNewTreatmentHasCondition");
    }

    static Stream<Arguments> validNewTreatmentShapes() {
        return Stream.of(
                Arguments.of("referenciado con condición null",
                        request(List.of(newTreatment("t1", null)), List.of(newPrestationOnTemp("t1")))),
                Arguments.of("no referenciado con REQUIRED",
                        request(List.of(newTreatment("t1", TreatmentConditionType.REQUIRED)), List.of())),
                Arguments.of("no referenciado con PREEXISTING",
                        request(List.of(newTreatment("t1", TreatmentConditionType.PREEXISTING)), List.of())));
    }

    /**
     * CASO: Tratamiento nuevo "t1" referenciado por una prestación nueva y con condición null; y tratamiento nuevo "t1" sin
     * prestación con REQUIRED, y con PREEXISTING.
     * Regla: D-07 — son las combinaciones válidas.
     * Validación: ninguna violación con propertyPath referencedNewTreatmentHasNoCondition ni unreferencedNewTreatmentHasCondition.
     */
    @ParameterizedTest(name = "{0}")
    @MethodSource("validNewTreatmentShapes")
    void consultationInstanceUpdateRequestDTO_validNewTreatmentShapes_areAccepted(String label, ConsultationInstanceUpdateRequestDTO dto) {
        assertThat(paths(dto)).doesNotContain("referencedNewTreatmentHasNoCondition", "unreferencedNewTreatmentHasCondition");
    }

    static Stream<Arguments> nullLists() {
        return Stream.of(
                Arguments.of("treatmentInstance null con prestationInstance poblada",
                        request(null, List.of(existingPrestation(7L, EXISTING_REF, true)))),
                Arguments.of("prestationInstance null con treatmentInstance poblada",
                        request(List.of(newTreatment("t1", TreatmentConditionType.REQUIRED)), null)),
                Arguments.of("las dos listas null", request(null, null)));
    }

    /**
     * CASO: treatmentInstance null con una prestación existente; prestationInstance null con un tratamiento nuevo REQUIRED; y las
     * dos listas null.
     * Regla: D-30 — una lista null se trata como vacía; las reglas del request tienen que ser null-safe.
     * Validación: el Validator no lanza excepción y no devuelve ninguna violación en los tres.
     */
    @ParameterizedTest(name = "{0}")
    @MethodSource("nullLists")
    void consultationInstanceUpdateRequestDTO_nullLists_areAcceptedAsEmpty(String label, ConsultationInstanceUpdateRequestDTO dto) {
        assertThat(paths(dto)).isEmpty();
    }

    /**
     * CASO: Request válido salvo un tratamiento existente (id 3) con enabled = null en treatmentInstance[0] y una prestación
     * existente (id 7) con steps vacío en prestationInstance[0].
     * Regla: D-30 — el @Valid del request tiene que bajar a los ítems de las dos listas.
     * Validación: exactamente las violaciones treatmentInstance[0].enabled y prestationInstance[0].steps, sin importar el orden.
     */
    @Test
    void consultationInstanceUpdateRequestDTO_nestedInvalidItems_reportFullPropertyPath() {
        TreatmentInstanceUpdateRequestDTO withoutEnabled = new TreatmentInstanceUpdateRequestDTO(3L, null, SCOPE, 5L, null, null);
        PrestationInstanceUpdateRequestDTO withoutSteps = new PrestationInstanceUpdateRequestDTO(7L, 3L, EXISTING_REF, null,
                null, null, null, null, true, List.of());

        assertThat(paths(request(List.of(withoutEnabled), List.of(withoutSteps))))
                .containsExactlyInAnyOrder("treatmentInstance[0].enabled", "prestationInstance[0].steps");
    }
}
