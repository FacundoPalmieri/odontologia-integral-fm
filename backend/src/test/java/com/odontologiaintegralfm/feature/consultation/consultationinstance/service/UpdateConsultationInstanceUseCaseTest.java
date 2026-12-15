package com.odontologiaintegralfm.feature.consultation.consultationinstance.service;

import com.odontologiaintegralfm.configuration.securityconfig.core.AuthenticatedUserService;
import com.odontologiaintegralfm.feature.consultation.consultation.enums.ConsultationEventType;
import com.odontologiaintegralfm.feature.consultation.consultation.enums.ConsultationStatusType;
import com.odontologiaintegralfm.feature.consultation.consultation.model.Consultation;
import com.odontologiaintegralfm.feature.consultation.consultation.repository.IConsultationRepository;
import com.odontologiaintegralfm.feature.consultation.consultation.model.ConsultationEvent;
import com.odontologiaintegralfm.feature.consultation.consultation.service.ConsultationEventService;
import com.odontologiaintegralfm.feature.consultation.consultationinstance.dto.ConsultationInstanceUpdateRequestDTO;
import com.odontologiaintegralfm.feature.consultation.consultationinstance.enums.HistoryAction;
import com.odontologiaintegralfm.feature.consultation.consultationinstance.model.ConsultationInstance;
import com.odontologiaintegralfm.feature.consultation.consultationinstance.repository.IConsultationInstanceRepository;
import com.odontologiaintegralfm.feature.consultation.consultationinstance.service.ConsultationInstanceCorrectionDomainService.HistoryContext;
import com.odontologiaintegralfm.feature.consultation.payment.repository.IPaymentDetailRepository;
import com.odontologiaintegralfm.feature.consultation.prestation.enums.PrestationScopeType;
import com.odontologiaintegralfm.feature.consultation.prestation.model.PrestationStep;
import com.odontologiaintegralfm.feature.consultation.prestation.model.PrestationType;
import com.odontologiaintegralfm.feature.consultation.prestation.repository.IPrestationStepRepository;
import com.odontologiaintegralfm.feature.consultation.prestation.service.PrestationStepService;
import com.odontologiaintegralfm.feature.consultation.prestation.service.PrestationTypePriceService;
import com.odontologiaintegralfm.feature.consultation.prestation.service.PrestationTypeService;
import com.odontologiaintegralfm.feature.consultation.prestationinstance.dto.PrestationInstanceUpdateRequestDTO;
import com.odontologiaintegralfm.feature.consultation.prestationinstance.dto.StepUpdateRequestDTO;
import com.odontologiaintegralfm.feature.consultation.prestationinstance.enums.PrestationInstanceStatus;
import com.odontologiaintegralfm.feature.consultation.prestationinstance.enums.PrestationStepStatus;
import com.odontologiaintegralfm.feature.consultation.prestationinstance.model.PrestationInstance;
import com.odontologiaintegralfm.feature.consultation.prestationinstance.model.PrestationStepInstance;
import com.odontologiaintegralfm.feature.consultation.prestationinstance.model.PrestationStepInstanceHistory;
import com.odontologiaintegralfm.feature.consultation.prestationinstance.repository.IPrestationInstanceRepository;
import com.odontologiaintegralfm.feature.consultation.prestationinstance.repository.IPrestationStepInstanceHistoryRepository;
import com.odontologiaintegralfm.feature.consultation.prestationinstance.repository.IPrestationStepInstanceRepository;
import com.odontologiaintegralfm.feature.consultation.prestationinstance.service.PrestationInstanceDomainService;
import com.odontologiaintegralfm.feature.consultation.prestationinstance.service.PrestationInstanceQueryService;
import com.odontologiaintegralfm.feature.consultation.prestationinstance.service.PrestationStepInstanceQueryService;
import com.odontologiaintegralfm.feature.consultation.promotion.enums.DiscountType;
import com.odontologiaintegralfm.feature.consultation.promotion.model.Promotion;
import com.odontologiaintegralfm.feature.consultation.promotion.service.PromotionDomainService;
import com.odontologiaintegralfm.feature.consultation.promotion.service.PromotionQueryService;
import com.odontologiaintegralfm.feature.consultation.scope.dto.ScopeRequestDTO;
import com.odontologiaintegralfm.feature.consultation.scope.enums.Tooth;
import com.odontologiaintegralfm.feature.consultation.scope.mapper.ScopeMapper;
import com.odontologiaintegralfm.feature.consultation.scope.mapper.ScopeMapperImpl;
import com.odontologiaintegralfm.feature.consultation.scope.model.Scope;
import com.odontologiaintegralfm.feature.consultation.scope.service.ScopeDomainService;
import com.odontologiaintegralfm.feature.consultation.treatment.enums.TreatmentConditionType;
import com.odontologiaintegralfm.feature.consultation.treatment.model.Treatment;
import com.odontologiaintegralfm.feature.consultation.treatment.service.TreatmentService;
import com.odontologiaintegralfm.feature.consultation.treatmentinstance.dto.TreatmentInstanceRefDTO;
import com.odontologiaintegralfm.feature.consultation.treatmentinstance.dto.TreatmentInstanceUpdateRequestDTO;
import com.odontologiaintegralfm.feature.consultation.treatmentinstance.model.TreatmentInstance;
import com.odontologiaintegralfm.feature.consultation.treatmentinstance.model.TreatmentInstanceHistory;
import com.odontologiaintegralfm.feature.consultation.treatmentinstance.repository.ITreatmentInstanceHistoryRepository;
import com.odontologiaintegralfm.feature.consultation.treatmentinstance.repository.ITreatmentInstanceRepository;
import com.odontologiaintegralfm.feature.consultation.treatmentinstance.service.TreatmentInstanceDomainService;
import com.odontologiaintegralfm.feature.consultation.treatmentinstance.service.TreatmentInstanceQueryService;
import com.odontologiaintegralfm.feature.dentist.model.Dentist;
import com.odontologiaintegralfm.feature.dentist.model.DentistSpecialty;
import com.odontologiaintegralfm.feature.dentist.service.DentistSpecialtyDomainService;
import com.odontologiaintegralfm.feature.patient.model.Patient;
import com.odontologiaintegralfm.feature.user.model.UserSec;
import com.odontologiaintegralfm.infrastructure.systemparameter.enums.SystemParameterKey;
import com.odontologiaintegralfm.infrastructure.systemparameter.service.interfaces.ISystemParameterService;
import com.odontologiaintegralfm.shared.dto.Response;
import com.odontologiaintegralfm.shared.enums.LogLevel;
import com.odontologiaintegralfm.shared.exception.AppException;
import com.odontologiaintegralfm.shared.exception.BadRequestException;
import com.odontologiaintegralfm.shared.exception.ConflictException;
import com.odontologiaintegralfm.shared.exception.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.invocation.Invocation;
import org.mockito.invocation.InvocationOnMock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.MessageSource;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Suite del orquestador del update (PUT) de ConsultationInstance (REQ-021).
 *
 * Convenciones (ADR-0031 y CLAUDE.md, "Mocks vs. entidades reales"):
 * - Las entidades que el use case LEE o interpreta (ConsultationInstance, TreatmentInstance, PrestationInstance,
 *   PrestationStepInstance, filas de historial existentes, catálogos, Promotion, Consultation, Patient, Dentist) son
 *   mocks. Como el use case compara una foto contra el estado final, los mocks de nodos tienen ESTADO: sus métodos de
 *   dominio (changeScope, applyStatus, disable, changeMoney, updateObservation...) actualizan lo que devuelven los
 *   getters, igual que lo haría la entidad real. Sin eso el "cambio neto" (D-05) nunca existiría sobre un mock.
 * - Las entidades que el use case CONSTRUYE (tratamientos, prestaciones y steps nuevos, filas de historial nuevas,
 *   ConsultationEvent) se capturan reales con ArgumentCaptor.
 * - Los domain services y los query services van mockeados: acá se verifica la orquestación.
 *
 * Fixture compartido (@BeforeEach): "base de datos" en memoria (mapas de nodos, filas de historial, catálogos y pagos)
 * detrás de respuestas lenient de los repositorios y query services, que leen el estado vivo de los mocks de nodos
 * (lo que el use case lee después de aplicar ve lo aplicado, como haría JPA con flush). Los save asignan id y
 * createdAt a las entidades reales y las suman a esa base. Los stubs que definen cada caso son estrictos.
 * Los domain services de decisión (shouldApply, isInWindow, sameContent, resolveHistoryAction) responden por defecto
 * con la misma lógica que el service real; cada caso los pisa con un stub estricto cuando el plan lo define.
 *
 * Mapeo de ids del plan (todos mayores a 127 para que un {@code ==} entre Long no pase por el cache de Long.valueOf):
 * instancia 10 = 410, tratamientos 1, 2, 3, 4, 8 = 201, 202, 203, 204, 208, prestaciones 7, 8, 9 = 307, 308, 309,
 * steps 70 y 71 = 470 y 471, steps 5 y 6 = 605 y 606, tipos 4, 9 y 12 = 504, 509 y 512. El paciente es 5.
 */
@Tag("unit")
@ExtendWith(MockitoExtension.class)
class UpdateConsultationInstanceUseCaseTest {

    private static final Long PATIENT_ID = 5L;
    private static final Long CONSULTATION_ID = 900L;
    private static final Long INSTANCE_ID = 410L;
    private static final Long LATEST_INSTANCE_ID = 411L;
    private static final Long OTHER_INSTANCE_ID = 380L;

    private static final Long TREATMENT_1 = 201L;
    private static final Long TREATMENT_2 = 202L;
    private static final Long TREATMENT_3 = 203L;
    private static final Long TREATMENT_4 = 204L;
    private static final Long TREATMENT_8 = 208L;
    private static final Long PRESTATION_7 = 307L;
    private static final Long PRESTATION_8 = 308L;
    private static final Long PRESTATION_9 = 309L;
    private static final Long STEP_70 = 470L;
    private static final Long STEP_71 = 471L;
    private static final Long STEP_5 = 605L;
    private static final Long STEP_6 = 606L;
    private static final Long TYPE_4 = 504L;
    private static final Long TYPE_9 = 509L;
    private static final Long TYPE_12 = 512L;
    private static final Long CATALOG_TREATMENT = 901L;
    private static final Long CATALOG_TREATMENT_7 = 907L;
    private static final Long PROMOTION_3 = 903L;

    private static final Duration WINDOW = Duration.ofHours(48);
    private static final String STORED_OBSERVATION = "observación original";
    private static final String CORRECTION_OBSERVATION = "Error de carga, era el diente 26";
    private static final BigDecimal DEFAULT_PRICE = new BigDecimal("1000");

    @Mock private AuthenticatedUserService authenticatedUserService;
    @Mock private ConsultationInstanceQueryService consultationInstanceQueryService;
    @Mock private IConsultationInstanceRepository consultationInstanceRepository;
    @Mock private IConsultationRepository consultationRepository;
    @Mock private ConsultationInstanceDomainService consultationInstanceDomainService;
    @Mock private ConsultationInstanceCorrectionDomainService consultationInstanceCorrectionDomainService;
    @Mock private ConsultationEventService consultationEventService;
    @Mock private TreatmentInstanceQueryService treatmentInstanceQueryService;
    @Mock private ITreatmentInstanceRepository treatmentInstanceRepository;
    @Mock private ITreatmentInstanceHistoryRepository treatmentInstanceHistoryRepository;
    @Mock private TreatmentInstanceDomainService treatmentInstanceDomainService;
    @Mock private PrestationInstanceQueryService prestationInstanceQueryService;
    @Mock private IPrestationInstanceRepository prestationInstanceRepository;
    @Mock private PrestationInstanceDomainService prestationInstanceDomainService;
    @Mock private IPrestationStepInstanceRepository prestationStepInstanceRepository;
    @Mock private PrestationStepInstanceQueryService prestationStepInstanceQueryService;
    @Mock private IPrestationStepInstanceHistoryRepository prestationStepInstanceHistoryRepository;
    @Mock private TreatmentService treatmentService;
    @Mock private PrestationTypeService prestationTypeService;
    @Mock private PrestationStepService prestationStepService;
    @Mock private IPrestationStepRepository prestationStepRepository;
    @Mock private PromotionQueryService promotionQueryService;
    @Mock private PromotionDomainService promotionDomainService;
    @Mock private PrestationTypePriceService prestationTypePriceService;
    @Mock private ISystemParameterService systemParameterService;
    @Mock private IPaymentDetailRepository paymentDetailRepository;
    @Mock private ScopeDomainService scopeDomainService;
    @Mock private ScopeMapper scopeMapper;
    @Mock private DentistSpecialtyDomainService dentistSpecialtyDomainService;
    @Mock private MessageSource messageSource;

    @InjectMocks private UpdateConsultationInstanceUseCase useCase;

    @Captor private ArgumentCaptor<Collection<Long>> idsCaptor;
    @Captor private ArgumentCaptor<TreatmentInstance> treatmentCaptor;
    @Captor private ArgumentCaptor<PrestationInstance> prestationCaptor;
    @Captor private ArgumentCaptor<TreatmentInstanceHistory> treatmentHistoryCaptor;
    @Captor private ArgumentCaptor<PrestationStepInstanceHistory> stepHistoryCaptor;
    @Captor private ArgumentCaptor<HistoryContext> contextCaptor;
    @Captor private ArgumentCaptor<Collection<LocalDateTime>> anchorRowsCaptor;
    @Captor private ArgumentCaptor<ConsultationEvent> eventCaptor;
    @Captor private ArgumentCaptor<List<PrestationInstance>> prestationListCaptor;

    private final AtomicLong ids = new AtomicLong(1000);
    private final AtomicLong rowIds = new AtomicLong(7000);

    // "Base de datos" en memoria que leen las respuestas lenient de los repositorios.
    private final Map<Long, TreatmentInstance> treatments = new LinkedHashMap<>();
    private final Map<Long, PrestationInstance> prestations = new LinkedHashMap<>();
    private final Map<Long, List<PrestationStepInstance>> stepsByPrestation = new LinkedHashMap<>();
    private final List<PrestationStepInstanceHistory> stepRows = new ArrayList<>();
    private final List<TreatmentInstanceHistory> treatmentRows = new ArrayList<>();
    private final Map<Long, Treatment> treatmentCatalog = new LinkedHashMap<>();
    private final Map<Long, PrestationType> typeCatalog = new LinkedHashMap<>();
    private final Map<Long, PrestationStep> catalogStepsById = new LinkedHashMap<>();
    private final Map<Long, List<PrestationStep>> catalogStepsByType = new LinkedHashMap<>();
    private final Map<Long, Promotion> promotions = new LinkedHashMap<>();
    private final Set<Long> prestationIdsWithPayment = new HashSet<>();
    private final List<Long> disabledRowIds = new ArrayList<>();

    private final AtomicReference<LocalDateTime> instanceCreatedAt = new AtomicReference<>();
    private final AtomicReference<String> instanceObservation = new AtomicReference<>(STORED_OBSERVATION);

    private Patient patient;
    private Dentist dentistPerez;
    private UserSec authUser;
    private Consultation consultation;
    private ConsultationInstance instance;
    private ConsultationInstance otherInstance;
    private Set<DentistSpecialty> treatmentSpecialties;
    private Treatment catalogTreatment;
    private Treatment catalogTreatment7;
    private Promotion promotion3;
    private PrestationType type4;
    private PrestationType type9;

    @BeforeEach
    void setUpFixture() {
        patient = mock(Patient.class);
        lenient().when(patient.getId()).thenReturn(PATIENT_ID);
        dentistPerez = mock(Dentist.class);
        authUser = mock(UserSec.class);
        lenient().when(authenticatedUserService.getAuthenticatedUser()).thenReturn(authUser);

        consultation = mock(Consultation.class);
        lenient().when(consultation.getId()).thenReturn(CONSULTATION_ID);
        lenient().when(consultation.getPatient()).thenReturn(patient);
        lenient().when(consultation.getDentist()).thenReturn(dentistPerez);

        instanceCreatedAt.set(hoursAgo(1));
        instance = mock(ConsultationInstance.class);
        lenient().when(instance.getId()).thenReturn(INSTANCE_ID);
        lenient().when(instance.getConsultation()).thenReturn(consultation);
        lenient().when(instance.getCreatedAt()).thenAnswer(inv -> instanceCreatedAt.get());
        lenient().when(instance.getObservation()).thenAnswer(inv -> instanceObservation.get());
        lenient().doAnswer(inv -> {
            instanceObservation.set(inv.getArgument(0));
            return null;
        }).when(instance).updateObservation(any());
        otherInstance = mock(ConsultationInstance.class);
        lenient().when(otherInstance.getId()).thenReturn(OTHER_INSTANCE_ID);

        // Catálogos base.
        treatmentSpecialties = Set.of(mock(DentistSpecialty.class));
        catalogTreatment = catalogTreatment(CATALOG_TREATMENT, "Prótesis removible", treatmentSpecialties);
        catalogTreatment7 = catalogTreatment(CATALOG_TREATMENT_7, "Prótesis fija", Set.of());
        promotion3 = mock(Promotion.class);
        lenient().when(promotion3.getId()).thenReturn(PROMOTION_3);
        lenient().when(promotion3.calculateAmount(any())).thenReturn(new BigDecimal("100"));
        promotions.put(PROMOTION_3, promotion3);
        type4 = type(TYPE_4, false, PrestationScopeType.TOOTH);
        type9 = type(TYPE_9, false, PrestationScopeType.TOOTH);
        type(TYPE_12, false, PrestationScopeType.TOOTH);

        stubFlowEntryPoints();
        stubBatchReads();
        stubPersistence();
        stubDomainDefaults();
    }

    /** Pasos 1 y 2.1: instancia con lock, acceso, última instancia, ventana y usuario. */
    private void stubFlowEntryPoints() {
        lenient().when(consultationInstanceQueryService.findByIdForUpdate(INSTANCE_ID)).thenReturn(instance);
        lenient().when(consultationInstanceDomainService.canCorrect(consultation, authUser)).thenReturn(true);
        lenient().when(consultationInstanceRepository.findFirstByConsultationPatientIdOrderByCreatedAtDescIdDesc(PATIENT_ID))
                .thenReturn(Optional.of(instance));
        lenient().when(systemParameterService.getByKey(SystemParameterKey.CONSULTATION_INSTANCE_CORRECTIONS)).thenReturn("48");
        // Paso 1.5: por defecto no hay ninguna consulta posterior de Marta en atención.
        lenient().when(consultationRepository.existsByPatientIdAndStatusAndIdGreaterThan(PATIENT_ID, ConsultationStatusType.IN_CONSULTATION, CONSULTATION_ID))
                .thenReturn(false);
    }

    /** Lecturas por lote (T-02): devuelven lo registrado en la "base de datos" en memoria, con el estado vivo de cada mock. */
    private void stubBatchReads() {
        lenient().when(treatmentInstanceQueryService.findAllByIdsAndPatientId(any(), eq(PATIENT_ID)))
                .thenAnswer(inv -> byIds(treatments, inv.getArgument(0)));
        lenient().when(prestationInstanceQueryService.findAllByIdsAndPatientId(any(), eq(PATIENT_ID)))
                .thenAnswer(inv -> byIds(prestations, inv.getArgument(0)));
        lenient().when(prestationStepInstanceRepository.findByPrestationInstanceIn(any())).thenAnswer(inv -> {
            List<PrestationInstance> requested = inv.getArgument(0);
            List<PrestationStepInstance> result = new ArrayList<>();
            for (PrestationInstance p : requested) {
                for (PrestationStepInstance s : stepsByPrestation.getOrDefault(p.getId(), List.of())) {
                    if (Boolean.TRUE.equals(s.getEnabled())) {
                        result.add(s);
                    }
                }
            }
            return result;
        });
        lenient().when(treatmentService.findAllByIds(any())).thenAnswer(inv -> byIds(treatmentCatalog, inv.getArgument(0)));
        lenient().when(prestationTypeService.findAllByIds(any())).thenAnswer(inv -> byIds(typeCatalog, inv.getArgument(0)));
        lenient().when(prestationStepService.findAllByIds(any())).thenAnswer(inv -> byIds(catalogStepsById, inv.getArgument(0)));
        lenient().when(promotionQueryService.findAllByIds(any())).thenAnswer(inv -> byIds(promotions, inv.getArgument(0)));
        lenient().when(prestationStepRepository.findByPrestationIdInFetchStep(any())).thenAnswer(inv -> {
            Collection<Long> typeIds = inv.getArgument(0);
            List<PrestationStep> result = new ArrayList<>();
            for (Long typeId : typeIds) {
                result.addAll(catalogStepsByType.getOrDefault(typeId, List.of()));
            }
            return result;
        });
        lenient().when(paymentDetailRepository.findPrestationInstanceIdsWithPayment(any())).thenAnswer(inv -> {
            Collection<Long> requested = inv.getArgument(0);
            return requested.stream().filter(prestationIdsWithPayment::contains).distinct().toList();
        });
        lenient().when(prestationInstanceRepository.findByTreatmentInstanceIdIn(any())).thenAnswer(inv -> {
            Collection<Long> treatmentIds = inv.getArgument(0);
            return prestations.values().stream()
                    .filter(p -> Boolean.TRUE.equals(p.getEnabled()))
                    .filter(p -> p.getTreatmentInstance() != null && treatmentIds.contains(p.getTreatmentInstance().getId()))
                    .toList();
        });
        lenient().when(prestationInstanceRepository.findByOriginTreatmentInstanceIdIn(any())).thenAnswer(inv -> {
            Collection<Long> treatmentIds = inv.getArgument(0);
            return prestations.values().stream()
                    .filter(p -> Boolean.TRUE.equals(p.getEnabled()))
                    .filter(p -> p.getOriginTreatmentInstance() != null && treatmentIds.contains(p.getOriginTreatmentInstance().getId()))
                    .toList();
        });
        lenient().when(treatmentInstanceRepository.findActiveByPatientId(PATIENT_ID)).thenAnswer(inv ->
                treatments.values().stream().filter(t -> Boolean.TRUE.equals(t.getEnabled())).toList());
        lenient().when(prestationInstanceRepository.findInProgressByPatientId(PATIENT_ID)).thenAnswer(inv ->
                prestations.values().stream()
                        .filter(p -> Boolean.TRUE.equals(p.getEnabled()) && p.getStatus() == PrestationInstanceStatus.IN_PROGRESS)
                        .toList());
        lenient().when(prestationStepInstanceHistoryRepository.findByPrestationStepInstanceIdIn(any())).thenAnswer(inv -> {
            Collection<Long> stepIds = inv.getArgument(0);
            return stepRows.stream()
                    .filter(r -> Boolean.TRUE.equals(r.getEnabled()) && stepIds.contains(r.getPrestationStepInstance().getId()))
                    .toList();
        });
        lenient().when(prestationStepInstanceHistoryRepository.findDisabledByConsultationInstanceIdAndPrestationStepInstanceIdIn(eq(INSTANCE_ID), any()))
                .thenAnswer(inv -> {
                    Collection<Long> stepIds = inv.getArgument(1);
                    return stepRows.stream()
                            .filter(r -> !Boolean.TRUE.equals(r.getEnabled()) && INSTANCE_ID.equals(r.getConsultationInstance().getId())
                                    && stepIds.contains(r.getPrestationStepInstance().getId()))
                            .toList();
                });
        lenient().when(treatmentInstanceHistoryRepository.findByTreatmentInstanceIdIn(any())).thenAnswer(inv -> {
            Collection<Long> treatmentIds = inv.getArgument(0);
            return treatmentRows.stream()
                    .filter(r -> Boolean.TRUE.equals(r.getEnabled()) && treatmentIds.contains(r.getTreatmentInstance().getId()))
                    .toList();
        });
        lenient().when(treatmentInstanceHistoryRepository.findDisabledByConsultationInstanceIdAndTreatmentInstanceIdIn(eq(INSTANCE_ID), any()))
                .thenAnswer(inv -> {
                    Collection<Long> treatmentIds = inv.getArgument(1);
                    return treatmentRows.stream()
                            .filter(r -> !Boolean.TRUE.equals(r.getEnabled()) && INSTANCE_ID.equals(r.getConsultationInstance().getId())
                                    && treatmentIds.contains(r.getTreatmentInstance().getId()))
                            .toList();
                });
    }

    /** Simula el save de JPA: asigna id y createdAt a lo que el use case construye y lo suma a la base en memoria. */
    private void stubPersistence() {
        lenient().when(treatmentInstanceRepository.save(any(TreatmentInstance.class))).thenAnswer(inv -> {
            TreatmentInstance saved = persisted(inv.getArgument(0));
            treatments.putIfAbsent(saved.getId(), saved);
            return saved;
        });
        lenient().when(prestationInstanceRepository.save(any(PrestationInstance.class))).thenAnswer(inv -> {
            PrestationInstance saved = persisted(inv.getArgument(0));
            prestations.putIfAbsent(saved.getId(), saved);
            return saved;
        });
        lenient().when(prestationStepInstanceRepository.save(any(PrestationStepInstance.class))).thenAnswer(inv -> {
            PrestationStepInstance saved = persisted(inv.getArgument(0));
            Long prestationId = saved.getPrestationInstance().getId();
            List<PrestationStepInstance> known = stepsByPrestation.computeIfAbsent(prestationId, k -> new ArrayList<>());
            if (known.stream().noneMatch(s -> s == saved)) {
                known.add(saved);
            }
            return saved;
        });
        lenient().when(treatmentInstanceHistoryRepository.save(any(TreatmentInstanceHistory.class))).thenAnswer(inv -> persisted(inv.getArgument(0)));
        lenient().when(prestationStepInstanceHistoryRepository.save(any(PrestationStepInstanceHistory.class))).thenAnswer(inv -> persisted(inv.getArgument(0)));
        lenient().when(consultationEventService.create(any(ConsultationEvent.class))).thenAnswer(inv -> persisted(inv.getArgument(0)));
    }

    /** Respuestas por defecto de los domain services de decisión: misma lógica que el service real (los casos las pisan). */
    private void stubDomainDefaults() {
        lenient().when(consultationInstanceCorrectionDomainService.shouldApply(anyBoolean(), any(), any(), any()))
                .thenAnswer(inv -> inv.getArgument(0));
        lenient().when(consultationInstanceCorrectionDomainService.isInWindow(any(), any(), any())).thenAnswer(inv -> {
            LocalDateTime anchor = inv.getArgument(0);
            LocalDateTime now = inv.getArgument(1);
            Duration window = inv.getArgument(2);
            return anchor != null && !now.isAfter(anchor.plus(window));
        });
        lenient().when(consultationInstanceCorrectionDomainService.resolveHistoryAction(any(), any(), any()))
                .thenAnswer(this::defaultHistoryAction);
        // Ancla de nacimiento (D-03): el menor valor de las fechas recibidas. Sin fechas (colección vacía o con nulls) devuelve
        // la de la instancia que se corrige, para que los casos que no tratan el ancla no dependan de ella; el 409 de "sin
        // filas" lo pisa cada caso que lo prueba.
        lenient().when(consultationInstanceCorrectionDomainService.resolveBirthAnchor(any())).thenAnswer(inv -> {
            Collection<LocalDateTime> createdAts = inv.getArgument(0);
            if (createdAts == null) {
                return null;
            }
            return createdAts.stream().filter(java.util.Objects::nonNull).min(Comparator.naturalOrder()).orElse(instanceCreatedAt.get());
        });
        lenient().when(scopeMapper.toScope(any())).thenAnswer(inv -> new ScopeMapperImpl().toScope(inv.getArgument(0)));
        lenient().when(scopeDomainService.sameContent(any(), any())).thenAnswer(inv -> sameScopeContent(inv.getArgument(0), inv.getArgument(1)));
        lenient().when(prestationInstanceDomainService.resolveLocation(any(), any())).thenAnswer(inv -> {
            Scope own = inv.getArgument(0);
            TreatmentInstance parent = inv.getArgument(1);
            return own != null && !own.isEmpty() || parent == null ? own : parent.getScope();
        });
        lenient().when(prestationInstanceDomainService.calculatePrestationInstanceStatus(any(), any())).thenReturn(PrestationInstanceStatus.IN_PROGRESS);
        lenient().when(treatmentInstanceDomainService.calculateTreatmentCondition(any())).thenReturn(TreatmentConditionType.IN_PROGRESS);
        lenient().when(prestationTypePriceService.pricesAtDate(any(), any())).thenAnswer(inv -> {
            Collection<Long> typeIds = inv.getArgument(0);
            Map<Long, BigDecimal> prices = new LinkedHashMap<>();
            if (typeIds != null) {
                typeIds.forEach(id -> prices.put(id, DEFAULT_PRICE));
            }
            return prices;
        });
    }

    // ─── Orden de validación: instancia, acceso, última instancia (D-01, D-02, D-41) ───

    /**
     * CASO: Piden corregir la instancia 999 que no existe.
     * Regla: D-01 — primero la instancia tiene que existir (404); no se lee ni se escribe nada más.
     * Validación: la excepción que se propaga es la misma instancia que lanzó findByIdForUpdate(999L) y no hubo
     * interacciones con consultationInstanceRepository, treatmentInstanceQueryService, prestationInstanceQueryService
     * ni consultationEventService.
     */
    @Test
    void execute_instanceNotFound_throwsNotFoundAndReadsNothingElse() {
        NotFoundException notFound = new NotFoundException("exception.getConsultationInstanceUseCase.notFound.user", null,
                "exception.getConsultationInstanceUseCase.notFound.log", new Object[]{999L}, LogLevel.WARN);
        when(consultationInstanceQueryService.findByIdForUpdate(999L)).thenThrow(notFound);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(), List.of());

        assertThatThrownBy(() -> useCase.execute(999L, dto)).isSameAs(notFound);

        verifyNoInteractions(consultationInstanceRepository, treatmentInstanceQueryService, prestationInstanceQueryService, consultationEventService);
    }

    /**
     * CASO: Se corrige la instancia 410 (la 10 del plan) con un cambio válido de observación.
     * Regla: D-41 — la instancia se busca con el método que toma el lock PESSIMISTIC_WRITE, nunca con el findById
     * común, y antes de leer la última instancia del paciente.
     * Validación: findByIdForUpdate(410) una vez, findById(any()) nunca, y en orden findByIdForUpdate antes de
     * findFirstByConsultationPatientIdOrderByCreatedAtDescIdDesc(5).
     */
    @Test
    void execute_loadsInstanceWithPessimisticWriteLock_notWithFindById() {
        ConsultationInstanceUpdateRequestDTO dto = request("texto nuevo", List.of(), List.of());

        useCase.execute(INSTANCE_ID, dto);

        verify(consultationInstanceQueryService, times(1)).findByIdForUpdate(INSTANCE_ID);
        verify(consultationInstanceQueryService, never()).findById(any());
        InOrder order = inOrder(consultationInstanceQueryService, consultationInstanceRepository);
        order.verify(consultationInstanceQueryService).findByIdForUpdate(INSTANCE_ID);
        order.verify(consultationInstanceRepository).findFirstByConsultationPatientIdOrderByCreatedAtDescIdDesc(PATIENT_ID);
    }

    /**
     * CASO: Otro odontólogo con solo el rol DENTIST quiere corregir la consulta de Marta, que atendió Pérez:
     * canCorrect responde false.
     * Regla: D-01 — se ve igual que una inexistente (404, no 403) y no se mira la última instancia.
     * Validación: canCorrect recibe la consulta de la instancia y el usuario autenticado; NotFoundException con la
     * clave exception.getConsultationInstanceUseCase.notFound.user; findFirst...(any()) nunca.
     */
    @Test
    void execute_onlyDentistNotAssigned_throwsNotFoundWithoutValidatingMore() {
        when(consultationInstanceDomainService.canCorrect(consultation, authUser)).thenReturn(false);
        ConsultationInstanceUpdateRequestDTO dto = request("texto nuevo", List.of(), List.of());

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto))
                .isInstanceOf(NotFoundException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getUserMessageKey()).isEqualTo("exception.getConsultationInstanceUseCase.notFound.user"));

        verify(consultationInstanceDomainService).canCorrect(consultation, authUser);
        verify(consultationInstanceRepository, never()).findFirstByConsultationPatientIdOrderByCreatedAtDescIdDesc(any());
    }

    /**
     * CASO: El usuario de administración (canCorrect devuelve true) corrige la consulta de Pérez y suma un
     * tratamiento nuevo en el diente 16.
     * Regla: D-01 y D-04 — la especialidad se valida contra el odontólogo de la consulta, no contra quien corrige.
     * Validación: validateAllowed(dentistPerez, especialidades del tratamiento, su label) una vez; ninguna llamada
     * con otro Dentist.
     */
    @Test
    void execute_userWithOtherRole_validatesSpecialtyAgainstConsultationDentist() {
        when(consultationInstanceDomainService.canCorrect(consultation, authUser)).thenReturn(true);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION,
                List.of(newTreatmentItem("t1", scopeDto(Tooth.T16), CATALOG_TREATMENT, TreatmentConditionType.REQUIRED)), List.of());

        useCase.execute(INSTANCE_ID, dto);

        verify(dentistSpecialtyDomainService, times(1)).validateAllowed(dentistPerez, treatmentSpecialties, "Prótesis removible");
        verify(dentistSpecialtyDomainService, never()).validateAllowed(argThat((Dentist d) -> d != dentistPerez), any(), any());
    }

    /**
     * CASO: Marta ya tiene la consulta 5 (411) y piden corregir la 4 (410).
     * Regla: D-02 — si hay una posterior es 409 y no se valida nada más.
     * Validación: validateIsLatest(instance, latest) con esos objetos; la excepción se propaga; sin interacciones
     * con treatmentInstanceQueryService, prestationInstanceQueryService ni systemParameterService.
     */
    @Test
    void execute_hasLaterInstance_throwsConflictWithoutReadingNodes() {
        ConsultationInstance latest = mock(ConsultationInstance.class);
        lenient().when(latest.getId()).thenReturn(LATEST_INSTANCE_ID);
        when(consultationInstanceRepository.findFirstByConsultationPatientIdOrderByCreatedAtDescIdDesc(PATIENT_ID)).thenReturn(Optional.of(latest));
        ConflictException conflict = conflict("exception.consultationInstanceCorrectionDomainService.validateIsLatest.user");
        doThrow(conflict).when(consultationInstanceCorrectionDomainService).validateIsLatest(instance, latest);
        ConsultationInstanceUpdateRequestDTO dto = request("texto nuevo", List.of(), List.of());

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto)).isSameAs(conflict);

        verify(consultationInstanceCorrectionDomainService).validateIsLatest(instance, latest);
        verifyNoInteractions(treatmentInstanceQueryService, prestationInstanceQueryService, systemParameterService);
    }

    /**
     * CASO: Marta tiene la consulta 5 en atención y piden corregir la instancia de la consulta 900 (la 4 del plan);
     * la instancia es la última (validateIsLatest no lanza).
     * Regla: D-02 — con una consulta posterior en IN_CONSULTATION es 409 y no se lee ningún nodo.
     * Validación: la excepción de validateNoAttentionInProgress(true) se propaga; en orden validateIsLatest,
     * existsByPatientIdAndStatusAndIdGreaterThan(5, IN_CONSULTATION, 900) y validateNoAttentionInProgress(true); sin
     * interacciones con treatmentInstanceQueryService, prestationInstanceQueryService ni systemParameterService.
     */
    @Test
    void execute_attentionStartedOnLaterConsultation_throwsConflictWithoutReadingNodes() {
        when(consultationRepository.existsByPatientIdAndStatusAndIdGreaterThan(PATIENT_ID, ConsultationStatusType.IN_CONSULTATION, CONSULTATION_ID))
                .thenReturn(true);
        ConflictException conflict = conflict("exception.consultationInstanceCorrectionDomainService.validateNoAttentionInProgress.user");
        doThrow(conflict).when(consultationInstanceCorrectionDomainService).validateNoAttentionInProgress(true);
        ConsultationInstanceUpdateRequestDTO dto = request("texto nuevo", List.of(), List.of());

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto)).isSameAs(conflict);

        InOrder order = inOrder(consultationInstanceCorrectionDomainService, consultationRepository);
        order.verify(consultationInstanceCorrectionDomainService).validateIsLatest(instance, instance);
        order.verify(consultationRepository).existsByPatientIdAndStatusAndIdGreaterThan(PATIENT_ID, ConsultationStatusType.IN_CONSULTATION, CONSULTATION_ID);
        order.verify(consultationInstanceCorrectionDomainService).validateNoAttentionInProgress(true);
        verifyNoInteractions(treatmentInstanceQueryService, prestationInstanceQueryService, systemParameterService);
    }

    /**
     * CASO: Marta no tiene ninguna consulta posterior en atención y piden corregir la observación de la instancia.
     * Regla: D-02 — sin consulta posterior en atención el flujo sigue y lee la ventana (paso 2.1).
     * Validación: validateNoAttentionInProgress(false) una vez y nunca con true; en orden esa llamada y después
     * systemParameterService.getByKey(CONSULTATION_INSTANCE_CORRECTIONS).
     */
    @Test
    void execute_noLaterConsultationInAttention_continuesToLoadWindow() {
        when(consultationRepository.existsByPatientIdAndStatusAndIdGreaterThan(PATIENT_ID, ConsultationStatusType.IN_CONSULTATION, CONSULTATION_ID))
                .thenReturn(false);
        ConsultationInstanceUpdateRequestDTO dto = request("texto nuevo", List.of(), List.of());

        useCase.execute(INSTANCE_ID, dto);

        verify(consultationInstanceCorrectionDomainService, times(1)).validateNoAttentionInProgress(false);
        verify(consultationInstanceCorrectionDomainService, never()).validateNoAttentionInProgress(true);
        InOrder order = inOrder(consultationInstanceCorrectionDomainService, systemParameterService);
        order.verify(consultationInstanceCorrectionDomainService).validateNoAttentionInProgress(false);
        order.verify(systemParameterService).getByKey(SystemParameterKey.CONSULTATION_INSTANCE_CORRECTIONS);
    }

    // ─── Ventana y lectura por lote (D-03, D-40, T-02) ───

    /**
     * CASO: La ventana configurada es "48"; el request cambia la observation y trae además un tratamiento existente
     * (3) y dos prestaciones existentes (7 y 8), todos con ubicación igual a la guardada, cada uno con un createdAt
     * distinto (así hay varias comparaciones contra la ventana y una lectura por nodo se detectaría). El tratamiento y
     * los steps de las dos prestaciones tienen filas de historial vivas de tres instancias distintas (hace 50, 40 y
     * 30 horas), con createdAt conocidos y distintos del createdAt de cada entidad.
     * Regla: D-03 — la ventana llega como Duration.ofHours(48) a cada chequeo y `now` se fija una sola vez; las anclas
     * son la de la instancia para la observation y la de las instancias de las filas para tratamiento y prestaciones.
     * Validación: getByKey(CONSULTATION_INSTANCE_CORRECTIONS) una sola vez; en todas las llamadas del flujo a
     * shouldApply, isInWindow y resolveHistoryAction la ventana es Duration.ofHours(48) y el `now` es el mismo;
     * shouldApply se llamó con el createdAt de la instancia y con los de las instancias de las filas del tratamiento 3
     * y de las prestaciones 7 y 8, y con ningún createdAt de esas entidades.
     */
    @Test
    void execute_readsWindowFromSystemParameter_passesDurationOfHours() {
        when(systemParameterService.getByKey(SystemParameterKey.CONSULTATION_INSTANCE_CORRECTIONS)).thenReturn("48");
        LocalDateTime t3Created = hoursAgo(5);
        LocalDateTime p7Created = hoursAgo(6);
        LocalDateTime p8Created = hoursAgo(7);
        LocalDateTime t3RowInstanceCreated = hoursAgo(50);
        LocalDateTime p7RowInstanceCreated = hoursAgo(40);
        LocalDateTime p8RowInstanceCreated = hoursAgo(30);
        TreatmentInstance t3 = treatment(TREATMENT_3, scope(Tooth.T16), catalogTreatment, TreatmentConditionType.IN_PROGRESS, t3Created);
        treatmentRow(t3, earlierInstance(381L, t3RowInstanceCreated), TreatmentConditionType.IN_PROGRESS, t3RowInstanceCreated, true);
        PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope(Tooth.T26), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, p7Created);
        PrestationStepInstance step70 = step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, p7Created);
        stepRow(step70, earlierInstance(382L, p7RowInstanceCreated), PrestationStepStatus.IN_PROGRESS, p7RowInstanceCreated, true);
        PrestationInstance p8 = prestation(PRESTATION_8, type9, null, null, scope(Tooth.T36), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, p8Created);
        PrestationStepInstance step480 = step(480L, p8, catalogStepOf(TYPE_9, 1), PrestationStepStatus.IN_PROGRESS, p8Created);
        stepRow(step480, earlierInstance(383L, p8RowInstanceCreated), PrestationStepStatus.IN_PROGRESS, p8RowInstanceCreated, true);
        ConsultationInstanceUpdateRequestDTO dto = request("texto nuevo",
                List.of(treatmentItemOf(t3).build()),
                List.of(prestationItemOf(p7).build(), prestationItemOf(p8).build()));

        useCase.execute(INSTANCE_ID, dto);

        verify(systemParameterService, times(1)).getByKey(SystemParameterKey.CONSULTATION_INSTANCE_CORRECTIONS);
        List<LocalDateTime> nows = new ArrayList<>();
        List<Duration> windows = new ArrayList<>();
        List<LocalDateTime> shouldApplyAnchors = new ArrayList<>();
        for (Invocation call : Mockito.mockingDetails(consultationInstanceCorrectionDomainService).getInvocations()) {
            Object[] args = call.getArguments();
            switch (call.getMethod().getName()) {
                case "shouldApply" -> {
                    shouldApplyAnchors.add((LocalDateTime) args[1]);
                    nows.add((LocalDateTime) args[2]);
                    windows.add((Duration) args[3]);
                }
                case "isInWindow" -> {
                    nows.add((LocalDateTime) args[1]);
                    windows.add((Duration) args[2]);
                }
                case "resolveHistoryAction" -> {
                    nows.add((LocalDateTime) args[1]);
                    windows.add((Duration) args[2]);
                }
                default -> {
                }
            }
        }
        assertThat(shouldApplyAnchors).contains(instanceCreatedAt.get(), t3RowInstanceCreated, p7RowInstanceCreated, p8RowInstanceCreated);
        assertThat(shouldApplyAnchors).doesNotContain(t3Created, p7Created, p8Created);
        assertThat(windows).containsOnly(Duration.ofHours(48));
        assertThat(new HashSet<>(nows)).hasSize(1);
    }

    /**
     * CASO: El request manda el tratamiento 1 y 2 como ítems, el 3 como padre de una prestación y el 4 como origen.
     * Regla: D-40 y T-02 — los cuatro ids se piden en una sola búsqueda por lote. La observation cambia para que el
     * PUT tenga cambio neto (no es parte de la regla).
     * Validación: findAllByIdsAndPatientId(captor, 5) una vez y el captor trae exactamente 201, 202, 203 y 204 sin
     * repetidos y en cualquier orden; findByIdAndPatientId(any(), any()) nunca.
     */
    @Test
    void execute_requestNamesTreatmentIdsInAllPlaces_loadsAllByIdsInOneCall() {
        TreatmentInstance t1 = treatment(TREATMENT_1, scope(Tooth.T16), catalogTreatment, TreatmentConditionType.REQUIRED, hoursAgo(2));
        TreatmentInstance t2 = treatment(TREATMENT_2, scope(Tooth.T26), catalogTreatment, TreatmentConditionType.REQUIRED, hoursAgo(2));
        TreatmentInstance t3 = treatment(TREATMENT_3, scope(Tooth.T36), catalogTreatment, TreatmentConditionType.IN_PROGRESS, hoursAgo(2));
        TreatmentInstance t4 = treatment(TREATMENT_4, scope(Tooth.T46), catalogTreatment, TreatmentConditionType.IN_PROGRESS, hoursAgo(2));
        PrestationInstance p7 = prestation(PRESTATION_7, type4, t3, t4, Scope.empty(), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(2));
        step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(2));
        ConsultationInstanceUpdateRequestDTO dto = request("otra observación",
                List.of(treatmentItemOf(t1).build(), treatmentItemOf(t2).build()),
                List.of(prestationItemOf(p7).build()));

        useCase.execute(INSTANCE_ID, dto);

        verify(treatmentInstanceQueryService, times(1)).findAllByIdsAndPatientId(idsCaptor.capture(), eq(PATIENT_ID));
        assertThat(idsCaptor.getValue()).containsExactlyInAnyOrder(TREATMENT_1, TREATMENT_2, TREATMENT_3, TREATMENT_4);
        verify(treatmentInstanceQueryService, never()).findByIdAndPatientId(any(), any());
    }

    /**
     * CASO: Piden corregir el step 99, que no es de la prestación 7 (sus steps vivos son 70 y 71).
     * Regla: D-40 — un step con id que no es de su prestación se ve como inexistente (404). El ítem manda además los
     * steps 70 y 71 para que el único defecto sea el 99 y no la regla de "todos los steps vivos".
     * Validación: NotFoundException con la clave exception.prestationStepInstanceQueryService.notFoundForPrestation.user;
     * prestationStepInstanceRepository.save(any()) nunca.
     */
    @Test
    void execute_stepIdOfAnotherPrestation_throwsNotFound() {
        PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope(Tooth.T16), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(2));
        PrestationStepInstance step70 = step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(2));
        PrestationStepInstance step71 = step(STEP_71, p7, catalogStepOf(TYPE_4, 2), PrestationStepStatus.IN_PROGRESS, hoursAgo(2));
        PrestationInstanceUpdateRequestDTO item = prestationItemOf(p7)
                .steps(stepItemOf(step70), stepItemOf(step71), new StepUpdateRequestDTO(99L, null, PrestationStepStatus.FINISHED, true))
                .build();
        ConsultationInstanceUpdateRequestDTO dto = request("texto nuevo", List.of(), List.of(item));

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto))
                .isInstanceOf(NotFoundException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getUserMessageKey()).isEqualTo("exception.prestationStepInstanceQueryService.notFoundForPrestation.user"));

        verify(prestationStepInstanceRepository, never()).save(any());
    }

    /**
     * CASO: Viajan las prestaciones 7 y 8 de Marta (sin cambios); la observation cambia para que el PUT tenga
     * cambio neto (no es parte de la regla).
     * Regla: D-13, D-16 y T-02 — los pagos se consultan en una sola llamada por lote.
     * Validación: findPrestationInstanceIdsWithPayment(captor) una vez; el captor trae exactamente 307 y 308.
     */
    @Test
    void execute_existingPrestationsTravel_asksPaymentIdsInOneCall() {
        TreatmentInstance t3 = treatment(TREATMENT_3, scope(Tooth.T16), catalogTreatment, TreatmentConditionType.IN_PROGRESS, hoursAgo(2));
        PrestationInstance p7 = prestation(PRESTATION_7, type4, t3, null, Scope.empty(), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(2));
        step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(2));
        PrestationInstance p8 = prestation(PRESTATION_8, type9, t3, null, Scope.empty(), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(2));
        step(480L, p8, catalogStepOf(TYPE_9, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(2));
        ConsultationInstanceUpdateRequestDTO dto = request("otra observación", List.of(),
                List.of(prestationItemOf(p7).build(), prestationItemOf(p8).build()));

        useCase.execute(INSTANCE_ID, dto);

        verify(paymentDetailRepository, times(1)).findPrestationInstanceIdsWithPayment(idsCaptor.capture());
        assertThat(idsCaptor.getValue()).containsExactlyInAnyOrder(PRESTATION_7, PRESTATION_8);
    }

    // ─── Validación del request contra lo persistido (D-08, D-42, D-03) ───

    /**
     * CASO: La prestación 7 de Marta es del tipo 504 (el 4 del plan) y llega con el tipo 512 (el 12 del plan).
     * Regla: D-42 — el tipo de una prestación existente nunca se edita; se rechaza antes de aplicar nada.
     * Validación: validateTypeUnchanged(prestation7, 512) lanza ConflictException y se propaga;
     * prestation7.changeScope(any()) y prestationInstanceRepository.save(any()) nunca.
     */
    @Test
    void execute_prestationTypeDiffers_callsValidateTypeUnchangedAndStops() {
        PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope(Tooth.T16), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(2));
        step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(2));
        ConflictException conflict = conflict("exception.prestationInstanceDomainService.validateTypeUnchanged.user");
        doThrow(conflict).when(prestationInstanceDomainService).validateTypeUnchanged(p7, TYPE_12);
        ConsultationInstanceUpdateRequestDTO dto = request("texto nuevo", List.of(),
                List.of(prestationItemOf(p7).typeId(TYPE_12).build()));

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto)).isSameAs(conflict);

        verify(prestationInstanceDomainService).validateTypeUnchanged(p7, TYPE_12);
        verify(p7, never()).changeScope(any());
        verify(prestationInstanceRepository, never()).save(any());
    }

    /**
     * CASO: La prestación 7 tiene los steps vivos 70 y 71 y el request trae solo el 70 (con estado distinto).
     * Regla: D-08 — de una prestación que viaja tienen que venir todos sus steps vivos; una baja se declara con
     * enabled = false, nunca por ausencia.
     * Validación: ConflictException con clave exception.updateConsultationInstanceUseCase.missingLiveStep.user;
     * step70.applyStatus(any()) nunca.
     */
    @Test
    void execute_missingLiveStepOfTravelingPrestation_throwsConflict() {
        PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope(Tooth.T16), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(2));
        PrestationStepInstance step70 = step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(2));
        step(STEP_71, p7, catalogStepOf(TYPE_4, 2), PrestationStepStatus.IN_PROGRESS, hoursAgo(2));
        PrestationInstanceUpdateRequestDTO item = prestationItemOf(p7)
                .steps(new StepUpdateRequestDTO(STEP_70, null, PrestationStepStatus.FINISHED, true))
                .build();
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(), List.of(item));

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto))
                .isInstanceOf(ConflictException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getUserMessageKey()).isEqualTo("exception.updateConsultationInstanceUseCase.missingLiveStep.user"));

        verify(step70, never()).applyStatus(any());
    }

    /**
     * CASO: La ubicación (scope propio) de la prestación 7, que pertenece a la consulta 1 guardada hace 3 días (así lo
     * dicen las filas de historial vivas de sus steps), llega distinta (diente 16 a 26). El createdAt del registro de la
     * prestación y de su step es de hace 1 hora (dentro de ventana).
     * Regla: D-03 — un campo de nacimiento distinto fuera de ventana es 409 y no se cambia nada; la ventana se mide
     * desde la instancia de nacimiento (resolveBirthAnchor), no desde el createdAt del registro.
     * Validación: resolveBirthAnchor devuelve el createdAt de la instancia 1; shouldApply(true, createdAt de la
     * instancia 1, any, 48h) lanza ConflictException y se propaga; prestation7.changeScope(any()) y
     * consultationEventService.create(any()) nunca.
     */
    @Test
    void execute_changedFieldOutsideWindow_throwsConflictAndAppliesNothing() {
        LocalDateTime instance1Created = hoursAgo(72);
        ConsultationInstance instance1 = earlierInstance(381L, instance1Created);
        Scope scope16 = scope(Tooth.T16);
        Scope scope26 = scope(Tooth.T26);
        PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope16, PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(1));
        PrestationStepInstance step70 = step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(1));
        stepRow(step70, instance1, PrestationStepStatus.IN_PROGRESS, instance1Created, true);
        ScopeRequestDTO dto26 = scopeDto(Tooth.T26);
        when(scopeMapper.toScope(dto26)).thenReturn(scope26);
        when(scopeDomainService.sameContent(scope16, scope26)).thenReturn(false);
        ConflictException conflict = conflict("exception.consultationInstanceCorrectionDomainService.shouldApply.outsideWindow.user");
        doThrow(conflict).when(consultationInstanceCorrectionDomainService).shouldApply(eq(true), eq(instance1Created), any(LocalDateTime.class), eq(WINDOW));
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(prestationItemOf(p7).scope(dto26).build()));

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto)).isSameAs(conflict);

        verify(consultationInstanceCorrectionDomainService).shouldApply(eq(true), eq(instance1Created), any(LocalDateTime.class), eq(WINDOW));
        verify(p7, never()).changeScope(any());
        verify(consultationEventService, never()).create(any());
    }

    /**
     * CASO: La prestación 7, que pertenece a la consulta 1 de hace 3 días (filas de historial vivas de sus steps),
     * llega con la misma ubicación mientras Marta corrige la observation.
     * Regla: D-03 y D-27 — lo igual fuera de ventana se ignora sin error, sin reasignar el mismo Scope, y el resto se aplica.
     * Validación: sameContent da true; resolveBirthAnchor devuelve el createdAt de la instancia 1; shouldApply se llama
     * una vez con changed = false y ese createdAt, y nunca con true y esa ancla; prestation7.changeScope(any())
     * nunca; instance.updateObservation("texto nuevo") una vez; respuesta 200.
     */
    @Test
    void execute_unchangedFieldOutsideWindow_isIgnoredWithoutError() {
        LocalDateTime instance1Created = hoursAgo(72);
        ConsultationInstance instance1 = earlierInstance(381L, instance1Created);
        Scope scope16 = scope(Tooth.T16);
        Scope scope16Again = scope(Tooth.T16);
        PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope16, PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(1));
        PrestationStepInstance step70 = step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(1));
        stepRow(step70, instance1, PrestationStepStatus.IN_PROGRESS, instance1Created, true);
        ScopeRequestDTO dto16 = scopeDto(Tooth.T16);
        when(scopeMapper.toScope(dto16)).thenReturn(scope16Again);
        when(scopeDomainService.sameContent(scope16, scope16Again)).thenReturn(true);
        ConsultationInstanceUpdateRequestDTO dto = request("texto nuevo", List.of(),
                List.of(prestationItemOf(p7).scope(dto16).build()));

        Response<Long> result = useCase.execute(INSTANCE_ID, dto);

        verify(consultationInstanceCorrectionDomainService, times(1)).shouldApply(eq(false), eq(instance1Created), any(LocalDateTime.class), eq(WINDOW));
        verify(consultationInstanceCorrectionDomainService, never()).shouldApply(eq(true), eq(instance1Created), any(LocalDateTime.class), any(Duration.class));
        verify(p7, never()).changeScope(any());
        verify(instance, times(1)).updateObservation("texto nuevo");
        assertThat(result.success()).isTrue();
    }

    /**
     * CASO: Prestación 7 nacida en la consulta 1 (hace 10 días). Su step 70 tiene dos filas de historial vivas: una de
     * la instancia 1 y una de esta consulta de hace 1 hora. Primera corrida: cambia el status del step 70 y la ubicación
     * de la prestación. Segunda corrida: cambia solo el status.
     * Regla: D-03 — la ubicación se mide desde la instancia de nacimiento (resolveBirthAnchor sobre las filas de los
     * steps) y el avance del step desde la fila de historial de esta consulta; son dos anclas distintas.
     * Validación: primera corrida, resolveBirthAnchor recibe las fechas de las instancias de las dos filas del step 70
     * y devuelve la de la instancia 1; shouldApply(true, createdAt de la instancia 1, any, 48h) lanza ConflictException.
     * Segunda corrida (solo el status), resolveHistoryAction recibe HistoryContext.liveRowCreatedAt igual al
     * createdAt de la instancia que se corrige (hace 3 h, no el de la fila de esta consulta, de hace 1 h) y ningún
     * shouldApply recibe changed = true: el avance no se mide con el ancla de nacimiento.
     */
    @Test
    void execute_birthAnchorVsAdvanceAnchor_measuresEachFromItsOwnAnchor() {
        LocalDateTime instance1Created = hoursAgo(240);
        LocalDateTime thisInstanceCreated = hoursAgo(3);
        LocalDateTime rowCreated = hoursAgo(1);
        instanceCreatedAt.set(thisInstanceCreated);
        ConsultationInstance instance1 = earlierInstance(381L, instance1Created);
        Scope scope16 = scope(Tooth.T16);
        Scope scope26 = scope(Tooth.T26);
        PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope16, PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(1));
        PrestationStepInstance step70 = step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(1));
        stepRow(step70, instance1, PrestationStepStatus.IN_PROGRESS, instance1Created, true);
        stepRow(step70, instance, PrestationStepStatus.IN_PROGRESS, rowCreated, true);
        ScopeRequestDTO dto26 = scopeDto(Tooth.T26);
        when(scopeMapper.toScope(dto26)).thenReturn(scope26);
        when(scopeDomainService.sameContent(scope16, scope26)).thenReturn(false);
        ConflictException conflict = conflict("exception.consultationInstanceCorrectionDomainService.shouldApply.outsideWindow.user");
        doThrow(conflict).when(consultationInstanceCorrectionDomainService).shouldApply(eq(true), eq(instance1Created), any(LocalDateTime.class), eq(WINDOW));
        StepUpdateRequestDTO finishedStep = new StepUpdateRequestDTO(STEP_70, null, PrestationStepStatus.FINISHED, true);

        ConsultationInstanceUpdateRequestDTO locationAndStatus = request(STORED_OBSERVATION, List.of(),
                List.of(prestationItemOf(p7).scope(dto26).steps(finishedStep).build()));
        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, locationAndStatus)).isSameAs(conflict);
        verify(consultationInstanceCorrectionDomainService, atLeastOnce()).resolveBirthAnchor(anchorRowsCaptor.capture());
        assertThat(anchorRowsCaptor.getAllValues())
                .anySatisfy(createdAts -> assertThat(createdAts).containsExactlyInAnyOrder(instance1Created, thisInstanceCreated));
        verify(consultationInstanceCorrectionDomainService).shouldApply(eq(true), eq(instance1Created), any(LocalDateTime.class), eq(WINDOW));

        clearInvocations(consultationInstanceCorrectionDomainService);
        ConsultationInstanceUpdateRequestDTO onlyStatus = request(STORED_OBSERVATION, List.of(),
                List.of(prestationItemOf(p7).steps(finishedStep).build()));
        useCase.execute(INSTANCE_ID, onlyStatus);

        verify(consultationInstanceCorrectionDomainService).resolveHistoryAction(contextCaptor.capture(), any(LocalDateTime.class), eq(WINDOW));
        assertThat(contextCaptor.getValue().liveRowCreatedAt()).isEqualTo(thisInstanceCreated).isNotEqualTo(rowCreated);
        verify(consultationInstanceCorrectionDomainService, never()).shouldApply(eq(true), any(), any(), any());
    }

    // ─── Dinero (D-13) ───

    /**
     * CASO: La promoción de la prestación 7 cambia (de ninguna a "Marzo 20%") y esa prestación tiene un pago.
     * Regla: D-13 — con pagos no se edita el dinero (409); el segundo argumento es true.
     * Validación: validateMoneyEditable(prestation7, true) lanza ConflictException y se propaga;
     * prestation7.changeMoney(any(), any(), any(), any()) nunca.
     */
    @Test
    void execute_moneyChangedOnPrestationWithPayment_callsValidateMoneyEditableWithTrue() {
        PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope(Tooth.T16), PrestationInstanceStatus.IN_PROGRESS, new BigDecimal("10000"), hoursAgo(2));
        step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(2));
        prestationIdsWithPayment.add(PRESTATION_7);
        ConflictException conflict = conflict("exception.prestationInstanceDomainService.validateMoneyEditable.user");
        doThrow(conflict).when(prestationInstanceDomainService).validateMoneyEditable(p7, true);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(prestationItemOf(p7).promotionId(PROMOTION_3).build()));

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto)).isSameAs(conflict);

        verify(prestationInstanceDomainService).validateMoneyEditable(p7, true);
        verify(p7, never()).changeMoney(any(), any(), any(), any());
    }

    /**
     * CASO: La instancia es de hace 30 horas; la prestación 7 cambia a la promoción 3 y la prestación 8 llega con la
     * promoción 3 que ya tenía. Las dos mitades del plan (cambia, llega igual) van en una sola corrida con dos prestaciones.
     * Regla: D-13 — la vigencia se mide contra el createdAt de la instancia (no contra hoy) y solo si la promoción cambia.
     * Validación: validateValidAt(promotion3, instance.getCreatedAt()) exactamente una vez (la de la prestación 7);
     * si también se validara la que llega igual, serían dos llamadas.
     */
    @Test
    void execute_promotionChanged_validatesValidAtInstanceCreatedAt() {
        LocalDateTime instanceCreated = hoursAgo(30);
        instanceCreatedAt.set(instanceCreated);
        PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope(Tooth.T16), PrestationInstanceStatus.IN_PROGRESS, new BigDecimal("10000"), instanceCreated);
        step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, instanceCreated);
        PrestationInstance p8 = prestation(PRESTATION_8, type9, null, null, scope(Tooth.T26), PrestationInstanceStatus.IN_PROGRESS, new BigDecimal("10000"), instanceCreated);
        p8.changeMoney(promotion3, new BigDecimal("2000"), null, null);
        clearInvocations(p8);
        step(480L, p8, catalogStepOf(TYPE_9, 1), PrestationStepStatus.IN_PROGRESS, instanceCreated);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(prestationItemOf(p7).promotionId(PROMOTION_3).build(), prestationItemOf(p8).build()));

        useCase.execute(INSTANCE_ID, dto);

        verify(promotionDomainService, times(1)).validateValidAt(promotion3, instanceCreated);
    }

    /**
     * CASO: La prestación 7 cuesta 10000 y se le pone la promoción "Marzo 20%" (sin pagos); la promoción calcula 2000.
     * Regla: D-13 — se guarda el monto de promoción calculado y el precio no cambia (no se vuelve a pedir el del día).
     * Validación: prestation7.changeMoney(promotion3, 2000, null, null); pricesAtDate(any(), any()) nunca.
     */
    @Test
    void execute_moneyChangedWithoutPayment_callsChangeMoneyWithCalculatedAmountAndSameType() {
        BigDecimal price = new BigDecimal("10000");
        PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope(Tooth.T16), PrestationInstanceStatus.IN_PROGRESS, price, hoursAgo(2));
        step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(2));
        when(promotion3.calculateAmount(price)).thenReturn(new BigDecimal("2000"));
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(prestationItemOf(p7).promotionId(PROMOTION_3).build()));

        useCase.execute(INSTANCE_ID, dto);

        verify(p7).changeMoney(promotion3, new BigDecimal("2000"), null, null);
        verify(prestationTypePriceService, never()).pricesAtDate(any(), any());
    }

    /**
     * CASO: Marta da de baja la prestación 7, creada hace 1 hora y con un pago.
     * Regla: D-16 — la baja se decide solo con el pago (true); la ventana ya la decidió shouldApply.
     * Validación: validateDisableAllowed(prestation7, true) lanza ConflictException y se propaga;
     * prestation7.disable(any()) nunca.
     */
    @Test
    void execute_prestationDown_callsValidateDisableAllowedWithPayment() {
        LocalDateTime created = hoursAgo(1);
        PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope(Tooth.T16), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, created);
        PrestationStepInstance step70 = step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, created);
        prestationIdsWithPayment.add(PRESTATION_7);
        ConflictException conflict = conflict("exception.prestationInstanceDomainService.validateDisableAllowed.user");
        doThrow(conflict).when(prestationInstanceDomainService).validateDisableAllowed(p7, true);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(prestationItemOf(p7).enabled(false).steps(new StepUpdateRequestDTO(step70.getId(), null, PrestationStepStatus.IN_PROGRESS, false)).build()));

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto)).isSameAs(conflict);

        verify(prestationInstanceDomainService).validateDisableAllowed(p7, true);
        verify(p7, never()).disable(any());
    }

    /**
     * CASO: Marta da de baja la prestación 7, nacida en la consulta 1 hace 60 horas y sin pagos. Su step 70 tiene una
     * fila viva de la instancia 1 (hace 60 h) y una de esta instancia (hace 1 h, dentro de ventana).
     * Regla: D-16 y D-03 — la ventana de la baja la decide shouldApply, medida desde la instancia de nacimiento de la
     * prestación (la fila más antigua entre los steps vivos), no desde la fila más reciente ni desde el createdAt de la
     * prestación; fuera de ventana no se mira el pago ni se aplica la baja.
     * Validación: resolveBirthAnchor devuelve el createdAt de la instancia 1; la excepción de shouldApply(true,
     * createdAt de la instancia 1, any, 48h) se propaga; shouldApply nunca con true y el createdAt de la fila de esta
     * consulta ni el de la prestación; validateDisableAllowed(any(), anyBoolean()) nunca; prestation7.disable(any()) nunca.
     */
    @Test
    void execute_prestationDownOutsideWindow_throwsConflictFromShouldApplyAndNeverChecksPayment() {
        LocalDateTime instance1Created = hoursAgo(60);
        LocalDateTime thisInstanceCreated = hoursAgo(1);
        LocalDateTime p7Created = hoursAgo(5);
        instanceCreatedAt.set(thisInstanceCreated);
        ConsultationInstance instance1 = earlierInstance(381L, instance1Created);
        PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope(Tooth.T16), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, p7Created);
        PrestationStepInstance step70 = step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(1));
        stepRow(step70, instance1, PrestationStepStatus.IN_PROGRESS, instance1Created, true);
        stepRow(step70, instance, PrestationStepStatus.IN_PROGRESS, thisInstanceCreated, true);
        ConflictException conflict = conflict("exception.consultationInstanceCorrectionDomainService.shouldApply.outsideWindow.user");
        doThrow(conflict).when(consultationInstanceCorrectionDomainService).shouldApply(eq(true), eq(instance1Created), any(LocalDateTime.class), eq(WINDOW));
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(prestationItemOf(p7).enabled(false).steps(new StepUpdateRequestDTO(step70.getId(), null, PrestationStepStatus.IN_PROGRESS, false)).build()));

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto)).isSameAs(conflict);

        verify(consultationInstanceCorrectionDomainService).shouldApply(eq(true), eq(instance1Created), any(LocalDateTime.class), eq(WINDOW));
        verify(consultationInstanceCorrectionDomainService, never()).shouldApply(eq(true), eq(thisInstanceCreated), any(LocalDateTime.class), any(Duration.class));
        verify(consultationInstanceCorrectionDomainService, never()).shouldApply(eq(true), eq(p7Created), any(LocalDateTime.class), any(Duration.class));
        verify(prestationInstanceDomainService, never()).validateDisableAllowed(any(), anyBoolean());
        verify(p7, never()).disable(any());
    }

    // ─── Altas: tratamientos y prestaciones nuevos (D-07, D-13, D-40) ───

    /**
     * CASO: "Prótesis removible" nuevo en el diente 16 (tempId "t1", sin condición), referenciado por una prestación
     * nueva; la derivación da IN_PROGRESS.
     * Regla: D-07 — el tratamiento nace con REQUIRED provisional, termina IN_PROGRESS y deja una sola fila de historial.
     * Validación: el tratamiento nuevo guardado (único distinto en el captor) termina con getTreatmentCondition() ==
     * IN_PROGRESS; treatmentInstanceHistoryRepository.save una sola vez, sobre ese tratamiento, con IN_PROGRESS.
     */
    @Test
    void execute_newTreatmentReferenced_isCreatedRequiredAndFinalConditionHasSingleHistoryRow() {
        when(treatmentInstanceDomainService.calculateTreatmentCondition(any())).thenReturn(TreatmentConditionType.IN_PROGRESS);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION,
                List.of(newTreatmentItem("t1", scopeDto(Tooth.T16), CATALOG_TREATMENT, null)),
                List.of(newPrestationItem(TYPE_4, ref("t1"), null, null, null, newStepItem(catalogStepOf(TYPE_4, 1).getId(), PrestationStepStatus.IN_PROGRESS))));

        useCase.execute(INSTANCE_ID, dto);

        verify(treatmentInstanceRepository, atLeastOnce()).save(treatmentCaptor.capture());
        List<TreatmentInstance> savedTreatments = distinct(treatmentCaptor.getAllValues());
        assertThat(savedTreatments).hasSize(1);
        TreatmentInstance created = savedTreatments.get(0);
        assertThat(created.getTreatmentCondition()).isEqualTo(TreatmentConditionType.IN_PROGRESS);
        verify(treatmentInstanceHistoryRepository, times(1)).save(treatmentHistoryCaptor.capture());
        assertThat(treatmentHistoryCaptor.getValue().getTreatmentInstance()).isSameAs(created);
        assertThat(treatmentHistoryCaptor.getValue().getTreatmentCondition()).isEqualTo(TreatmentConditionType.IN_PROGRESS);
    }

    /**
     * CASO: Un diagnóstico "Caries" nuevo en el diente 26, sin ninguna prestación, con condición PREEXISTING.
     * Regla: D-07 — un tratamiento nuevo sin prestación que lo referencie nace con la condición que mandó el front.
     * Validación: la entidad guardada tiene PREEXISTING; una sola fila de historial con PREEXISTING;
     * calculateTreatmentCondition(any()) nunca.
     */
    @Test
    void execute_newTreatmentNotReferenced_isCreatedWithDeclaredCondition() {
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION,
                List.of(newTreatmentItem("t1", scopeDto(Tooth.T26), CATALOG_TREATMENT, TreatmentConditionType.PREEXISTING)), List.of());

        useCase.execute(INSTANCE_ID, dto);

        verify(treatmentInstanceRepository, atLeastOnce()).save(treatmentCaptor.capture());
        List<TreatmentInstance> savedTreatments = distinct(treatmentCaptor.getAllValues());
        assertThat(savedTreatments).hasSize(1);
        assertThat(savedTreatments.get(0).getTreatmentCondition()).isEqualTo(TreatmentConditionType.PREEXISTING);
        verify(treatmentInstanceHistoryRepository, times(1)).save(treatmentHistoryCaptor.capture());
        assertThat(treatmentHistoryCaptor.getValue().getTreatmentCondition()).isEqualTo(TreatmentConditionType.PREEXISTING);
        verify(treatmentInstanceDomainService, never()).calculateTreatmentCondition(any());
    }

    /**
     * CASO: Una prestación nueva apunta al tempId "t9" y el único tratamiento nuevo declara "t1".
     * Regla: D-40 — un tempId sin declarar es 400, no un NullPointerException ni un 404.
     * Validación: BadRequestException con clave exception.createConsultationInstanceUseCase.tempIdNotFound.user y
     * argumento "t9"; prestationInstanceRepository.save(any()) nunca.
     */
    @Test
    void execute_unknownTempId_throwsBadRequest() {
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION,
                List.of(newTreatmentItem("t1", scopeDto(Tooth.T16), CATALOG_TREATMENT, TreatmentConditionType.REQUIRED)),
                List.of(newPrestationItem(TYPE_4, ref("t9"), null, null, null, newStepItem(catalogStepOf(TYPE_4, 1).getId(), PrestationStepStatus.IN_PROGRESS))));

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto))
                .isInstanceOf(BadRequestException.class)
                .satisfies(ex -> {
                    assertThat(((AppException) ex).getUserMessageKey()).isEqualTo("exception.createConsultationInstanceUseCase.tempIdNotFound.user");
                    assertThat(((AppException) ex).getUserArgs()).containsExactly("t9");
                });

        verify(prestationInstanceRepository, never()).save(any());
    }

    /**
     * CASO: La consulta de Marta es de hace 30 horas (ayer o antes) y se corrige hoy: la prestación nueva se guarda
     * con el precio de la fecha de la instancia (8000), no con el de hoy (por defecto 1000 en este fixture).
     * Regla: D-13 — el precio unitario es el vigente al día del createdAt de la instancia.
     * Validación: pricesAtDate(captor, fecha del createdAt de la instancia) una vez, con el id del tipo; la
     * PrestationInstance guardada (captor, real) tiene price 8000 y finalAmount 8000.
     */
    @Test
    void execute_newPrestation_usesPriceAtInstanceCreatedAtDate() {
        LocalDateTime instanceCreated = hoursAgo(30);
        instanceCreatedAt.set(instanceCreated);
        java.time.LocalDate priceDate = instanceCreated.toLocalDate();
        when(prestationTypePriceService.pricesAtDate(typeIds(TYPE_4), eq(priceDate))).thenReturn(Map.of(TYPE_4, new BigDecimal("8000")));
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(newPrestationItem(TYPE_4, null, scopeDto(Tooth.T16), null, null, newStepItem(catalogStepOf(TYPE_4, 1).getId(), PrestationStepStatus.IN_PROGRESS))));

        useCase.execute(INSTANCE_ID, dto);

        verify(prestationTypePriceService).pricesAtDate(idsCaptor.capture(), eq(priceDate));
        assertThat(idsCaptor.getValue()).containsExactly(TYPE_4);
        verify(prestationInstanceRepository, atLeastOnce()).save(prestationCaptor.capture());
        PrestationInstance created = realOnly(prestationCaptor.getAllValues()).get(0);
        assertThat(created.getPrice()).isEqualByComparingTo("8000");
        assertThat(created.getFinalAmount()).isEqualByComparingTo("8000");
    }

    /**
     * CASO: La prestación nueva trae la promoción "Marzo 20%" (promotionId 903).
     * Regla: D-13 — se valida que la promoción estuviera vigente al createdAt de la instancia, no hoy.
     * Validación: validateValidAt(promotion3, instance.getCreatedAt()) y la prestación guardada (captor, real) tiene
     * getPromotion() igual a la promoción.
     */
    @Test
    void execute_newPrestationWithPromotion_validatesValidAtInstanceCreatedAt() {
        LocalDateTime instanceCreated = hoursAgo(30);
        instanceCreatedAt.set(instanceCreated);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(newPrestationItem(TYPE_4, null, scopeDto(Tooth.T16), null, PROMOTION_3, newStepItem(catalogStepOf(TYPE_4, 1).getId(), PrestationStepStatus.IN_PROGRESS))));

        useCase.execute(INSTANCE_ID, dto);

        verify(promotionDomainService).validateValidAt(promotion3, instanceCreated);
        verify(prestationInstanceRepository, atLeastOnce()).save(prestationCaptor.capture());
        assertThat(realOnly(prestationCaptor.getAllValues()).get(0).getPromotion()).isSameAs(promotion3);
    }

    // ─── Observation (D-06) ───

    /**
     * CASO: Marta corrige la observación de una instancia creada hace 1 hora.
     * Regla: D-06 — la observation se mide desde el createdAt de la propia instancia; dentro de ventana se aplica.
     * Validación: shouldApply(true, createdAt de la instancia, any, 48h) devuelve true; instance.updateObservation
     * ("texto nuevo") una vez.
     */
    @Test
    void execute_observationWithinWindow_updatesObservation() {
        LocalDateTime created = instanceCreatedAt.get();
        when(consultationInstanceCorrectionDomainService.shouldApply(eq(true), eq(created), any(LocalDateTime.class), eq(WINDOW))).thenReturn(true);
        ConsultationInstanceUpdateRequestDTO dto = request("texto nuevo", List.of(), List.of());

        useCase.execute(INSTANCE_ID, dto);

        verify(instance, times(1)).updateObservation("texto nuevo");
        verify(consultationInstanceCorrectionDomainService).shouldApply(eq(true), eq(created), any(LocalDateTime.class), eq(WINDOW));
    }

    /**
     * CASO: La observación llega distinta en una instancia creada hace 60 horas.
     * Regla: D-06 y D-03 — fuera de ventana es 409 y no se cambia.
     * Validación: la ConflictException de shouldApply(true, createdAt de la instancia, ...) se propaga;
     * instance.updateObservation(any()) nunca.
     */
    @Test
    void execute_observationOutsideWindow_throwsConflict() {
        LocalDateTime created = hoursAgo(60);
        instanceCreatedAt.set(created);
        ConflictException conflict = conflict("exception.consultationInstanceCorrectionDomainService.shouldApply.outsideWindow.user");
        doThrow(conflict).when(consultationInstanceCorrectionDomainService).shouldApply(eq(true), eq(created), any(LocalDateTime.class), eq(WINDOW));
        ConsultationInstanceUpdateRequestDTO dto = request("texto nuevo", List.of(), List.of());

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto)).isSameAs(conflict);

        verify(instance, never()).updateObservation(any());
    }

    // ─── Ubicación, padre y origen (D-12, D-14, D-20, D-27) ───

    /**
     * CASO: El tratamiento 1 pasa del diente 16 al 26 y cambia de tipo (901 a 907); el tratamiento 2 llega con los
     * mismos dientes en otro orden.
     * Regla: D-12 y D-27 — solo se llama a los métodos de dominio cuando el contenido difiere; el Scope igual no se reasigna.
     * Validación: sameContent(persistido1, nuevo1) = false y sameContent(persistido2, nuevo2) = true; scopeMapper.toScope
     * da un Scope por ítem. treatment1.changeScope(scope26) con ese Scope, treatment1.changeTreatment(catálogo 907)
     * y treatment2.changeScope(any()) nunca.
     */
    @Test
    void execute_changeLocationAndTreatmentId_appliesDomainMethodsOnlyWhenContentDiffers() {
        Scope scope16 = scope(Tooth.T16);
        Scope scope26 = scope(Tooth.T26);
        Scope scope2Stored = scope(Tooth.T16, Tooth.T18);
        Scope scope2New = scope(Tooth.T18, Tooth.T16);
        TreatmentInstance t1 = treatment(TREATMENT_1, scope16, catalogTreatment, TreatmentConditionType.REQUIRED, hoursAgo(2));
        TreatmentInstance t2 = treatment(TREATMENT_2, scope2Stored, catalogTreatment, TreatmentConditionType.REQUIRED, hoursAgo(2));
        ScopeRequestDTO dto26 = scopeDto(Tooth.T26);
        ScopeRequestDTO dto2 = scopeDto(Tooth.T18, Tooth.T16);
        when(scopeMapper.toScope(dto26)).thenReturn(scope26);
        when(scopeMapper.toScope(dto2)).thenReturn(scope2New);
        when(scopeDomainService.sameContent(scope16, scope26)).thenReturn(false);
        when(scopeDomainService.sameContent(scope2Stored, scope2New)).thenReturn(true);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION,
                List.of(treatmentItemOf(t1).scope(dto26).treatmentId(CATALOG_TREATMENT_7).build(), treatmentItemOf(t2).scope(dto2).build()),
                List.of());

        useCase.execute(INSTANCE_ID, dto);

        verify(t1).changeScope(scope26);
        verify(t1).changeTreatment(catalogTreatment7);
        verify(t2, never()).changeScope(any());
    }

    /**
     * CASO: La prestación 7 pasa del tratamiento 1 al 3 y su origen del tratamiento 4 al 2 (el tratamiento 1 conserva
     * la prestación 8, que no viaja, para que no quede sin prestaciones).
     * Regla: D-12 — cada método de dominio recibe el tratamiento que corresponde, sin cruzar padre y origen.
     * Validación: prestation7.changeTreatmentInstance(treatment3), prestation7.changeOriginTreatmentInstance(treatment2)
     * y prestation7.changeScope(any()) nunca.
     */
    @Test
    void execute_prestationChangesParentAndOrigin_callsDomainMethodsWithResolvedEntities() {
        TreatmentInstance t1 = treatment(TREATMENT_1, scope(Tooth.T11), catalogTreatment, TreatmentConditionType.IN_PROGRESS, hoursAgo(2));
        TreatmentInstance t2 = treatment(TREATMENT_2, scope(Tooth.T12), catalogTreatment, TreatmentConditionType.IN_PROGRESS, hoursAgo(2));
        TreatmentInstance t3 = treatment(TREATMENT_3, scope(Tooth.T13), catalogTreatment, TreatmentConditionType.IN_PROGRESS, hoursAgo(2));
        TreatmentInstance t4 = treatment(TREATMENT_4, scope(Tooth.T14), catalogTreatment, TreatmentConditionType.IN_PROGRESS, hoursAgo(2));
        PrestationInstance p7 = prestation(PRESTATION_7, type4, t1, t4, Scope.empty(), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(2));
        step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(2));
        PrestationInstance p8 = prestation(PRESTATION_8, type9, t1, null, Scope.empty(), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(2));
        step(480L, p8, catalogStepOf(TYPE_9, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(2));
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(prestationItemOf(p7).parent(ref(TREATMENT_3)).origin(ref(TREATMENT_2)).build()));

        useCase.execute(INSTANCE_ID, dto);

        verify(p7).changeTreatmentInstance(t3);
        verify(p7).changeOriginTreatmentInstance(t2);
        verify(p7, never()).changeScope(any());
    }

    // ─── Reabrir un tratamiento FINISHED (D-22) ───

    /**
     * CASO: Agregan una prestación a "Prótesis removible" (tratamiento 3), que hoy está FINISHED y tiene una fila de
     * historial de esta consulta de hace 1 hora; la instancia que se corrige es de hace 3 horas y isInWindow la da por
     * dentro de la ventana.
     * Regla: D-22 — se valida con la condición de antes del PUT (FINISHED) y con la fila de esta consulta en ventana
     * (true), medida desde el createdAt de la instancia y no desde el de la fila.
     * Validación: validateReferenceAllowedInCorrection(treatment3, FINISHED, true); isInWindow se llama con el
     * createdAt de la instancia y nunca con el de la fila.
     */
    @Test
    void execute_newPrestationOnFinishedTreatment_callsValidateReferenceWithConditionBeforePutAndRowInWindow() {
        LocalDateTime instanceCreated = hoursAgo(3);
        LocalDateTime rowCreated = hoursAgo(1);
        instanceCreatedAt.set(instanceCreated);
        TreatmentInstance t3 = treatment(TREATMENT_3, scope(Tooth.T16), catalogTreatment, TreatmentConditionType.FINISHED, hoursAgo(240));
        treatmentRow(t3, instance, TreatmentConditionType.FINISHED, rowCreated, true);
        when(consultationInstanceCorrectionDomainService.isInWindow(eq(instanceCreated), any(LocalDateTime.class), eq(WINDOW))).thenReturn(true);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(newPrestationItem(TYPE_4, ref(TREATMENT_3), null, null, null, newStepItem(catalogStepOf(TYPE_4, 1).getId(), PrestationStepStatus.IN_PROGRESS))));

        useCase.execute(INSTANCE_ID, dto);

        verify(treatmentInstanceDomainService).validateReferenceAllowedInCorrection(t3, TreatmentConditionType.FINISHED, true);
        verify(consultationInstanceCorrectionDomainService, atLeastOnce()).isInWindow(eq(instanceCreated), any(LocalDateTime.class), eq(WINDOW));
        verify(consultationInstanceCorrectionDomainService, never()).isInWindow(eq(rowCreated), any(LocalDateTime.class), any(Duration.class));
    }

    /**
     * CASO: El tratamiento 3 está FINISHED y su fila de historial de esta consulta nació hace 1 hora, pero la
     * instancia que se corrige se guardó hace 60 horas: agregarle una prestación no se puede reabrir.
     * Regla: D-22 y D-03 — la reapertura se mide desde el createdAt de la instancia, no desde el de la fila (que en un
     * PUT es la hora del PUT y renovaría la ventana).
     * Validación: isInWindow se llama con el createdAt de la instancia (da false) y nunca con el de la fila;
     * validateReferenceAllowedInCorrection(treatment3, FINISHED, false).
     */
    @Test
    void execute_newPrestationOnFinishedTreatmentRowBornInLaterPut_measuresFromInstance() {
        LocalDateTime instanceCreated = hoursAgo(60);
        LocalDateTime rowCreated = hoursAgo(1);
        instanceCreatedAt.set(instanceCreated);
        TreatmentInstance t3 = treatment(TREATMENT_3, scope(Tooth.T16), catalogTreatment, TreatmentConditionType.FINISHED, hoursAgo(240));
        treatmentRow(t3, instance, TreatmentConditionType.FINISHED, rowCreated, true);
        when(consultationInstanceCorrectionDomainService.isInWindow(eq(instanceCreated), any(LocalDateTime.class), eq(WINDOW))).thenReturn(false);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(newPrestationItem(TYPE_4, ref(TREATMENT_3), null, null, null, newStepItem(catalogStepOf(TYPE_4, 1).getId(), PrestationStepStatus.IN_PROGRESS))));

        useCase.execute(INSTANCE_ID, dto);

        verify(consultationInstanceCorrectionDomainService, atLeastOnce()).isInWindow(eq(instanceCreated), any(LocalDateTime.class), eq(WINDOW));
        verify(consultationInstanceCorrectionDomainService, never()).isInWindow(eq(rowCreated), any(LocalDateTime.class), any(Duration.class));
        verify(treatmentInstanceDomainService).validateReferenceAllowedInCorrection(t3, TreatmentConditionType.FINISHED, false);
    }

    /**
     * CASO: El tratamiento 3 quedó FINISHED por otra consulta y esta consulta nunca lo tocó (ninguna fila de
     * historial de esta consulta, ni viva ni deshabilitada).
     * Regla: D-22 — sin fila de esta consulta el chequeo recibe false.
     * Validación: validateReferenceAllowedInCorrection(treatment3, FINISHED, false); isInWindow nunca se llama con
     * una fecha nula (el tratamiento sin fila no tiene fecha que medir).
     */
    @Test
    void execute_newPrestationOnFinishedTreatmentWithoutThisConsultationRow_passesFalse() {
        TreatmentInstance t3 = treatment(TREATMENT_3, scope(Tooth.T16), catalogTreatment, TreatmentConditionType.FINISHED, hoursAgo(240));
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(newPrestationItem(TYPE_4, ref(TREATMENT_3), null, null, null, newStepItem(catalogStepOf(TYPE_4, 1).getId(), PrestationStepStatus.IN_PROGRESS))));

        useCase.execute(INSTANCE_ID, dto);

        verify(treatmentInstanceDomainService).validateReferenceAllowedInCorrection(t3, TreatmentConditionType.FINISHED, false);
        verify(consultationInstanceCorrectionDomainService, never()).isInWindow(isNull(), any(), any());
    }

    // ─── Cadena de steps y estado de la prestación (D-10, D-11, D-15) ───

    /**
     * CASO: Marta corrige "Impresión" (step 5) y "Prueba oclusión" (step 6) en el mismo PUT, a FINISHED las dos;
     * el cálculo del estado de la prestación devuelve FINISHED.
     * Regla: D-11 y D-15 — se valida la cadena final y recién después se recalcula el estado de la prestación.
     * Validación: en orden validateFinalStepChain(catálogo, [step5, step6]) (con los estados nuevos de ambos steps
     * al momento de la llamada), calculatePrestationInstanceStatus(catálogo, [step5, step6]) y prestation.applyStatus(FINISHED).
     */
    @Test
    void execute_chainFixedTogether_recalculatesPrestationStatusInOrder() {
        PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope(Tooth.T16), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(2));
        PrestationStepInstance step5 = step(STEP_5, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(2));
        PrestationStepInstance step6 = step(STEP_6, p7, catalogStepOf(TYPE_4, 2), PrestationStepStatus.IN_PROGRESS, hoursAgo(2));
        List<PrestationStep> catalog = catalogStepsByType.get(TYPE_4);
        List<PrestationStepStatus> statusesAtChainValidation = new ArrayList<>();
        doAnswer(inv -> {
            List<PrestationStepInstance> finalSteps = inv.getArgument(1);
            finalSteps.forEach(s -> statusesAtChainValidation.add(s.getStatus()));
            return null;
        }).when(prestationInstanceDomainService).validateFinalStepChain(any(), any());
        when(prestationInstanceDomainService.calculatePrestationInstanceStatus(catalog, List.of(step5, step6))).thenReturn(PrestationInstanceStatus.FINISHED);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(prestationItemOf(p7).steps(
                        new StepUpdateRequestDTO(STEP_5, null, PrestationStepStatus.FINISHED, true),
                        new StepUpdateRequestDTO(STEP_6, null, PrestationStepStatus.FINISHED, true)).build()));

        useCase.execute(INSTANCE_ID, dto);

        InOrder order = inOrder(prestationInstanceDomainService, p7);
        order.verify(prestationInstanceDomainService).validateFinalStepChain(catalog, List.of(step5, step6));
        order.verify(prestationInstanceDomainService).calculatePrestationInstanceStatus(catalog, List.of(step5, step6));
        order.verify(p7).applyStatus(PrestationInstanceStatus.FINISHED);
        assertThat(statusesAtChainValidation).containsExactly(PrestationStepStatus.FINISHED, PrestationStepStatus.FINISHED);
    }

    /**
     * CASO: Marta corrige solo "Impresión" a IN_PROGRESS y "Prueba oclusión" queda en curso con el anterior sin resolver.
     * Regla: D-11 — la cadena final inválida es 409 y no deja evento.
     * Validación: la ConflictException de validateFinalStepChain se propaga; prestation.applyStatus(any()) y
     * consultationEventService.create(any()) nunca.
     */
    @Test
    void execute_stepChainInvalidAfterSingleStepFix_throwsConflictAndNoEvent() {
        PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope(Tooth.T16), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(2));
        step(STEP_5, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.FINISHED, hoursAgo(2));
        step(STEP_6, p7, catalogStepOf(TYPE_4, 2), PrestationStepStatus.IN_PROGRESS, hoursAgo(2));
        ConflictException conflict = conflict("exception.prestationInstanceDomainService.validateAndBuild.previousNotResolved.user");
        doThrow(conflict).when(prestationInstanceDomainService).validateFinalStepChain(any(), any());
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(prestationItemOf(p7).steps(
                        new StepUpdateRequestDTO(STEP_5, null, PrestationStepStatus.IN_PROGRESS, true),
                        new StepUpdateRequestDTO(STEP_6, null, PrestationStepStatus.IN_PROGRESS, true)).build()));

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto)).isSameAs(conflict);

        verify(p7, never()).applyStatus(any());
        verify(consultationEventService, never()).create(any());
    }

    /**
     * CASO: Marta da de baja el step 6 de una prestación con los steps 5 y 6.
     * Regla: D-10 — la baja de un step sale del final de la cadena y no pasa por validateStepAdvancement del create.
     * Validación: validateStepsDisabledOnlyFromEnd([step6], [step5]); step6.disable(usuario autenticado);
     * validateStepAdvancement(any(), any(), any(), any()) nunca.
     */
    @Test
    void execute_stepDown_passesDisabledAndRemainingToValidateStepsDisabledOnlyFromEnd() {
        PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope(Tooth.T16), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(2));
        PrestationStepInstance step5 = step(STEP_5, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(1));
        PrestationStepInstance step6 = step(STEP_6, p7, catalogStepOf(TYPE_4, 2), PrestationStepStatus.IN_PROGRESS, hoursAgo(1));
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(prestationItemOf(p7).steps(stepItemOf(step5), new StepUpdateRequestDTO(STEP_6, null, PrestationStepStatus.IN_PROGRESS, false)).build()));

        useCase.execute(INSTANCE_ID, dto);

        verify(prestationInstanceDomainService).validateStepsDisabledOnlyFromEnd(List.of(step6), List.of(step5));
        verify(step6).disable(authUser);
        verify(prestationInstanceDomainService, never()).validateStepAdvancement(any(), any(), any(), any());
    }

    /**
     * CASO: La prestación 7 de Marta nació en la consulta 1 hace 5 días; sus steps 5 y 6 tienen filas de historial
     * vivas de la instancia 1. Llega igual a lo guardado, con su step 6 dado de baja. El createdAt del registro del
     * step y el de la prestación son de hace 1 y 2 horas (dentro de ventana).
     * Regla: D-03 y D-10 — la baja de un step se mide desde la instancia de nacimiento de sus filas de historial
     * (resolveBirthAnchor), no desde el createdAt del step ni el de la prestación; fuera de ventana es 409 sin tocar
     * el step ni su historial.
     * Validación: resolveBirthAnchor recibe las fechas de las filas del step 6 y devuelve la de la instancia 1;
     * shouldApply(true, createdAt de la instancia 1, any, 48h) lanza ConflictException y se propaga, y nunca se llama
     * con true y el createdAt del step ni el de la prestación; step6.disable(any()) y el disable(any()) de la fila de
     * historial del step 6 nunca.
     */
    @Test
    void execute_stepDownOutsideWindow_throwsConflictAndKeepsHistoryRows() {
        LocalDateTime instance1Created = hoursAgo(120);
        LocalDateTime p7Created = hoursAgo(2);
        LocalDateTime step6Created = hoursAgo(1);
        ConsultationInstance instance1 = earlierInstance(381L, instance1Created);
        PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope(Tooth.T16), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, p7Created);
        PrestationStepInstance step5 = step(STEP_5, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.FINISHED, p7Created);
        PrestationStepInstance step6 = step(STEP_6, p7, catalogStepOf(TYPE_4, 2), PrestationStepStatus.IN_PROGRESS, step6Created);
        stepRow(step5, instance1, PrestationStepStatus.FINISHED, instance1Created, true);
        PrestationStepInstanceHistory row = stepRow(step6, instance1, PrestationStepStatus.IN_PROGRESS, instance1Created, true);
        ConflictException conflict = conflict("exception.consultationInstanceCorrectionDomainService.shouldApply.outsideWindow.user");
        doThrow(conflict).when(consultationInstanceCorrectionDomainService).shouldApply(eq(true), eq(instance1Created), any(LocalDateTime.class), eq(WINDOW));
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(prestationItemOf(p7).steps(stepItemOf(step5), new StepUpdateRequestDTO(STEP_6, null, PrestationStepStatus.IN_PROGRESS, false)).build()));

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto)).isSameAs(conflict);

        verify(consultationInstanceCorrectionDomainService, atLeastOnce()).resolveBirthAnchor(anchorRowsCaptor.capture());
        assertThat(anchorRowsCaptor.getAllValues()).anySatisfy(createdAts -> assertThat(createdAts).containsExactly(instance1Created));
        verify(consultationInstanceCorrectionDomainService).shouldApply(eq(true), eq(instance1Created), any(LocalDateTime.class), eq(WINDOW));
        verify(consultationInstanceCorrectionDomainService, never()).shouldApply(eq(true), eq(step6Created), any(LocalDateTime.class), any(Duration.class));
        verify(consultationInstanceCorrectionDomainService, never()).shouldApply(eq(true), eq(p7Created), any(LocalDateTime.class), any(Duration.class));
        verify(step6, never()).disable(any());
        verify(row, never()).disable(any());
    }

    /**
     * CASO: Marta da de baja un step que cargó hace 1 hora en esta consulta (fila de historial viva de esta instancia).
     * El createdAt del registro del step es de hace 30 horas y el de la prestación de hace 40.
     * Regla: D-10 y D-03 — dentro de la ventana medida desde la instancia de la fila del step, la baja se aplica.
     * Validación: resolveBirthAnchor devuelve la fecha de la instancia de la fila del step 6; shouldApply(true, esa
     * fecha, ...) devuelve true y se llamó con ella; step6.disable(usuario autenticado) una vez.
     */
    @Test
    void execute_stepDownInsideWindow_disablesStep() {
        LocalDateTime thisInstanceCreated = hoursAgo(1);
        instanceCreatedAt.set(thisInstanceCreated);
        PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope(Tooth.T16), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(40));
        PrestationStepInstance step5 = step(STEP_5, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(40));
        PrestationStepInstance step6 = step(STEP_6, p7, catalogStepOf(TYPE_4, 2), PrestationStepStatus.IN_PROGRESS, hoursAgo(30));
        stepRow(step5, instance, PrestationStepStatus.IN_PROGRESS, hoursAgo(1), true);
        stepRow(step6, instance, PrestationStepStatus.IN_PROGRESS, hoursAgo(1), true);
        when(consultationInstanceCorrectionDomainService.shouldApply(eq(true), eq(thisInstanceCreated), any(LocalDateTime.class), eq(WINDOW))).thenReturn(true);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(prestationItemOf(p7).steps(stepItemOf(step5), new StepUpdateRequestDTO(STEP_6, null, PrestationStepStatus.IN_PROGRESS, false)).build()));

        useCase.execute(INSTANCE_ID, dto);

        verify(step6, times(1)).disable(authUser);
        verify(consultationInstanceCorrectionDomainService).shouldApply(eq(true), eq(thisInstanceCreated), any(LocalDateTime.class), eq(WINDOW));
    }

    /**
     * CASO: Marta da de baja la prestación 7 (ubicación propia, sin pagos, de hace 1 hora) con su único step 70.
     * Regla: D-16 y D-15 — se dan de baja el step y la prestación y no se recalcula el estado de una prestación que
     * ya no existe. La prestación tiene ubicación propia para que no quede un tratamiento sin prestaciones.
     * Validación: step70.disable(usuario) y prestation7.disable(usuario); calculatePrestationInstanceStatus(any(), any())
     * y prestation7.applyStatus(any()) nunca.
     */
    @Test
    void execute_prestationDown_disablesStepsAndPrestationAndSkipsStatusRecalculation() {
        PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope(Tooth.T16), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(1));
        PrestationStepInstance step70 = step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(1));
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(prestationItemOf(p7).enabled(false).steps(new StepUpdateRequestDTO(STEP_70, null, PrestationStepStatus.IN_PROGRESS, false)).build()));

        useCase.execute(INSTANCE_ID, dto);

        verify(step70).disable(authUser);
        verify(p7).disable(authUser);
        verify(prestationInstanceDomainService, never()).calculatePrestationInstanceStatus(any(), any());
        verify(p7, never()).applyStatus(any());
    }

    // ─── Condición del tratamiento (D-09, D-17, D-18, D-19) ───

    /**
     * CASO: "Prótesis removible" (guardada REQUIRED) cambia de diente (16 a 26), tiene una prestación viva (la 7, que
     * no viaja) y el front manda treatmentCondition FINISHED.
     * Regla: D-09 y D-17 — con prestaciones vivas la condición se deriva y lo declarado se ignora.
     * Validación: calculateTreatmentCondition([prestation7]) con la lista leída después del flush (en orden: flush y
     * después el cálculo); treatment3.applyCondition(IN_PROGRESS); validateDeclaredCondition(any(), any(), anyBoolean())
     * nunca.
     */
    @Test
    void execute_treatmentWithLivePrestations_derivesConditionIgnoringDeclared() {
        Scope scope16 = scope(Tooth.T16);
        Scope scope26 = scope(Tooth.T26);
        TreatmentInstance t3 = treatment(TREATMENT_3, scope16, catalogTreatment, TreatmentConditionType.REQUIRED, hoursAgo(2));
        PrestationInstance p7 = prestation(PRESTATION_7, type4, t3, null, Scope.empty(), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(2));
        step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(2));
        ScopeRequestDTO dto26 = scopeDto(Tooth.T26);
        when(scopeMapper.toScope(dto26)).thenReturn(scope26);
        when(scopeDomainService.sameContent(scope16, scope26)).thenReturn(false);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION,
                List.of(treatmentItemOf(t3).scope(dto26).condition(TreatmentConditionType.FINISHED).build()), List.of());

        useCase.execute(INSTANCE_ID, dto);

        InOrder order = inOrder(prestationInstanceRepository, treatmentInstanceDomainService);
        order.verify(prestationInstanceRepository).flush();
        order.verify(treatmentInstanceDomainService).calculateTreatmentCondition(List.of(p7));
        verify(t3).applyCondition(TreatmentConditionType.IN_PROGRESS);
        verify(treatmentInstanceDomainService, never()).validateDeclaredCondition(any(), any(), anyBoolean());
    }

    /**
     * CASO: El PUT da de baja la última prestación (la 7) de "Prótesis removible" y el tratamiento viaja sin declarar condición.
     * Regla: D-09 — si este PUT le saca todas sus prestaciones vivas y no declara condición es 409; se llama con
     * prestationsRemovedByThisPut = true.
     * Validación: validateDeclaredCondition(treatment3, null, true) lanza ConflictException y se propaga;
     * treatment3.applyCondition(any()) nunca.
     */
    @Test
    void execute_treatmentLosesAllPrestations_callsValidateDeclaredConditionWithRemovedTrue() {
        TreatmentInstance t3 = treatment(TREATMENT_3, scope(Tooth.T16), catalogTreatment, TreatmentConditionType.IN_PROGRESS, hoursAgo(2));
        PrestationInstance p7 = prestation(PRESTATION_7, type4, t3, null, Scope.empty(), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(1));
        step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(1));
        ConflictException conflict = conflict("exception.treatmentInstanceDomainService.validateDeclaredCondition.conditionRequired.user");
        doThrow(conflict).when(treatmentInstanceDomainService).validateDeclaredCondition(t3, null, true);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION,
                List.of(treatmentItemOf(t3).build()),
                List.of(prestationItemOf(p7).enabled(false).steps(new StepUpdateRequestDTO(STEP_70, null, PrestationStepStatus.IN_PROGRESS, false)).build()));

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto)).isSameAs(conflict);

        verify(treatmentInstanceDomainService).validateDeclaredCondition(t3, null, true);
        verify(t3, never()).applyCondition(any());
    }

    /**
     * CASO: El mismo tratamiento, sin prestaciones vivas por este PUT, declara CANCELED o REQUIRED.
     * Regla: D-17 — con cero prestaciones vivas el front declara la condición y se aplica tal cual.
     * Validación: validateDeclaredCondition(treatment3, declarada, true) no lanza; treatment3.applyCondition(declarada)
     * una vez; calculateTreatmentCondition(any()) nunca.
     */
    @ParameterizedTest
    @EnumSource(value = TreatmentConditionType.class, names = {"CANCELED", "REQUIRED"})
    void execute_treatmentLosesAllPrestationsAndDeclaresCondition_appliesDeclaredCondition(TreatmentConditionType declared) {
        TreatmentInstance t3 = treatment(TREATMENT_3, scope(Tooth.T16), catalogTreatment, TreatmentConditionType.IN_PROGRESS, hoursAgo(2));
        PrestationInstance p7 = prestation(PRESTATION_7, type4, t3, null, Scope.empty(), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(1));
        step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(1));
        doNothing().when(treatmentInstanceDomainService).validateDeclaredCondition(t3, declared, true);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION,
                List.of(treatmentItemOf(t3).condition(declared).build()),
                List.of(prestationItemOf(p7).enabled(false).steps(new StepUpdateRequestDTO(STEP_70, null, PrestationStepStatus.IN_PROGRESS, false)).build()));

        useCase.execute(INSTANCE_ID, dto);

        verify(t3, times(1)).applyCondition(declared);
        verify(treatmentInstanceDomainService, never()).calculateTreatmentCondition(any());
    }

    /**
     * CASO: "Prótesis removible" PREEXISTING cargada por error, sin prestaciones antes ni después, cambia del diente
     * 16 al 26 con treatmentCondition null.
     * Regla: D-09 — si este PUT no le sacó prestaciones conserva la condición guardada.
     * Validación: validateDeclaredCondition(treatment3, null, false); treatment3.applyCondition(any()) nunca;
     * treatment3.changeScope(scope26) una vez.
     */
    @Test
    void execute_treatmentWithoutPrestationsNotRemoved_keepsPersistedCondition() {
        Scope scope16 = scope(Tooth.T16);
        Scope scope26 = scope(Tooth.T26);
        TreatmentInstance t3 = treatment(TREATMENT_3, scope16, catalogTreatment, TreatmentConditionType.PREEXISTING, hoursAgo(2));
        ScopeRequestDTO dto26 = scopeDto(Tooth.T26);
        when(scopeMapper.toScope(dto26)).thenReturn(scope26);
        when(scopeDomainService.sameContent(scope16, scope26)).thenReturn(false);
        doNothing().when(treatmentInstanceDomainService).validateDeclaredCondition(t3, null, false);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION,
                List.of(treatmentItemOf(t3).scope(dto26).build()), List.of());

        useCase.execute(INSTANCE_ID, dto);

        verify(treatmentInstanceDomainService).validateDeclaredCondition(t3, null, false);
        verify(t3, never()).applyCondition(any());
        verify(t3, times(1)).changeScope(scope26);
    }

    /**
     * CASO: Una prestación (la 7) pasa del tratamiento 3 al 4, el 3 queda sin prestaciones y no viaja en el request.
     * Regla: D-08 — es 409 con clave previousTreatmentMustTravel, nunca un error interno por calcular la condición
     * de una lista vacía.
     * Validación: ConflictException con clave exception.updateConsultationInstanceUseCase.previousTreatmentMustTravel.user;
     * calculateTreatmentCondition con una lista vacía nunca.
     */
    @Test
    void execute_previousTreatmentLosesPrestationsAndDoesNotTravel_throwsConflict() {
        TreatmentInstance t3 = treatment(TREATMENT_3, scope(Tooth.T16), catalogTreatment, TreatmentConditionType.IN_PROGRESS, hoursAgo(2));
        treatment(TREATMENT_4, scope(Tooth.T26), catalogTreatment, TreatmentConditionType.REQUIRED, hoursAgo(2));
        PrestationInstance p7 = prestation(PRESTATION_7, type4, t3, null, Scope.empty(), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(2));
        step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(2));
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(prestationItemOf(p7).parent(ref(TREATMENT_4)).build()));

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto))
                .isInstanceOf(ConflictException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getUserMessageKey()).isEqualTo("exception.updateConsultationInstanceUseCase.previousTreatmentMustTravel.user"));

        verify(treatmentInstanceDomainService, never()).calculateTreatmentCondition(argThat((List<PrestationInstance> list) -> list.isEmpty()));
    }

    /**
     * CASO: Marta da de baja el tratamiento 3 (con su prestación 7 y el step 70 también dados de baja); la prestación 9
     * sigue viva y lo usa como origen.
     * Regla: D-19 — se verifica que no queden prestaciones vivas ni dependientes de origen, leídos después del flush.
     * Validación: en orden flush() antes de findByTreatmentInstanceIdIn([203]) y (en otro orden independiente) antes
     * de findByOriginTreatmentInstanceIdIn([203]); validateDisableAllowed(treatment3, [] (la 7 ya está dada de baja),
     * [prestation9]); treatment3.disable(usuario).
     */
    @Test
    void execute_treatmentDown_validatesLivePrestationsAndOriginDependantsReadAfterFlush() {
        TreatmentInstance t3 = treatment(TREATMENT_3, scope(Tooth.T16), catalogTreatment, TreatmentConditionType.IN_PROGRESS, hoursAgo(1));
        TreatmentInstance t4 = treatment(TREATMENT_4, scope(Tooth.T26), catalogTreatment, TreatmentConditionType.IN_PROGRESS, hoursAgo(1));
        PrestationInstance p7 = prestation(PRESTATION_7, type4, t3, null, Scope.empty(), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(1));
        step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(1));
        PrestationInstance p9 = prestation(PRESTATION_9, type9, t4, t3, Scope.empty(), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(1));
        step(490L, p9, catalogStepOf(TYPE_9, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(1));
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION,
                List.of(treatmentItemOf(t3).enabled(false).build()),
                List.of(prestationItemOf(p7).enabled(false).steps(new StepUpdateRequestDTO(STEP_70, null, PrestationStepStatus.IN_PROGRESS, false)).build()));

        useCase.execute(INSTANCE_ID, dto);

        InOrder livePrestationsRead = inOrder(prestationInstanceRepository);
        livePrestationsRead.verify(prestationInstanceRepository).flush();
        livePrestationsRead.verify(prestationInstanceRepository, atLeastOnce()).findByTreatmentInstanceIdIn(idsOf(TREATMENT_3));
        InOrder dependantsRead = inOrder(prestationInstanceRepository);
        dependantsRead.verify(prestationInstanceRepository).flush();
        dependantsRead.verify(prestationInstanceRepository, atLeastOnce()).findByOriginTreatmentInstanceIdIn(idsOf(TREATMENT_3));
        verify(treatmentInstanceDomainService).validateDisableAllowed(t3, List.of(), List.of(p9));
        verify(t3).disable(authUser);
    }

    /**
     * CASO: Marta cambia a la vez el tratamiento y su prestación: viaja el tratamiento 3 con su prestación 7 y el
     * step 70 dados de baja, más un tratamiento nuevo ("t1") y una prestación nueva que lo referencia; sin pagos.
     * Regla: D-21 — cada nivel se valida como baja o como alta, sin cascada automática.
     * Validación: validateDisableAllowed(prestation7, false) (sin pago) y validateDisableAllowed(treatment3, [], []);
     * treatment3.disable(usuario); el tratamiento y la prestación nuevos se guardan (captor, reales) y la prestación
     * nueva referencia al tratamiento nuevo.
     */
    @Test
    void execute_changeParentAndChild_disablesOldTreatmentAndCreatesNewOne() {
        TreatmentInstance t3 = treatment(TREATMENT_3, scope(Tooth.T16), catalogTreatment, TreatmentConditionType.IN_PROGRESS, hoursAgo(1));
        PrestationInstance p7 = prestation(PRESTATION_7, type4, t3, null, Scope.empty(), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(1));
        step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(1));
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION,
                List.of(treatmentItemOf(t3).enabled(false).build(),
                        newTreatmentItem("t1", scopeDto(Tooth.T26), CATALOG_TREATMENT, null)),
                List.of(prestationItemOf(p7).enabled(false).steps(new StepUpdateRequestDTO(STEP_70, null, PrestationStepStatus.IN_PROGRESS, false)).build(),
                        newPrestationItem(TYPE_4, ref("t1"), null, null, null, newStepItem(catalogStepOf(TYPE_4, 1).getId(), PrestationStepStatus.IN_PROGRESS))));

        useCase.execute(INSTANCE_ID, dto);

        verify(prestationInstanceDomainService).validateDisableAllowed(p7, false);
        verify(treatmentInstanceDomainService).validateDisableAllowed(t3, List.of(), List.of());
        verify(t3).disable(authUser);
        verify(treatmentInstanceRepository, atLeastOnce()).save(treatmentCaptor.capture());
        List<TreatmentInstance> newTreatments = realOnly(treatmentCaptor.getAllValues());
        assertThat(distinct(newTreatments)).hasSize(1);
        verify(prestationInstanceRepository, atLeastOnce()).save(prestationCaptor.capture());
        List<PrestationInstance> newPrestations = distinct(realOnly(prestationCaptor.getAllValues()));
        assertThat(newPrestations).hasSize(1);
        assertThat(newPrestations.get(0).getTreatmentInstance()).isSameAs(newTreatments.get(0));
    }

    /**
     * CASO: Dos corridas. Primera: "Prótesis removible" (REQUIRED, sin prestaciones) declara REPLACED y el PUT no
     * trae ningún tratamiento ni prestación nuevos. Segunda (sobre un mundo reconstruido con los mismos ids): el PUT
     * además trae la prestación 7 (cuelga del tratamiento 4) que pasa a REPLACED, el tratamiento nuevo "t1" y la
     * prestación nueva (la 9 del plan, que cuelga de "t1").
     * Regla: D-18 — REPLACED exige que algo nuevo cubra la ubicación; el tratamiento va en la lista de reemplazos
     * explícitos, y las listas de prestaciones reemplazadas y de altas se arman con lo que el PUT realmente trae.
     * Validación: primera corrida, validateReplacementTraceability([treatment3], [], [], []) lanza ConflictException
     * y se propaga. Segunda corrida, la llamada recibe (captors) exactamente [treatment3], [prestation7], el
     * tratamiento nuevo guardado y la prestación nueva guardada.
     */
    @Test
    @SuppressWarnings("unchecked")
    void execute_declaredReplacedWithoutCoveringNode_throwsConflict() {
        TreatmentInstance t3 = treatment(TREATMENT_3, scope(Tooth.T16), catalogTreatment, TreatmentConditionType.REQUIRED, hoursAgo(2));
        ConflictException conflict = conflict("exception.treatmentInstanceDomainService.validateReplacementTraceability.user");
        doThrow(conflict).when(treatmentInstanceDomainService).validateReplacementTraceability(List.of(t3), List.of(), List.of(), List.of());
        ConsultationInstanceUpdateRequestDTO firstRun = request(STORED_OBSERVATION,
                List.of(treatmentItemOf(t3).condition(TreatmentConditionType.REPLACED).build()), List.of());

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, firstRun)).isSameAs(conflict);

        verify(treatmentInstanceDomainService).validateReplacementTraceability(List.of(t3), List.of(), List.of(), List.of());

        // Segunda corrida: mundo nuevo (los mocks de la primera ya quedaron mutados).
        treatments.clear();
        prestations.clear();
        stepsByPrestation.clear();
        clearInvocations(treatmentInstanceDomainService, treatmentInstanceRepository, prestationInstanceRepository);
        TreatmentInstance t3Again = treatment(TREATMENT_3, scope(Tooth.T16), catalogTreatment, TreatmentConditionType.REQUIRED, hoursAgo(2));
        TreatmentInstance t4 = treatment(TREATMENT_4, scope(Tooth.T26), catalogTreatment, TreatmentConditionType.IN_PROGRESS, hoursAgo(2));
        PrestationInstance p7 = prestation(PRESTATION_7, type4, t4, null, Scope.empty(), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(2));
        PrestationStepInstance step70 = step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(2));
        when(prestationInstanceDomainService.calculatePrestationInstanceStatus(catalogStepsByType.get(TYPE_4), List.of(step70)))
                .thenReturn(PrestationInstanceStatus.REPLACED);
        ConsultationInstanceUpdateRequestDTO secondRun = request(STORED_OBSERVATION,
                List.of(treatmentItemOf(t3Again).condition(TreatmentConditionType.REPLACED).build(),
                        newTreatmentItem("t1", scopeDto(Tooth.T36), CATALOG_TREATMENT, null)),
                List.of(prestationItemOf(p7).steps(new StepUpdateRequestDTO(STEP_70, null, PrestationStepStatus.REPLACED, true)).build(),
                        newPrestationItem(TYPE_9, ref("t1"), null, null, null, newStepItem(catalogStepOf(TYPE_9, 1).getId(), PrestationStepStatus.IN_PROGRESS))));

        useCase.execute(INSTANCE_ID, secondRun);

        ArgumentCaptor<List<TreatmentInstance>> explicitCaptor = ArgumentCaptor.forClass(List.class);
        ArgumentCaptor<List<PrestationInstance>> replacedByTreatmentCaptor = ArgumentCaptor.forClass(List.class);
        ArgumentCaptor<List<TreatmentInstance>> newTreatmentsCaptor = ArgumentCaptor.forClass(List.class);
        ArgumentCaptor<List<PrestationInstance>> newPrestationsCaptor = ArgumentCaptor.forClass(List.class);
        verify(treatmentInstanceDomainService).validateReplacementTraceability(explicitCaptor.capture(), replacedByTreatmentCaptor.capture(),
                newTreatmentsCaptor.capture(), newPrestationsCaptor.capture());
        verify(treatmentInstanceRepository, atLeastOnce()).save(treatmentCaptor.capture());
        verify(prestationInstanceRepository, atLeastOnce()).save(prestationCaptor.capture());
        TreatmentInstance newTreatment = realOnly(treatmentCaptor.getAllValues()).get(0);
        PrestationInstance newPrestation = realOnly(prestationCaptor.getAllValues()).get(0);
        assertThat(explicitCaptor.getValue()).containsExactly(t3Again);
        assertThat(replacedByTreatmentCaptor.getValue()).containsExactly(p7);
        assertThat(newTreatmentsCaptor.getValue()).containsExactly(newTreatment);
        assertThat(newPrestationsCaptor.getValue()).containsExactly(newPrestation);
    }

    // ─── Historial (D-28) ───

    /**
     * CASO: "Impresión" (step 5, guardado FINISHED) vuelve a IN_PROGRESS, igual que su fila de la consulta 1; la fila
     * de esta consulta (FINISHED, de hace 1 hora) existe viva. resolveHistoryAction devuelve DISABLE_ROW.
     * Regla: D-28 caso 1 — si el estado final repite el de la fila anterior de otra consulta, la fila de esta consulta se da de baja.
     * Validación: resolveHistoryAction(context, any, 48h) con context.finalEqualsPreviousLiveRow() == true y
     * liveRowCreatedAt igual al createdAt de la instancia que se corrige (hace 3 h) y no al de la fila de esta consulta
     * (hace 1 h); fila de esta consulta .disable(usuario); la fila de la consulta 1 sin disable.
     */
    @Test
    void execute_stateRepeatsPreviousRow_disablesHistoryRow() {
        LocalDateTime instanceCreated = hoursAgo(3);
        LocalDateTime rowCreated = hoursAgo(1);
        instanceCreatedAt.set(instanceCreated);
        PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope(Tooth.T16), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(240));
        PrestationStepInstance step5 = step(STEP_5, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.FINISHED, hoursAgo(240));
        PrestationStepInstanceHistory rowThis = stepRow(step5, instance, PrestationStepStatus.FINISHED, rowCreated, true);
        PrestationStepInstanceHistory rowPrevious = stepRow(step5, otherInstance, PrestationStepStatus.IN_PROGRESS, hoursAgo(120), true);
        when(consultationInstanceCorrectionDomainService.resolveHistoryAction(any(HistoryContext.class), any(LocalDateTime.class), eq(WINDOW)))
                .thenReturn(HistoryAction.DISABLE_ROW);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(prestationItemOf(p7).steps(new StepUpdateRequestDTO(STEP_5, null, PrestationStepStatus.IN_PROGRESS, true)).build()));

        useCase.execute(INSTANCE_ID, dto);

        verify(consultationInstanceCorrectionDomainService).resolveHistoryAction(contextCaptor.capture(), any(LocalDateTime.class), eq(WINDOW));
        HistoryContext context = contextCaptor.getValue();
        assertThat(context.liveRowCreatedAt()).isEqualTo(instanceCreated).isNotEqualTo(rowCreated);
        assertThat(context.disabledRowCreatedAt()).isNull();
        assertThat(context.liveRowStateEqualsFinal()).isFalse();
        assertThat(context.finalEqualsPreviousLiveRow()).isTrue();
        assertThat(context.bornInThisPut()).isFalse();
        verify(rowThis).disable(authUser);
        verify(rowPrevious, never()).disable(any());
    }

    /**
     * CASO: Según lo que decida el domain service, la fila de un step (que pasa de IN_PROGRESS a FINISHED) se crea,
     * se edita, se habilita o se deja igual. Parametrizada con CREATE_ROW, EDIT_ROW, ENABLE_ROW y NONE.
     * Regla: D-28 — el use case aplica sobre la fila la acción que devolvió resolveHistoryAction.
     * Validación: CREATE_ROW, save(...) de una PrestationStepInstanceHistory con step, instancia y estado FINISHED
     * (captor). EDIT_ROW, row.applyStatus(FINISHED). ENABLE_ROW, row.enable(usuario) y row.applyStatus(FINISHED).
     * NONE, la fila no recibe applyStatus, disable ni enable y no se guarda ninguna fila nueva.
     */
    @ParameterizedTest
    @EnumSource(value = HistoryAction.class, names = {"CREATE_ROW", "EDIT_ROW", "ENABLE_ROW", "NONE"})
    void execute_historyActions_applyEachActionToTheRow(HistoryAction action) {
        PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope(Tooth.T16), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(240));
        PrestationStepInstance step5 = step(STEP_5, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(240));
        PrestationStepInstanceHistory row = switch (action) {
            case EDIT_ROW, NONE -> stepRow(step5, instance, PrestationStepStatus.IN_PROGRESS, hoursAgo(1), true);
            case ENABLE_ROW -> stepRow(step5, instance, PrestationStepStatus.IN_PROGRESS, hoursAgo(1), false);
            default -> null;
        };
        when(consultationInstanceCorrectionDomainService.resolveHistoryAction(any(HistoryContext.class), any(LocalDateTime.class), eq(WINDOW))).thenReturn(action);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(prestationItemOf(p7).steps(new StepUpdateRequestDTO(STEP_5, null, PrestationStepStatus.FINISHED, true)).build()));

        useCase.execute(INSTANCE_ID, dto);

        switch (action) {
            case CREATE_ROW -> {
                verify(prestationStepInstanceHistoryRepository, times(1)).save(stepHistoryCaptor.capture());
                PrestationStepInstanceHistory created = stepHistoryCaptor.getValue();
                assertThat(created.getPrestationStepInstance()).isSameAs(step5);
                assertThat(created.getConsultationInstance()).isSameAs(instance);
                assertThat(created.getStatus()).isEqualTo(PrestationStepStatus.FINISHED);
            }
            case EDIT_ROW -> verify(row).applyStatus(PrestationStepStatus.FINISHED);
            case ENABLE_ROW -> {
                verify(row).enable(authUser);
                verify(row).applyStatus(PrestationStepStatus.FINISHED);
            }
            default -> {
                verify(row, never()).applyStatus(any());
                verify(row, never()).disable(any());
                verify(row, never()).enable(any());
                verify(prestationStepInstanceHistoryRepository, never()).save(any());
            }
        }
    }

    /**
     * CASO: El step 70 viaja con el mismo estado que tiene guardado, no nació en este PUT y esta consulta no tiene
     * fila para él. La observation cambia para que el PUT tenga cambio neto (no es parte de la regla).
     * Regla: D-28 — un step sin cambio de estado no genera ninguna acción de historial.
     * Validación: resolveHistoryAction(any(), any(), any()) nunca.
     */
    @Test
    void execute_stateUnchanged_doesNotAskHistoryAction() {
        PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope(Tooth.T16), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(2));
        step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(2));
        ConsultationInstanceUpdateRequestDTO dto = request("otra observación", List.of(), List.of(prestationItemOf(p7).build()));

        useCase.execute(INSTANCE_ID, dto);

        verify(consultationInstanceCorrectionDomainService, never()).resolveHistoryAction(any(), any(), any());
    }

    /**
     * CASO: Marta cambia el estado de un step viejo (70, de IN_PROGRESS a FINISHED) que esta consulta nunca tocó;
     * existe una fila viva del step de otra consulta (la 1).
     * Regla: D-28 caso 3 — el contexto va sin fechas de fila de esta consulta y marcado como no nacido en el PUT;
     * la fila de otra consulta no cuenta como fila viva de esta.
     * Validación: resolveHistoryAction(captor, ...) con liveRowCreatedAt == null, disabledRowCreatedAt == null,
     * liveRowStateEqualsFinal == false, finalEqualsPreviousLiveRow == false (la fila anterior de la consulta 1 es
     * IN_PROGRESS y el final FINISHED) y bornInThisPut == false.
     */
    @Test
    void execute_existingEntityWithoutThisConsultationRow_buildsContextWithNullsAndNotBorn() {
        PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope(Tooth.T16), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(240));
        PrestationStepInstance step70 = step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(240));
        stepRow(step70, otherInstance, PrestationStepStatus.IN_PROGRESS, hoursAgo(120), true);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(prestationItemOf(p7).steps(new StepUpdateRequestDTO(STEP_70, null, PrestationStepStatus.FINISHED, true)).build()));

        useCase.execute(INSTANCE_ID, dto);

        verify(consultationInstanceCorrectionDomainService).resolveHistoryAction(contextCaptor.capture(), any(LocalDateTime.class), eq(WINDOW));
        assertThat(contextCaptor.getValue().liveRowCreatedAt()).isNull();
        assertThat(contextCaptor.getValue().disabledRowCreatedAt()).isNull();
        assertThat(contextCaptor.getValue().liveRowStateEqualsFinal()).isFalse();
        // La fila anterior de la consulta 1 está IN_PROGRESS y el estado final es FINISHED: no son iguales.
        assertThat(contextCaptor.getValue().finalEqualsPreviousLiveRow()).isFalse();
        assertThat(contextCaptor.getValue().bornInThisPut()).isFalse();
    }

    /**
     * CASO: Se dan de baja el step 70, la prestación 7 y el tratamiento 3; el step tiene dos filas de historial vivas
     * (consulta 1 y esta) y el tratamiento otras dos.
     * Regla: D-28 — al dar de baja una entidad se dan de baja todas sus filas de historial vivas, en el orden steps,
     * prestación, tratamiento.
     * Validación: cada una de las cuatro filas recibe disable(usuario) una vez y las filas del step se dan de baja
     * antes que las del tratamiento (orden de las llamadas registradas).
     */
    @Test
    void execute_disabledEntities_disableAllTheirLiveHistoryRowsInOrder() {
        TreatmentInstance t3 = treatment(TREATMENT_3, scope(Tooth.T16), catalogTreatment, TreatmentConditionType.IN_PROGRESS, hoursAgo(1));
        PrestationInstance p7 = prestation(PRESTATION_7, type4, t3, null, Scope.empty(), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(1));
        PrestationStepInstance step70 = step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(1));
        PrestationStepInstanceHistory stepRowOther = stepRow(step70, otherInstance, PrestationStepStatus.IN_PROGRESS, hoursAgo(1), true);
        PrestationStepInstanceHistory stepRowThis = stepRow(step70, instance, PrestationStepStatus.IN_PROGRESS, hoursAgo(1), true);
        TreatmentInstanceHistory treatmentRowOther = treatmentRow(t3, otherInstance, TreatmentConditionType.REQUIRED, hoursAgo(1), true);
        TreatmentInstanceHistory treatmentRowThis = treatmentRow(t3, instance, TreatmentConditionType.IN_PROGRESS, hoursAgo(1), true);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION,
                List.of(treatmentItemOf(t3).enabled(false).build()),
                List.of(prestationItemOf(p7).enabled(false).steps(new StepUpdateRequestDTO(STEP_70, null, PrestationStepStatus.IN_PROGRESS, false)).build()));

        useCase.execute(INSTANCE_ID, dto);

        verify(stepRowOther, times(1)).disable(authUser);
        verify(stepRowThis, times(1)).disable(authUser);
        verify(treatmentRowOther, times(1)).disable(authUser);
        verify(treatmentRowThis, times(1)).disable(authUser);
        int lastStepRow = Math.max(disabledRowIds.indexOf(stepRowOther.getId()), disabledRowIds.indexOf(stepRowThis.getId()));
        int firstTreatmentRow = Math.min(disabledRowIds.indexOf(treatmentRowOther.getId()), disabledRowIds.indexOf(treatmentRowThis.getId()));
        assertThat(lastStepRow).isLessThan(firstTreatmentRow);
    }

    // ─── Reglas del create repetidas sobre el estado final (D-04, D-36) ───

    /**
     * CASO: Marta manda los 8 dientes del cuadrante 1 como lista en un tratamiento que modifica (el 1) y el
     * tratamiento 2 llega sin cambios.
     * Regla: D-04 — se valida la lista de dientes de los tratamientos tocados (400) y el que no se toca no se revisa.
     * Validación: validateToothListDoesNotCompleteLevel(scope1) lanza BadRequestException y se propaga; esa validación
     * nunca recibe un Scope distinto de scope1.
     */
    @Test
    void execute_touchedTreatmentScope_validatesToothListDoesNotCompleteLevel() {
        Scope scope16 = scope(Tooth.T16);
        Scope scope1 = scope(Tooth.T11, Tooth.T12, Tooth.T13, Tooth.T14, Tooth.T15, Tooth.T16, Tooth.T17, Tooth.T18);
        TreatmentInstance t1 = treatment(TREATMENT_1, scope16, catalogTreatment, TreatmentConditionType.PREEXISTING, hoursAgo(2));
        TreatmentInstance t2 = treatment(TREATMENT_2, scope(Tooth.T21), catalogTreatment, TreatmentConditionType.PREEXISTING, hoursAgo(2));
        ScopeRequestDTO dto1 = scopeDto(Tooth.T11, Tooth.T12, Tooth.T13, Tooth.T14, Tooth.T15, Tooth.T16, Tooth.T17, Tooth.T18);
        when(scopeMapper.toScope(dto1)).thenReturn(scope1);
        when(scopeDomainService.sameContent(scope16, scope1)).thenReturn(false);
        BadRequestException badRequest = new BadRequestException("exception.scopeDomainService.validateToothListDoesNotCompleteLevel.user", null,
                "exception.scopeDomainService.validateToothListDoesNotCompleteLevel.log", new Object[]{"test"}, LogLevel.ERROR);
        doThrow(badRequest).when(scopeDomainService).validateToothListDoesNotCompleteLevel(scope1);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION,
                List.of(treatmentItemOf(t1).scope(dto1).build(), treatmentItemOf(t2).build()), List.of());

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto)).isSameAs(badRequest);

        verify(scopeDomainService).validateToothListDoesNotCompleteLevel(scope1);
        verify(scopeDomainService, never()).validateToothListDoesNotCompleteLevel(argThat((Scope s) -> s != scope1));
    }

    /**
     * CASO: "Prótesis removible" (tratamiento 3) pasa del diente 16 al 26 y ya hay otro tratamiento REQUIRED (el 8)
     * en el 26.
     * Regla: D-04 — el tratamiento movido se pasa a la colisión de ubicación junto con las activas del paciente.
     * Validación: validateLocationCollision([treatment3], [treatment3, treatment8]) con las activas leídas con
     * findActiveByPatientId(5) lanza ConflictException y se propaga.
     */
    @Test
    void execute_movedTreatment_isPassedToLocationCollisionAndRollsBack() {
        Scope scope16 = scope(Tooth.T16);
        Scope scope26 = scope(Tooth.T26);
        TreatmentInstance t3 = treatment(TREATMENT_3, scope16, catalogTreatment, TreatmentConditionType.REQUIRED, hoursAgo(2));
        TreatmentInstance t8 = treatment(TREATMENT_8, scope26, catalogTreatment, TreatmentConditionType.REQUIRED, hoursAgo(2));
        ScopeRequestDTO dto26 = scopeDto(Tooth.T26);
        when(scopeMapper.toScope(dto26)).thenReturn(scope26);
        when(scopeDomainService.sameContent(scope16, scope26)).thenReturn(false);
        ConflictException conflict = conflict("exception.treatmentInstanceDomainService.validateLocationCollision.user");
        doThrow(conflict).when(treatmentInstanceDomainService).validateLocationCollision(List.of(t3), List.of(t3, t8));
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION,
                List.of(treatmentItemOf(t3).scope(dto26).build()), List.of());

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto)).isSameAs(conflict);

        verify(treatmentInstanceRepository).findActiveByPatientId(PATIENT_ID);
        verify(treatmentInstanceDomainService).validateLocationCollision(List.of(t3), List.of(t3, t8));
    }

    /**
     * CASO: Marta deshace el cierre de "Prótesis removible" del diente 16 (tratamiento 3, de CANCELED a REQUIRED, sin
     * prestaciones vivas, sin cambio de ubicación ni de tipo) y ya hay otra "Prótesis removible" REQUIRED (la 8) en el 16.
     * Regla: D-04 — el tratamiento que solo cambia de condición también entra en los tocados que se comparan por colisión.
     * Validación: validateLocationCollision([treatment3], [treatment3, treatment8]) lanza ConflictException y se
     * propaga; consultationEventService.create(any()) nunca. El stub del lanzamiento es lenient para que un use case
     * que no pase el tratamiento 3 falle por AssertionError (no se lanza nada) y no por un stub con otros argumentos;
     * la llamada se afirma igual con verify.
     */
    @Test
    void execute_treatmentConditionChangedOnly_isPassedToLocationCollision() {
        TreatmentInstance t3 = treatment(TREATMENT_3, scope(Tooth.T16), catalogTreatment, TreatmentConditionType.CANCELED, hoursAgo(2));
        TreatmentInstance t8 = treatment(TREATMENT_8, scope(Tooth.T16), catalogTreatment, TreatmentConditionType.REQUIRED, hoursAgo(2));
        ConflictException conflict = conflict("exception.treatmentInstanceDomainService.validateLocationCollision.user");
        lenient().doThrow(conflict).when(treatmentInstanceDomainService).validateLocationCollision(List.of(t3), List.of(t3, t8));
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION,
                List.of(treatmentItemOf(t3).condition(TreatmentConditionType.REQUIRED).build()), List.of());

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto)).isSameAs(conflict);

        verify(treatmentInstanceDomainService).validateLocationCollision(List.of(t3), List.of(t3, t8));
        verify(consultationEventService, never()).create(any());
    }

    /**
     * CASO: "Prótesis removible" (tratamiento 3) está FINISHED, con una fila de historial de esta consulta de hace 1
     * hora; la instancia que se corrige es de hace 3 horas y isInWindow la da por dentro de la ventana (el createdAt
     * de la fila es distinto). Marta le agrega una prestación nueva: el recálculo lo deja IN_PROGRESS. Otra
     * "Prótesis removible" activa (la 8) ocupa el mismo diente 16.
     * Regla: D-04 y D-22 — el tratamiento que se reabre por una prestación nueva entra en los tocados, aunque el
     * request no declare ninguna condición.
     * Validación: validateLocationCollision([treatment3], [treatment3, treatment8]) lanza ConflictException y se
     * propaga. El stub del lanzamiento es lenient por la misma razón que en el caso de condición declarada.
     */
    @Test
    void execute_finishedTreatmentReopenedByNewPrestation_isPassedToLocationCollision() {
        LocalDateTime instanceCreated = hoursAgo(3);
        LocalDateTime rowCreated = hoursAgo(1);
        instanceCreatedAt.set(instanceCreated);
        TreatmentInstance t3 = treatment(TREATMENT_3, scope(Tooth.T16), catalogTreatment, TreatmentConditionType.FINISHED, hoursAgo(240));
        treatmentRow(t3, instance, TreatmentConditionType.FINISHED, rowCreated, true);
        TreatmentInstance t8 = treatment(TREATMENT_8, scope(Tooth.T16), catalogTreatment, TreatmentConditionType.REQUIRED, hoursAgo(2));
        when(consultationInstanceCorrectionDomainService.isInWindow(eq(instanceCreated), any(LocalDateTime.class), eq(WINDOW))).thenReturn(true);
        ConflictException conflict = conflict("exception.treatmentInstanceDomainService.validateLocationCollision.user");
        lenient().doThrow(conflict).when(treatmentInstanceDomainService).validateLocationCollision(List.of(t3), List.of(t3, t8));
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(newPrestationItem(TYPE_4, ref(TREATMENT_3), null, null, null, newStepItem(catalogStepOf(TYPE_4, 1).getId(), PrestationStepStatus.IN_PROGRESS))));

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto)).isSameAs(conflict);

        verify(treatmentInstanceDomainService).validateLocationCollision(List.of(t3), List.of(t3, t8));
    }

    /**
     * CASO: El tratamiento 3 ("Prótesis removible", REQUIRED en el diente 16) viaja con la misma condición y sin otros
     * cambios; en el mismo PUT se agrega un tratamiento nuevo en el diente 26.
     * Regla: D-04 — un tratamiento que viaja sin cambios no se vuelve a chequear por colisión.
     * Validación: la primera lista de validateLocationCollision tiene un solo elemento, el tratamiento nuevo guardado
     * (el mismo objeto), y no contiene al tratamiento 3.
     */
    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void execute_treatmentConditionUnchanged_isNotPassedToLocationCollision() {
        TreatmentInstance t3 = treatment(TREATMENT_3, scope(Tooth.T16), catalogTreatment, TreatmentConditionType.REQUIRED, hoursAgo(2));
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION,
                List.of(treatmentItemOf(t3).condition(TreatmentConditionType.REQUIRED).build(),
                        newTreatmentItem("t1", scopeDto(Tooth.T26), CATALOG_TREATMENT, TreatmentConditionType.REQUIRED)),
                List.of());

        useCase.execute(INSTANCE_ID, dto);

        verify(treatmentInstanceRepository, atLeastOnce()).save(treatmentCaptor.capture());
        List<TreatmentInstance> newTreatments = realOnly(treatmentCaptor.getAllValues());
        assertThat(newTreatments).hasSize(1);
        ArgumentCaptor<List<TreatmentInstance>> touchedCaptor = ArgumentCaptor.forClass((Class) List.class);
        verify(treatmentInstanceDomainService).validateLocationCollision(touchedCaptor.capture(), any());
        assertThat(touchedCaptor.getValue()).hasSize(1);
        assertThat(touchedCaptor.getValue().get(0)).isSameAs(newTreatments.get(0));
        assertThat(touchedCaptor.getValue()).doesNotContain(t3);
    }

    /**
     * CASO: Una prestación nueva IN_PROGRESS y una existente movida (la 7, que cambia de ubicación propia) se
     * comparan con las prestaciones en curso del paciente.
     * Regla: D-04 — validatePrestationInstancePending recibe las prestaciones tocadas (nuevas y movidas).
     * Validación: validatePrestationInstancePending(tocadas, enCurso) con enCurso la lista que devolvió
     * findInProgressByPatientId(5) y tocadas con exactamente la prestación 7 y la nueva guardada (cualquier orden).
     */
    @Test
    void execute_touchedPrestations_arePassedToPendingValidation() {
        Scope scope16 = scope(Tooth.T16);
        Scope scope26 = scope(Tooth.T26);
        PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope16, PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(2));
        step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(2));
        PrestationInstance inProgressOfPatient = mock(PrestationInstance.class);
        List<PrestationInstance> enCurso = List.of(inProgressOfPatient);
        when(prestationInstanceRepository.findInProgressByPatientId(PATIENT_ID)).thenReturn(enCurso);
        ScopeRequestDTO dto26 = scopeDto(Tooth.T26);
        when(scopeMapper.toScope(dto26)).thenReturn(scope26);
        when(scopeDomainService.sameContent(scope16, scope26)).thenReturn(false);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(prestationItemOf(p7).scope(dto26).build(),
                        newPrestationItem(TYPE_9, null, scopeDto(Tooth.T36), null, null, newStepItem(catalogStepOf(TYPE_9, 1).getId(), PrestationStepStatus.IN_PROGRESS))));

        useCase.execute(INSTANCE_ID, dto);

        verify(prestationInstanceDomainService).validatePrestationInstancePending(prestationListCaptor.capture(), eq(enCurso));
        verify(prestationInstanceRepository, atLeastOnce()).save(prestationCaptor.capture());
        PrestationInstance created = realOnly(prestationCaptor.getAllValues()).get(0);
        assertThat(prestationListCaptor.getValue()).containsExactlyInAnyOrder(p7, created);
    }

    /**
     * CASO: "Prótesis acrílica completa" (tipo 504, sin origen requerido) llega como prestación nueva con un
     * tratamiento de origen (el 4).
     * Regla: D-36 — el update llama a la regla de origen no admitido con el tipo y el origen resueltos.
     * Validación: validateOriginNotAllowed(tipo 504, treatment4) lanza ConflictException y se propaga.
     */
    @Test
    void execute_originOnTypeThatDoesNotRequireIt_callsValidateOriginNotAllowed() {
        treatment(TREATMENT_3, scope(Tooth.T16), catalogTreatment, TreatmentConditionType.IN_PROGRESS, hoursAgo(2));
        TreatmentInstance t4 = treatment(TREATMENT_4, scope(Tooth.T26), catalogTreatment, TreatmentConditionType.IN_PROGRESS, hoursAgo(2));
        ConflictException conflict = conflict("exception.prestationInstanceDomainService.validateOriginNotAllowed.user");
        doThrow(conflict).when(prestationInstanceDomainService).validateOriginNotAllowed(type4, t4);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(newPrestationItem(TYPE_4, ref(TREATMENT_3), null, ref(TREATMENT_4), null, newStepItem(catalogStepOf(TYPE_4, 1).getId(), PrestationStepStatus.IN_PROGRESS))));

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto)).isSameAs(conflict);

        verify(prestationInstanceDomainService).validateOriginNotAllowed(type4, t4);
    }

    /**
     * CASO: El tratamiento 3 cambia de tipo (901 a 907) y su prestación 7 (viva, leída de la base) no viaja en el request.
     * Regla: D-04 y D-20 — igual se valida que el tipo de la prestación admita el tratamiento ya cambiado.
     * Validación: validateTreatmentAllowedForType(tipo de la prestación 7, treatment3) lanza ConflictException y se
     * propaga; al momento de la llamada treatment3 ya tiene el catálogo 907.
     */
    @Test
    void execute_changedTreatmentId_revalidatesLivePrestationsEvenIfTheyDoNotTravel() {
        TreatmentInstance t3 = treatment(TREATMENT_3, scope(Tooth.T16), catalogTreatment, TreatmentConditionType.IN_PROGRESS, hoursAgo(2));
        PrestationInstance p7 = prestation(PRESTATION_7, type4, t3, null, Scope.empty(), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(2));
        step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(2));
        AtomicReference<Treatment> treatmentAtCall = new AtomicReference<>();
        ConflictException conflict = conflict("exception.prestationInstanceDomainService.validateTreatmentAllowedForType.user");
        doAnswer(inv -> {
            treatmentAtCall.set(t3.getTreatment());
            throw conflict;
        }).when(prestationInstanceDomainService).validateTreatmentAllowedForType(type4, t3);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION,
                List.of(treatmentItemOf(t3).treatmentId(CATALOG_TREATMENT_7).build()), List.of());

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto)).isSameAs(conflict);

        verify(prestationInstanceDomainService).validateTreatmentAllowedForType(type4, t3);
        assertThat(treatmentAtCall.get()).isSameAs(catalogTreatment7);
    }

    /**
     * CASO: Request con un cambio válido (el tratamiento 1 pasa del diente 16 al 26).
     * Regla: D-04 y ADR-0033 — las reglas sobre el estado final corren después de persistir (flush) y antes de
     * escribir el evento.
     * Validación: flush() exactamente dos veces; el primero (5.6) antes de una lectura findByTreatmentInstanceIdIn de
     * 6.x; el segundo (8.1) antes de validateLocationCollision y de validateToothListDoesNotCompleteLevel; y en orden
     * validateLocationCollision y consultationEventService.create(any()), con las validaciones de un nodo también
     * antes del evento. El orden entre flush y lecturas se mide con el número de secuencia global de las invocaciones
     * (un InOrder con times(1) no distingue dos flush separados por otras llamadas del mismo mock).
     */
    @Test
    void execute_validationsRunAfterFlushAndBeforeEvent_inOrder() {
        Scope scope16 = scope(Tooth.T16);
        Scope scope26 = scope(Tooth.T26);
        TreatmentInstance t1 = treatment(TREATMENT_1, scope16, catalogTreatment, TreatmentConditionType.REQUIRED, hoursAgo(2));
        ScopeRequestDTO dto26 = scopeDto(Tooth.T26);
        when(scopeMapper.toScope(dto26)).thenReturn(scope26);
        when(scopeDomainService.sameContent(scope16, scope26)).thenReturn(false);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION,
                List.of(treatmentItemOf(t1).scope(dto26).build()), List.of());

        useCase.execute(INSTANCE_ID, dto);

        verify(prestationInstanceRepository, times(2)).flush();
        List<Integer> flushes = sequencesOf(prestationInstanceRepository, "flush");
        int flushAfterApplying = flushes.get(0);
        int flushBeforeValidating = flushes.get(1);
        // 5.6: el primer flush va antes de las lecturas de 6.x (las del 2.6 son anteriores y no cuentan).
        assertThat(sequencesOf(prestationInstanceRepository, "findByTreatmentInstanceIdIn"))
                .anyMatch(read -> read > flushAfterApplying && read < flushBeforeValidating);
        // 8.1: el segundo flush va antes de la colisión y de las validaciones de un nodo.
        List<Integer> collisions = sequencesOf(treatmentInstanceDomainService, "validateLocationCollision");
        assertThat(collisions).isNotEmpty().allMatch(call -> call > flushBeforeValidating);
        assertThat(sequencesOf(scopeDomainService, "validateToothListDoesNotCompleteLevel")).isNotEmpty()
                .allMatch(call -> call > flushBeforeValidating);
        // Las validaciones van antes de escribir el evento.
        InOrder order = inOrder(treatmentInstanceDomainService, consultationEventService);
        order.verify(treatmentInstanceDomainService).validateLocationCollision(any(), any());
        order.verify(consultationEventService).create(any());
        assertThat(sequencesOf(scopeDomainService, "validateToothListDoesNotCompleteLevel"))
                .allMatch(call -> call < sequencesOf(consultationEventService, "create").get(0));
    }

    // ─── Reglas del create sobre prestaciones tocadas, historial del tratamiento y steps nuevos ───

    /**
     * CASO: Prestación 7 (tipo 504 con allowedScopes) cambia de padre (tratamiento 1 a 3) y de origen (4 a 2); el
     * tratamiento 1 conserva la prestación 8, que no viaja ni se toca. Parametrizada por regla.
     * Regla: D-04 y D-14 — cada regla del create que mira un solo nodo corre sobre la prestación tocada, con su tipo,
     * el Scope efectivo de resolveLocation(scope propio, tratamiento 3), el tratamiento 3 y el origen 2.
     * Validación: la regla se llama una vez con (tipo 504, scope efectivo) (validatePrestationUnique con [tipo 504];
     * validateOriginRequired con (tipo 504, tratamiento 2); validatePrestationWithoutOwnLocationOfEntities con
     * (tipo 504, scope propio vacío, tratamiento 3, tratamiento 2)); ninguna llamada con el tipo de la prestación 8.
     */
    @ParameterizedTest
    @ValueSource(strings = {"validatePrestationUnique", "validateOriginRequired", "validateScopeAllowedForType", "validateMaxTooth",
            "validateSameMaxillary", "validateSplintingContiguity", "validatePrestationWithoutOwnLocationOfEntities"})
    void execute_touchedPrestation_callsEachSingleNodeValidationWithResolvedArguments(String rule) {
        TreatmentInstance t1 = treatment(TREATMENT_1, scope(Tooth.T11), catalogTreatment, TreatmentConditionType.IN_PROGRESS, hoursAgo(2));
        TreatmentInstance t2 = treatment(TREATMENT_2, scope(Tooth.T12), catalogTreatment, TreatmentConditionType.IN_PROGRESS, hoursAgo(2));
        TreatmentInstance t3 = treatment(TREATMENT_3, scope(Tooth.T13), catalogTreatment, TreatmentConditionType.IN_PROGRESS, hoursAgo(2));
        TreatmentInstance t4 = treatment(TREATMENT_4, scope(Tooth.T14), catalogTreatment, TreatmentConditionType.IN_PROGRESS, hoursAgo(2));
        PrestationInstance p7 = prestation(PRESTATION_7, type4, t1, t4, Scope.empty(), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(2));
        step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(2));
        PrestationInstance p8 = prestation(PRESTATION_8, type9, t1, null, Scope.empty(), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(2));
        step(480L, p8, catalogStepOf(TYPE_9, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(2));
        Scope effective = scope(Tooth.T13);
        when(prestationInstanceDomainService.resolveLocation(argThat((Scope s) -> s != null && s.isEmpty()), eq(t3))).thenReturn(effective);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(prestationItemOf(p7).parent(ref(TREATMENT_3)).origin(ref(TREATMENT_2)).build()));

        useCase.execute(INSTANCE_ID, dto);

        switch (rule) {
            case "validatePrestationUnique" -> {
                verify(prestationInstanceDomainService, times(1)).validatePrestationUnique(List.of(type4));
                verify(prestationInstanceDomainService, never()).validatePrestationUnique(argThat((List<PrestationType> l) -> l.contains(type9)));
            }
            case "validateOriginRequired" -> {
                verify(prestationInstanceDomainService, times(1)).validateOriginRequired(type4, t2);
                verify(prestationInstanceDomainService, never()).validateOriginRequired(eq(type9), any());
            }
            case "validateScopeAllowedForType" -> {
                verify(prestationInstanceDomainService, times(1)).validateScopeAllowedForType(type4, effective);
                verify(prestationInstanceDomainService, never()).validateScopeAllowedForType(eq(type9), any());
            }
            case "validateMaxTooth" -> {
                verify(prestationInstanceDomainService, times(1)).validateMaxTooth(type4, effective);
                verify(prestationInstanceDomainService, never()).validateMaxTooth(eq(type9), any());
            }
            case "validateSameMaxillary" -> {
                verify(prestationInstanceDomainService, times(1)).validateSameMaxillary(type4, effective);
                verify(prestationInstanceDomainService, never()).validateSameMaxillary(eq(type9), any());
            }
            case "validateSplintingContiguity" -> {
                verify(prestationInstanceDomainService, times(1)).validateSplintingContiguity(type4, effective);
                verify(prestationInstanceDomainService, never()).validateSplintingContiguity(eq(type9), any());
            }
            default -> {
                verify(prestationInstanceDomainService, times(1)).validatePrestationWithoutOwnLocationOfEntities(
                        eq(type4), argThat((Scope s) -> s != null && s.isEmpty()), eq(t3), eq(t2));
                verify(prestationInstanceDomainService, never()).validatePrestationWithoutOwnLocationOfEntities(eq(type9), any(), any(), any());
            }
        }
    }

    /**
     * CASO: Prestación nueva "acrílica completa" (tipo 504, ubicación propia) y prestación 7 (tipo 509) cuyo origen
     * pasa del tratamiento 4 al 3; la prestación 8 queda sin tocar.
     * Regla: D-04 — validateOriginState corre con el origen resuelto y la trazabilidad de reemplazo de prestaciones
     * corre con lo tocado, las dos antes de escribir el evento.
     * Validación: validateOriginState(treatment3) una vez; validatePrestationInstanceReplacementTraceability recibe
     * [] de reemplazadas, [] de tratamientos nuevos y exactamente la prestación nueva guardada (ninguna lista trae la
     * prestación 8); ambas antes de consultationEventService.create(any()).
     */
    @Test
    @SuppressWarnings("unchecked")
    void execute_touchedPrestations_callsPrestationLevelCrossValidations() {
        TreatmentInstance t3 = treatment(TREATMENT_3, scope(Tooth.T13), catalogTreatment, TreatmentConditionType.IN_PROGRESS, hoursAgo(2));
        TreatmentInstance t4 = treatment(TREATMENT_4, scope(Tooth.T14), catalogTreatment, TreatmentConditionType.IN_PROGRESS, hoursAgo(2));
        PrestationInstance p7 = prestation(PRESTATION_7, type9, null, t4, Scope.empty(), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(2));
        step(STEP_70, p7, catalogStepOf(TYPE_9, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(2));
        PrestationInstance p8 = prestation(PRESTATION_8, type9, null, null, scope(Tooth.T21), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(2));
        step(480L, p8, catalogStepOf(TYPE_9, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(2));
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(prestationItemOf(p7).origin(ref(TREATMENT_3)).build(),
                        newPrestationItem(TYPE_4, null, scopeDto(Tooth.T16), null, null, newStepItem(catalogStepOf(TYPE_4, 1).getId(), PrestationStepStatus.IN_PROGRESS))));

        useCase.execute(INSTANCE_ID, dto);

        ArgumentCaptor<List<PrestationInstance>> replacedWithoutTreatment = ArgumentCaptor.forClass(List.class);
        ArgumentCaptor<List<TreatmentInstance>> newTreatments = ArgumentCaptor.forClass(List.class);
        ArgumentCaptor<List<PrestationInstance>> newPrestations = ArgumentCaptor.forClass(List.class);
        verify(treatmentInstanceDomainService, times(1)).validateOriginState(t3);
        verify(prestationInstanceDomainService).validatePrestationInstanceReplacementTraceability(
                replacedWithoutTreatment.capture(), newTreatments.capture(), newPrestations.capture());
        verify(prestationInstanceRepository, atLeastOnce()).save(prestationCaptor.capture());
        PrestationInstance created = realOnly(prestationCaptor.getAllValues()).get(0);
        assertThat(replacedWithoutTreatment.getValue()).isEmpty();
        assertThat(newTreatments.getValue()).isEmpty();
        assertThat(newPrestations.getValue()).containsExactly(created);
        assertThat(newPrestations.getValue()).doesNotContain(p8);
        InOrder originOrder = inOrder(treatmentInstanceDomainService, consultationEventService);
        originOrder.verify(treatmentInstanceDomainService).validateOriginState(t3);
        originOrder.verify(consultationEventService).create(any());
        InOrder traceabilityOrder = inOrder(prestationInstanceDomainService, consultationEventService);
        traceabilityOrder.verify(prestationInstanceDomainService).validatePrestationInstanceReplacementTraceability(any(), any(), any());
        traceabilityOrder.verify(consultationEventService).create(any());
    }

    /**
     * CASO: Prestación nueva (ubicación propia) de un tipo con dentistSpecialties; la consulta es de Pérez y el
     * usuario autenticado es de otro rol (canCorrect da true).
     * Regla: D-01 y D-04 — la especialidad de la prestación se valida contra el odontólogo de la consulta, con las
     * especialidades y el label del tipo (el texto que ve el usuario en el mensaje del 403, igual que el create).
     * Validación: validateAllowed(dentistPerez, especialidades del tipo, label del tipo) una vez; ninguna llamada con
     * otro Dentist. Si el use case pasara getName, el mock devuelve null y el verify falla.
     */
    @Test
    void execute_touchedPrestation_validatesSpecialtyAgainstConsultationDentist() {
        Set<DentistSpecialty> typeSpecialties = Set.of(mock(DentistSpecialty.class));
        PrestationType specialtyType = type(513L, false, PrestationScopeType.TOOTH);
        lenient().when(specialtyType.getDentistSpecialties()).thenReturn(typeSpecialties);
        lenient().when(specialtyType.getLabel()).thenReturn("Prótesis especial");
        when(consultationInstanceDomainService.canCorrect(consultation, authUser)).thenReturn(true);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(newPrestationItem(513L, null, scopeDto(Tooth.T16), null, null, newStepItem(catalogStepOf(513L, 1).getId(), PrestationStepStatus.IN_PROGRESS))));

        useCase.execute(INSTANCE_ID, dto);

        verify(dentistSpecialtyDomainService, times(1)).validateAllowed(dentistPerez, typeSpecialties, "Prótesis especial");
        verify(dentistSpecialtyDomainService, never()).validateAllowed(argThat((Dentist d) -> d != dentistPerez), any(), any());
    }

    /**
     * CASO: Se agrega una prestación nueva al tratamiento 3 (guardado REQUIRED), cuya condición final pasa a
     * IN_PROGRESS. Parametrizada con CREATE_ROW, EDIT_ROW, DISABLE_ROW y ENABLE_ROW: resolveHistoryAction (para el
     * contexto del tratamiento, que no nació en el PUT) devuelve la acción del parámetro; el step nuevo sigue con la
     * decisión por defecto (CREATE_ROW).
     * Regla: D-28 — el use case aplica sobre la fila de historial del tratamiento la acción que devolvió el service.
     * Validación: CREATE_ROW, treatmentInstanceHistoryRepository.save de una TreatmentInstanceHistory con tratamiento 3,
     * la instancia y condición IN_PROGRESS (captor). EDIT_ROW, row.applyCondition(IN_PROGRESS). DISABLE_ROW,
     * row.disable(usuario). ENABLE_ROW, row.enable(usuario) y row.applyCondition(IN_PROGRESS). En cada caso el
     * HistoryContext del tratamiento (único con bornInThisPut == false) trae liveRowCreatedAt y disabledRowCreatedAt
     * armados con el createdAt de la instancia que se corrige donde esta consulta tiene fila (viva o deshabilitada; null
     * donde no hay), nunca con el createdAt de la fila. Caso extra NONE: fila viva
     * de esta consulta que ya tiene IN_PROGRESS, con liveRowStateEqualsFinal == true y sin cambios sobre la fila.
     */
    @ParameterizedTest
    @EnumSource(value = HistoryAction.class, names = {"CREATE_ROW", "EDIT_ROW", "DISABLE_ROW", "ENABLE_ROW", "NONE"})
    void execute_treatmentHistoryActions_applyEachActionToTheTreatmentRow(HistoryAction action) {
        LocalDateTime instanceCreated = hoursAgo(3);
        LocalDateTime rowCreated = hoursAgo(1);
        instanceCreatedAt.set(instanceCreated);
        TreatmentInstance t3 = treatment(TREATMENT_3, scope(Tooth.T16), catalogTreatment, TreatmentConditionType.REQUIRED, hoursAgo(240));
        TreatmentInstanceHistory row = switch (action) {
            case EDIT_ROW, DISABLE_ROW -> treatmentRow(t3, instance, TreatmentConditionType.REQUIRED, rowCreated, true);
            case ENABLE_ROW -> treatmentRow(t3, instance, TreatmentConditionType.REQUIRED, rowCreated, false);
            // Caso extra: la fila viva de esta consulta ya tiene la condición final.
            case NONE -> treatmentRow(t3, instance, TreatmentConditionType.IN_PROGRESS, rowCreated, true);
            default -> null;
        };
        when(consultationInstanceCorrectionDomainService.resolveHistoryAction(argThat((HistoryContext c) -> c != null && !c.bornInThisPut()),
                any(LocalDateTime.class), eq(WINDOW))).thenReturn(action);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(newPrestationItem(TYPE_4, ref(TREATMENT_3), null, null, null, newStepItem(catalogStepOf(TYPE_4, 1).getId(), PrestationStepStatus.IN_PROGRESS))));

        useCase.execute(INSTANCE_ID, dto);

        verify(consultationInstanceCorrectionDomainService, atLeastOnce()).resolveHistoryAction(contextCaptor.capture(), any(LocalDateTime.class), eq(WINDOW));
        List<HistoryContext> treatmentContexts = contextCaptor.getAllValues().stream().filter(c -> !c.bornInThisPut()).toList();
        assertThat(treatmentContexts).hasSize(1);
        HistoryContext context = treatmentContexts.get(0);
        switch (action) {
            case EDIT_ROW, DISABLE_ROW, NONE -> {
                assertThat(context.liveRowCreatedAt()).isEqualTo(instanceCreated).isNotEqualTo(rowCreated);
                assertThat(context.disabledRowCreatedAt()).isNull();
            }
            case ENABLE_ROW -> {
                assertThat(context.liveRowCreatedAt()).isNull();
                assertThat(context.disabledRowCreatedAt()).isEqualTo(instanceCreated).isNotEqualTo(rowCreated);
            }
            default -> {
                assertThat(context.liveRowCreatedAt()).isNull();
                assertThat(context.disabledRowCreatedAt()).isNull();
            }
        }
        assertThat(context.liveRowStateEqualsFinal()).isEqualTo(action == HistoryAction.NONE);
        switch (action) {
            case CREATE_ROW -> {
                verify(treatmentInstanceHistoryRepository, times(1)).save(treatmentHistoryCaptor.capture());
                assertThat(treatmentHistoryCaptor.getValue().getTreatmentInstance()).isSameAs(t3);
                assertThat(treatmentHistoryCaptor.getValue().getConsultationInstance()).isSameAs(instance);
                assertThat(treatmentHistoryCaptor.getValue().getTreatmentCondition()).isEqualTo(TreatmentConditionType.IN_PROGRESS);
            }
            case EDIT_ROW -> verify(row).applyCondition(TreatmentConditionType.IN_PROGRESS);
            case DISABLE_ROW -> verify(row).disable(authUser);
            case ENABLE_ROW -> {
                verify(row).enable(authUser);
                verify(row).applyCondition(TreatmentConditionType.IN_PROGRESS);
            }
            default -> {
                verify(row, never()).applyCondition(any());
                verify(row, never()).disable(any());
                verify(row, never()).enable(any());
                verify(treatmentInstanceHistoryRepository, never()).save(any());
            }
        }
    }

    /**
     * CASO: Marta deshace su corrección sobre el step 70 (guardado IN_PROGRESS): no hay fila viva de esta consulta,
     * hay una deshabilitada de hace 1 hora, existe una fila viva anterior de la consulta 1 (IN_PROGRESS) y el estado
     * final es FINISHED. resolveHistoryAction devuelve ENABLE_ROW.
     * Regla: D-28 caso 2 — se rehabilita la fila deshabilitada con el estado nuevo; no se crea una segunda fila.
     * Validación: HistoryContext capturado con liveRowCreatedAt == null, disabledRowCreatedAt = createdAt de la
     * instancia que se corrige (no el de la fila deshabilitada, de hace 1 h), finalEqualsPreviousLiveRow == false y bornInThisPut == false; row.enable(usuario) y
     * row.applyStatus(FINISHED); prestationStepInstanceHistoryRepository.save(any()) nunca.
     */
    @Test
    void execute_undoCorrection_buildsContextWithDisabledRowAndEnablesIt() {
        LocalDateTime instanceCreated = hoursAgo(3);
        LocalDateTime disabledCreated = hoursAgo(1);
        instanceCreatedAt.set(instanceCreated);
        PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope(Tooth.T16), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(240));
        PrestationStepInstance step70 = step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(240));
        PrestationStepInstanceHistory disabledRow = stepRow(step70, instance, PrestationStepStatus.FINISHED, disabledCreated, false);
        stepRow(step70, otherInstance, PrestationStepStatus.IN_PROGRESS, hoursAgo(120), true);
        when(consultationInstanceCorrectionDomainService.resolveHistoryAction(any(HistoryContext.class), any(LocalDateTime.class), eq(WINDOW)))
                .thenReturn(HistoryAction.ENABLE_ROW);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(prestationItemOf(p7).steps(new StepUpdateRequestDTO(STEP_70, null, PrestationStepStatus.FINISHED, true)).build()));

        useCase.execute(INSTANCE_ID, dto);

        verify(consultationInstanceCorrectionDomainService).resolveHistoryAction(contextCaptor.capture(), any(LocalDateTime.class), eq(WINDOW));
        HistoryContext context = contextCaptor.getValue();
        assertThat(context.liveRowCreatedAt()).isNull();
        assertThat(context.disabledRowCreatedAt()).isEqualTo(instanceCreated).isNotEqualTo(disabledCreated);
        assertThat(context.finalEqualsPreviousLiveRow()).isFalse();
        assertThat(context.bornInThisPut()).isFalse();
        verify(disabledRow).enable(authUser);
        verify(disabledRow).applyStatus(PrestationStepStatus.FINISHED);
        verify(prestationStepInstanceHistoryRepository, never()).save(any());
    }

    /**
     * CASO: Marta agrega a la prestación 7 (steps vivos 70 y 71) un step del catálogo de su tipo (stepId 880, el 80
     * del plan).
     * Regla: D-10 y D-28 caso 3 — el step nuevo de una prestación existente se crea y nace con su fila de historial.
     * Validación: prestationStepInstanceRepository.save de un PrestationStepInstance real con la prestación 7, el step
     * de catálogo 880 y el estado pedido; resolveHistoryAction recibió un contexto con bornInThisPut == true y se guardó
     * una fila nueva (real) con ese step, la instancia y el estado; validateFinalStepChain y
     * calculatePrestationInstanceStatus reciben (catálogo del tipo, [step 70, step 71, step nuevo]) (captor, contenido
     * afirmado en cualquier orden).
     */
    @Test
    @SuppressWarnings("unchecked")
    void execute_existingPrestationGetsNewStep_createsStepAndHistoryRow() {
        PrestationStep catalogStep880 = catalogStep(880L, type4, 3);
        catalogStepsById.put(880L, catalogStep880);
        catalogStepsByType.put(TYPE_4, List.of(catalogStepOf(TYPE_4, 1), catalogStepOf(TYPE_4, 2), catalogStep880));
        PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope(Tooth.T16), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(2));
        PrestationStepInstance step70 = step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.FINISHED, hoursAgo(2));
        PrestationStepInstance step71 = step(STEP_71, p7, catalogStepOf(TYPE_4, 2), PrestationStepStatus.FINISHED, hoursAgo(2));
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(prestationItemOf(p7).steps(stepItemOf(step70), stepItemOf(step71), newStepItem(880L, PrestationStepStatus.IN_PROGRESS)).build()));

        useCase.execute(INSTANCE_ID, dto);

        ArgumentCaptor<PrestationStepInstance> stepCaptor = ArgumentCaptor.forClass(PrestationStepInstance.class);
        verify(prestationStepInstanceRepository, atLeastOnce()).save(stepCaptor.capture());
        PrestationStepInstance created = realOnly(stepCaptor.getAllValues()).get(0);
        assertThat(created.getPrestationInstance()).isSameAs(p7);
        assertThat(created.getStep()).isSameAs(catalogStep880);
        assertThat(created.getStatus()).isEqualTo(PrestationStepStatus.IN_PROGRESS);
        verify(consultationInstanceCorrectionDomainService, atLeastOnce()).resolveHistoryAction(contextCaptor.capture(), any(LocalDateTime.class), eq(WINDOW));
        assertThat(contextCaptor.getAllValues()).filteredOn(HistoryContext::bornInThisPut).hasSize(1);
        verify(prestationStepInstanceHistoryRepository, times(1)).save(stepHistoryCaptor.capture());
        PrestationStepInstanceHistory row = stepHistoryCaptor.getValue();
        assertThat(row.getPrestationStepInstance()).isSameAs(created);
        assertThat(row.getConsultationInstance()).isSameAs(instance);
        assertThat(row.getStatus()).isEqualTo(PrestationStepStatus.IN_PROGRESS);
        // La cadena final y el estado de la prestación se calculan con los tres steps vivos.
        List<PrestationStep> catalog = catalogStepsByType.get(TYPE_4);
        ArgumentCaptor<List<PrestationStepInstance>> chainSteps = ArgumentCaptor.forClass(List.class);
        ArgumentCaptor<List<PrestationStepInstance>> statusSteps = ArgumentCaptor.forClass(List.class);
        verify(prestationInstanceDomainService).validateFinalStepChain(eq(catalog), chainSteps.capture());
        verify(prestationInstanceDomainService).calculatePrestationInstanceStatus(eq(catalog), statusSteps.capture());
        assertThat(chainSteps.getValue()).containsExactlyInAnyOrder(step70, step71, created);
        assertThat(statusSteps.getValue()).containsExactlyInAnyOrder(step70, step71, created);
        // El step nuevo se valida contra el catálogo del tipo que el paso 2.4 ya leyó.
        verify(prestationInstanceDomainService).validateStepInCatalog(TYPE_4, 880L, catalog);
    }

    /**
     * CASO: El step nuevo de la prestación 7 existente (stepId 899, el 99 del plan, que es de otro tipo) no es del
     * catálogo de su tipo; el request trae además sus steps 70 y 71.
     * Regla: D-11 y T-02 — se valida contra el catálogo ya leído, sin una consulta por step (400).
     * Validación: validateStepInCatalog(tipo 504, 899, catálogo del tipo) lanza BadRequestException y se propaga;
     * prestationStepInstanceRepository.save(any()) nunca; validatePrestationStep nunca.
     */
    @Test
    void execute_existingPrestationNewStepNotInCatalog_throwsBadRequest() {
        catalogStepsById.put(899L, catalogStep(899L, type9, 3));
        PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope(Tooth.T16), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(2));
        PrestationStepInstance step70 = step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(2));
        PrestationStepInstance step71 = step(STEP_71, p7, catalogStepOf(TYPE_4, 2), PrestationStepStatus.IN_PROGRESS, hoursAgo(2));
        BadRequestException badRequest = new BadRequestException("exception.validatePrestationStep.user", null,
                "exception.validatePrestationStep.log", new Object[]{"test"}, LogLevel.ERROR);
        List<PrestationStep> catalog = catalogStepsByType.get(TYPE_4);
        doThrow(badRequest).when(prestationInstanceDomainService).validateStepInCatalog(TYPE_4, 899L, catalog);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(prestationItemOf(p7).steps(stepItemOf(step70), stepItemOf(step71), newStepItem(899L, PrestationStepStatus.IN_PROGRESS)).build()));

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto)).isSameAs(badRequest);

        verify(prestationInstanceDomainService).validateStepInCatalog(TYPE_4, 899L, catalog);
        verify(prestationStepInstanceRepository, never()).save(any());
        verify(prestationInstanceDomainService, never()).validatePrestationStep(any(), any());
    }

    /**
     * CASO: Marta carga una prestación nueva del tipo 504 con tres steps nuevos (stepId 880, 881 y 882 del catálogo
     * del tipo).
     * Regla: T-02 — el catálogo del tipo se lee una sola vez y cada step nuevo se valida contra esa lectura, sin una
     * consulta por step.
     * Validación: prestationStepRepository.findByPrestationIdInFetchStep se llamó una vez; validateStepInCatalog se
     * llamó tres veces, una por step, con (tipo 504, stepId, el mismo catálogo del tipo); validatePrestationStep nunca.
     */
    @Test
    void execute_newStepsOfNewPrestation_validateAgainstCatalogReadOnce() {
        List<PrestationStep> newCatalog = List.of(catalogStep(880L, type4, 1), catalogStep(881L, type4, 2), catalogStep(882L, type4, 3));
        newCatalog.forEach(s -> catalogStepsById.put(s.getId(), s));
        catalogStepsByType.put(TYPE_4, newCatalog);
        List<PrestationStep> catalog = catalogStepsByType.get(TYPE_4);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(newPrestationItem(TYPE_4, null, scopeDto(Tooth.T16), null, null,
                        newStepItem(880L, PrestationStepStatus.IN_PROGRESS),
                        newStepItem(881L, PrestationStepStatus.IN_PROGRESS),
                        newStepItem(882L, PrestationStepStatus.IN_PROGRESS))));

        useCase.execute(INSTANCE_ID, dto);

        verify(prestationStepRepository, times(1)).findByPrestationIdInFetchStep(any());
        verify(prestationInstanceDomainService).validateStepInCatalog(TYPE_4, 880L, catalog);
        verify(prestationInstanceDomainService).validateStepInCatalog(TYPE_4, 881L, catalog);
        verify(prestationInstanceDomainService).validateStepInCatalog(TYPE_4, 882L, catalog);
        verify(prestationInstanceDomainService, never()).validatePrestationStep(any(), any());
    }

    // ─── Ancla de nacimiento de cada nodo (D-03) ───

    /**
     * CASO: El tratamiento 3 nació en la consulta 1 hace 72 horas (sus filas de historial vivas son de la instancia 1)
     * y llega con otra ubicación (diente 16 a 26). La instancia que se corrige (10 h) y la instancia de las filas de
     * los steps de su prestación 7 (20 h) son otras y están dentro de ventana; la prestación 7 no viaja.
     * Regla: D-03 — la ubicación del tratamiento se mide desde la instancia de nacimiento de sus propias filas
     * (resolveBirthAnchor), no desde la instancia que se corrige ni desde las filas de los steps.
     * Validación: resolveBirthAnchor recibe las fechas de las filas del tratamiento 3 (solo la de la instancia 1, no
     * la de las filas de los steps) y devuelve la de la instancia 1; shouldApply(true, createdAt de la instancia 1,
     * any, 48h) lanza ConflictException y se propaga; treatment3.changeScope(any()) nunca.
     */
    @Test
    void execute_treatmentBirthAnchor_changedScopeOutsideWindow_throwsConflict() {
        LocalDateTime instanceCreated = hoursAgo(10);
        LocalDateTime stepsInstanceCreated = hoursAgo(20);
        LocalDateTime instance1Created = hoursAgo(72);
        instanceCreatedAt.set(instanceCreated);
        ConsultationInstance instance1 = earlierInstance(381L, instance1Created);
        ConsultationInstance stepsInstance = earlierInstance(382L, stepsInstanceCreated);
        Scope scope16 = scope(Tooth.T16);
        Scope scope26 = scope(Tooth.T26);
        TreatmentInstance t3 = treatment(TREATMENT_3, scope16, catalogTreatment, TreatmentConditionType.IN_PROGRESS, hoursAgo(5));
        treatmentRow(t3, instance1, TreatmentConditionType.IN_PROGRESS, instance1Created, true);
        PrestationInstance p7 = prestation(PRESTATION_7, type4, t3, null, Scope.empty(), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(5));
        PrestationStepInstance step70 = step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(5));
        stepRow(step70, stepsInstance, PrestationStepStatus.IN_PROGRESS, stepsInstanceCreated, true);
        ScopeRequestDTO dto26 = scopeDto(Tooth.T26);
        when(scopeMapper.toScope(dto26)).thenReturn(scope26);
        when(scopeDomainService.sameContent(scope16, scope26)).thenReturn(false);
        ConflictException conflict = conflict("exception.consultationInstanceCorrectionDomainService.shouldApply.outsideWindow.user");
        doThrow(conflict).when(consultationInstanceCorrectionDomainService).shouldApply(eq(true), eq(instance1Created), any(LocalDateTime.class), eq(WINDOW));
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION,
                List.of(treatmentItemOf(t3).scope(dto26).build()), List.of());

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto)).isSameAs(conflict);

        verify(consultationInstanceCorrectionDomainService, atLeastOnce()).resolveBirthAnchor(anchorRowsCaptor.capture());
        assertThat(anchorRowsCaptor.getAllValues()).anySatisfy(createdAts -> assertThat(createdAts).containsExactly(instance1Created));
        assertThat(anchorRowsCaptor.getAllValues()).noneSatisfy(createdAts -> assertThat(createdAts).contains(stepsInstanceCreated));
        verify(consultationInstanceCorrectionDomainService).shouldApply(eq(true), eq(instance1Created), any(LocalDateTime.class), eq(WINDOW));
        verify(t3, never()).changeScope(any());
    }

    /**
     * CASO: La prestación 7 nació en la consulta 1 hace 72 horas (las filas de historial vivas de sus steps son de la
     * instancia 1), no tiene pagos y llega con otra promoción. La instancia que se corrige es de hace 10 horas y el
     * tratamiento 3 del que cuelga tiene filas de una instancia de hace 30 horas.
     * Regla: D-03 — el dinero se mide desde la instancia de nacimiento de la prestación (resolveBirthAnchor sobre las
     * filas de sus steps), no desde la instancia que se corrige ni desde el tratamiento.
     * Validación: resolveBirthAnchor devuelve el createdAt de la instancia 1; shouldApply(true, createdAt de la
     * instancia 1, any, 48h) lanza ConflictException y se propaga; prestation7.changeMoney(any(), any(), any(), any()) nunca.
     */
    @Test
    void execute_prestationBirthAnchor_changedMoneyOutsideWindow_throwsConflict() {
        LocalDateTime instanceCreated = hoursAgo(10);
        LocalDateTime instance1Created = hoursAgo(72);
        LocalDateTime treatmentInstanceCreated = hoursAgo(30);
        instanceCreatedAt.set(instanceCreated);
        ConsultationInstance instance1 = earlierInstance(381L, instance1Created);
        ConsultationInstance treatmentInstance = earlierInstance(382L, treatmentInstanceCreated);
        TreatmentInstance t3 = treatment(TREATMENT_3, scope(Tooth.T16), catalogTreatment, TreatmentConditionType.IN_PROGRESS, hoursAgo(5));
        treatmentRow(t3, treatmentInstance, TreatmentConditionType.IN_PROGRESS, treatmentInstanceCreated, true);
        PrestationInstance p7 = prestation(PRESTATION_7, type4, t3, null, Scope.empty(), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(5));
        PrestationStepInstance step70 = step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(5));
        stepRow(step70, instance1, PrestationStepStatus.IN_PROGRESS, instance1Created, true);
        ConflictException conflict = conflict("exception.consultationInstanceCorrectionDomainService.shouldApply.outsideWindow.user");
        doThrow(conflict).when(consultationInstanceCorrectionDomainService).shouldApply(eq(true), eq(instance1Created), any(LocalDateTime.class), eq(WINDOW));
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(prestationItemOf(p7).promotionId(PROMOTION_3).build()));

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto)).isSameAs(conflict);

        verify(consultationInstanceCorrectionDomainService).shouldApply(eq(true), eq(instance1Created), any(LocalDateTime.class), eq(WINDOW));
        verify(p7, never()).changeMoney(any(), any(), any(), any());
    }

    /**
     * CASO: La prestación 7 nació en la consulta 1 hace 72 horas (filas de historial vivas de sus steps de la instancia
     * 1), colgada del tratamiento 3 con origen en el tratamiento 2. Parametrizada: llega con otro padre (de 3 a 4) o con
     * otro origen (de 2 a 4). La instancia que se corrige es de hace 10 horas.
     * Regla: D-03 — el padre y el origen se miden desde la instancia de nacimiento de la prestación (resolveBirthAnchor
     * sobre las filas de sus steps).
     * Validación: en cada caso resolveBirthAnchor devuelve el createdAt de la instancia 1; shouldApply(true, createdAt
     * de la instancia 1, any, 48h) lanza ConflictException y se propaga; prestation7.changeTreatmentInstance(any()) y
     * prestation7.changeOriginTreatmentInstance(any()) nunca.
     */
    @ParameterizedTest
    @ValueSource(strings = {"parent", "origin"})
    void execute_prestationBirthAnchor_changedParentAndOriginOutsideWindow_throwsConflict(String changed) {
        LocalDateTime instanceCreated = hoursAgo(10);
        LocalDateTime instance1Created = hoursAgo(72);
        instanceCreatedAt.set(instanceCreated);
        ConsultationInstance instance1 = earlierInstance(381L, instance1Created);
        TreatmentInstance t2 = treatment(TREATMENT_2, scope(Tooth.T12), catalogTreatment, TreatmentConditionType.IN_PROGRESS, hoursAgo(40));
        TreatmentInstance t3 = treatment(TREATMENT_3, scope(Tooth.T13), catalogTreatment, TreatmentConditionType.IN_PROGRESS, hoursAgo(30));
        treatment(TREATMENT_4, scope(Tooth.T14), catalogTreatment, TreatmentConditionType.IN_PROGRESS, hoursAgo(50));
        PrestationInstance p7 = prestation(PRESTATION_7, type4, t3, t2, Scope.empty(), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(5));
        PrestationStepInstance step70 = step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(5));
        stepRow(step70, instance1, PrestationStepStatus.IN_PROGRESS, instance1Created, true);
        ConflictException conflict = conflict("exception.consultationInstanceCorrectionDomainService.shouldApply.outsideWindow.user");
        doThrow(conflict).when(consultationInstanceCorrectionDomainService).shouldApply(eq(true), eq(instance1Created), any(LocalDateTime.class), eq(WINDOW));
        PItem item = prestationItemOf(p7);
        if (changed.equals("parent")) {
            item.parent(ref(TREATMENT_4));
        } else {
            item.origin(ref(TREATMENT_4));
        }
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(), List.of(item.build()));

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto)).isSameAs(conflict);

        verify(consultationInstanceCorrectionDomainService).shouldApply(eq(true), eq(instance1Created), any(LocalDateTime.class), eq(WINDOW));
        verify(p7, never()).changeTreatmentInstance(any());
        verify(p7, never()).changeOriginTreatmentInstance(any());
    }

    // ─── Altas y ancla de nacimiento medida desde la instancia (D-03) ───

    /**
     * CASO: La instancia 4 de Marta se guardó hace 60 horas y sigue siendo la última. Parametrizada con los tres tipos
     * de alta: un tratamiento nuevo, una prestación nueva y un step nuevo en una prestación existente. Lo demás del
     * request es igual a lo guardado.
     * Regla: D-03 — las altas se miden desde el createdAt de la instancia que se corrige: fuera de ventana es 409 y no
     * se crea nada.
     * Validación: shouldApply(true, instance.getCreatedAt(), any, 48h) lanza ConflictException y se propaga; ningún
     * save de tratamientos, prestaciones ni steps y consultationEventService.create(any()) nunca.
     */
    @ParameterizedTest
    @ValueSource(strings = {"newTreatment", "newPrestation", "newStepOnExistingPrestation"})
    void execute_newItemsOnInstanceOutsideWindow_throwsConflictBeforeCreatingAnything(String addition) {
        LocalDateTime instanceCreated = hoursAgo(60);
        instanceCreatedAt.set(instanceCreated);
        ConflictException conflict = conflict("exception.consultationInstanceCorrectionDomainService.shouldApply.outsideWindow.user");
        doThrow(conflict).when(consultationInstanceCorrectionDomainService).shouldApply(eq(true), eq(instanceCreated), any(LocalDateTime.class), eq(WINDOW));
        ConsultationInstanceUpdateRequestDTO built;
        if (addition.equals("newTreatment")) {
            built = request(STORED_OBSERVATION,
                    List.of(newTreatmentItem("t1", scopeDto(Tooth.T26), CATALOG_TREATMENT, TreatmentConditionType.PREEXISTING)), List.of());
        } else if (addition.equals("newPrestation")) {
            built = request(STORED_OBSERVATION, List.of(),
                    List.of(newPrestationItem(TYPE_4, null, scopeDto(Tooth.T16), null, null, newStepItem(catalogStepOf(TYPE_4, 1).getId(), PrestationStepStatus.IN_PROGRESS))));
        } else {
            PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope(Tooth.T16), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(61));
            PrestationStepInstance step70 = step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(61));
            stepRow(step70, instance, PrestationStepStatus.IN_PROGRESS, instanceCreated, true);
            built = request(STORED_OBSERVATION, List.of(),
                    List.of(prestationItemOf(p7).steps(stepItemOf(step70), newStepItem(catalogStepOf(TYPE_4, 2).getId(), PrestationStepStatus.IN_PROGRESS)).build()));
        }
        ConsultationInstanceUpdateRequestDTO dto = built;

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto)).isSameAs(conflict);

        verify(consultationInstanceCorrectionDomainService).shouldApply(eq(true), eq(instanceCreated), any(LocalDateTime.class), eq(WINDOW));
        verify(treatmentInstanceRepository, never()).save(any());
        verify(prestationInstanceRepository, never()).save(any());
        verify(prestationStepInstanceRepository, never()).save(any());
        verify(consultationEventService, never()).create(any());
    }

    /**
     * CASO: Marta agrega una prestación nueva a la instancia 4, guardada hace 1 hora.
     * Regla: D-03 — las altas se miden desde el createdAt de la instancia que se corrige; dentro de ventana se crean.
     * Validación: shouldApply(true, instance.getCreatedAt(), any, 48h) devuelve true y se llama una vez para las
     * altas; la prestación nueva se persiste (ArgumentCaptor).
     */
    @Test
    void execute_newItemsOnInstanceInsideWindow_measuresFromInstanceCreatedAt() {
        LocalDateTime instanceCreated = hoursAgo(1);
        instanceCreatedAt.set(instanceCreated);
        when(consultationInstanceCorrectionDomainService.shouldApply(eq(true), eq(instanceCreated), any(LocalDateTime.class), eq(WINDOW))).thenReturn(true);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(newPrestationItem(TYPE_4, null, scopeDto(Tooth.T16), null, null, newStepItem(catalogStepOf(TYPE_4, 1).getId(), PrestationStepStatus.IN_PROGRESS))));

        useCase.execute(INSTANCE_ID, dto);

        verify(consultationInstanceCorrectionDomainService, times(1)).shouldApply(eq(true), eq(instanceCreated), any(LocalDateTime.class), eq(WINDOW));
        verify(prestationInstanceRepository, atLeastOnce()).save(prestationCaptor.capture());
        assertThat(realOnly(prestationCaptor.getAllValues())).hasSize(1);
    }

    /**
     * CASO: La prestación 7, el tratamiento 3 o el step 70 los agregó Marta en un PUT de la consulta 1 (instancia 1
     * guardada hace 60 horas). El registro tiene createdAt de hace 1 hora (la hora de ese PUT) pero sus filas de
     * historial vivas son de la instancia 1. Parametrizada: cambia la ubicación de la prestación 7, cambia la
     * ubicación del tratamiento 3, o se da de baja el step 70.
     * Regla: D-03 — la ventana se mide desde la instancia de nacimiento (la de sus filas de historial), no desde el
     * createdAt del registro, que en un PUT es la hora del PUT y renovaría la ventana.
     * Validación: resolveBirthAnchor recibe [createdAt de la instancia 1]; shouldApply(true, createdAt de la instancia
     * 1, any, 48h) lanza ConflictException y se propaga, y nunca se llama con true y el createdAt del registro;
     * prestation7.changeScope, treatment3.changeScope y step70.disable nunca (el del caso que corresponde).
     */
    @ParameterizedTest
    @ValueSource(strings = {"prestationLocation", "treatmentLocation", "stepDown"})
    void execute_bornInPutOfOlderConsultation_measuresFromInstanceOfBirthNotFromRowCreation(String changed) {
        LocalDateTime instance1Created = hoursAgo(60);
        LocalDateTime registryCreated = hoursAgo(1);
        ConsultationInstance instance1 = earlierInstance(381L, instance1Created);
        Scope scope16 = scope(Tooth.T16);
        Scope scope26 = scope(Tooth.T26);
        ScopeRequestDTO dto26 = scopeDto(Tooth.T26);
        ConflictException conflict = conflict("exception.consultationInstanceCorrectionDomainService.shouldApply.outsideWindow.user");
        doThrow(conflict).when(consultationInstanceCorrectionDomainService).shouldApply(eq(true), eq(instance1Created), any(LocalDateTime.class), eq(WINDOW));
        ConsultationInstanceUpdateRequestDTO built;
        Runnable nothingApplied;
        if (changed.equals("treatmentLocation")) {
            TreatmentInstance t3 = treatment(TREATMENT_3, scope16, catalogTreatment, TreatmentConditionType.PREEXISTING, registryCreated);
            treatmentRow(t3, instance1, TreatmentConditionType.PREEXISTING, instance1Created, true);
            when(scopeMapper.toScope(dto26)).thenReturn(scope26);
            when(scopeDomainService.sameContent(scope16, scope26)).thenReturn(false);
            built = request(STORED_OBSERVATION, List.of(treatmentItemOf(t3).scope(dto26).build()), List.of());
            nothingApplied = () -> verify(t3, never()).changeScope(any());
        } else if (changed.equals("prestationLocation")) {
            PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope16, PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, registryCreated);
            PrestationStepInstance step70 = step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, registryCreated);
            stepRow(step70, instance1, PrestationStepStatus.IN_PROGRESS, instance1Created, true);
            when(scopeMapper.toScope(dto26)).thenReturn(scope26);
            when(scopeDomainService.sameContent(scope16, scope26)).thenReturn(false);
            built = request(STORED_OBSERVATION, List.of(), List.of(prestationItemOf(p7).scope(dto26).build()));
            nothingApplied = () -> verify(p7, never()).changeScope(any());
        } else {
            PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope16, PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, registryCreated);
            PrestationStepInstance step5 = step(STEP_5, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.FINISHED, registryCreated);
            PrestationStepInstance step6 = step(STEP_6, p7, catalogStepOf(TYPE_4, 2), PrestationStepStatus.IN_PROGRESS, registryCreated);
            stepRow(step5, instance1, PrestationStepStatus.FINISHED, instance1Created, true);
            stepRow(step6, instance1, PrestationStepStatus.IN_PROGRESS, instance1Created, true);
            built = request(STORED_OBSERVATION, List.of(),
                    List.of(prestationItemOf(p7).steps(stepItemOf(step5), new StepUpdateRequestDTO(STEP_6, null, PrestationStepStatus.IN_PROGRESS, false)).build()));
            nothingApplied = () -> verify(step6, never()).disable(any());
        }
        ConsultationInstanceUpdateRequestDTO dto = built;

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto)).isSameAs(conflict);

        verify(consultationInstanceCorrectionDomainService, atLeastOnce()).resolveBirthAnchor(anchorRowsCaptor.capture());
        assertThat(anchorRowsCaptor.getAllValues()).anySatisfy(createdAts -> assertThat(createdAts).containsExactly(instance1Created));
        verify(consultationInstanceCorrectionDomainService).shouldApply(eq(true), eq(instance1Created), any(LocalDateTime.class), eq(WINDOW));
        verify(consultationInstanceCorrectionDomainService, never()).shouldApply(eq(true), eq(registryCreated), any(LocalDateTime.class), any(Duration.class));
        nothingApplied.run();
    }

    /**
     * CASO: La prestación 7 tiene el step 70 con una fila viva de la instancia 1 (hace 60 h) y el step 71, agregado
     * después, con una fila viva de la instancia 3 (hace 1 h). Cambia la ubicación de la prestación.
     * Regla: D-03 — el nacimiento de una prestación es el más antiguo entre las filas de todos sus steps vivos.
     * Validación: resolveBirthAnchor recibe (ArgumentCaptor) las fechas de las instancias de las filas de los dos
     * steps, la de la instancia 1 y la de la 3.
     */
    @Test
    void execute_prestationBirthAnchor_usesEarliestRowAmongAllLiveSteps() {
        LocalDateTime instance1Created = hoursAgo(60);
        LocalDateTime instance3Created = hoursAgo(1);
        ConsultationInstance instance1 = earlierInstance(381L, instance1Created);
        ConsultationInstance instance3 = earlierInstance(383L, instance3Created);
        Scope scope16 = scope(Tooth.T16);
        Scope scope26 = scope(Tooth.T26);
        PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope16, PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(1));
        PrestationStepInstance step70 = step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(1));
        PrestationStepInstance step71 = step(STEP_71, p7, catalogStepOf(TYPE_4, 2), PrestationStepStatus.IN_PROGRESS, hoursAgo(1));
        stepRow(step70, instance1, PrestationStepStatus.IN_PROGRESS, instance1Created, true);
        stepRow(step71, instance3, PrestationStepStatus.IN_PROGRESS, instance3Created, true);
        ScopeRequestDTO dto26 = scopeDto(Tooth.T26);
        when(scopeMapper.toScope(dto26)).thenReturn(scope26);
        when(scopeDomainService.sameContent(scope16, scope26)).thenReturn(false);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(prestationItemOf(p7).scope(dto26).build()));

        useCase.execute(INSTANCE_ID, dto);

        verify(consultationInstanceCorrectionDomainService, atLeastOnce()).resolveBirthAnchor(anchorRowsCaptor.capture());
        assertThat(anchorRowsCaptor.getAllValues())
                .anySatisfy(createdAts -> assertThat(createdAts).containsExactlyInAnyOrder(instance1Created, instance3Created));
    }

    /**
     * CASO: El tratamiento 3 existe pero no tiene ninguna fila de historial viva (dato inconsistente) y llega con otra
     * ubicación (diente 16 a 26).
     * Regla: D-03 — sin filas no hay ancla de nacimiento: el 409 de resolveBirthAnchor se propaga y no se usa el
     * createdAt del tratamiento como valor de reserva.
     * Validación: resolveBirthAnchor recibe una colección vacía y su ConflictException se propaga; shouldApply nunca
     * con changed = true (un valor de reserva reabriría la ventana); treatment3.changeScope(any()) nunca.
     */
    @Test
    void execute_entityWithoutLiveRows_propagatesNoRowsConflictAndAppliesNothing() {
        TreatmentInstance t3 = treatment(TREATMENT_3, scope(Tooth.T16), catalogTreatment, TreatmentConditionType.PREEXISTING, hoursAgo(1));
        ScopeRequestDTO dto26 = scopeDto(Tooth.T26);
        ConflictException noRows = conflict("exception.consultationInstanceCorrectionDomainService.resolveBirthAnchor.noRows.user");
        when(consultationInstanceCorrectionDomainService.resolveBirthAnchor(argThat((Collection<LocalDateTime> c) -> c != null && c.isEmpty())))
                .thenThrow(noRows);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION,
                List.of(treatmentItemOf(t3).scope(dto26).build()), List.of());

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto)).isSameAs(noRows);

        verify(consultationInstanceCorrectionDomainService, atLeastOnce()).resolveBirthAnchor(anchorRowsCaptor.capture());
        assertThat(anchorRowsCaptor.getAllValues()).allSatisfy(createdAts -> assertThat(createdAts).isEmpty());
        verify(consultationInstanceCorrectionDomainService, never()).shouldApply(eq(true), any(), any(), any());
        verify(t3, never()).changeScope(any());
    }

    /**
     * CASO: La prestación 7 de Marta nació en la consulta 1 hace 72 horas (fila viva de su step 70 en la instancia 1).
     * Hoy, en una instancia de hace 1 hora, agrega un step nuevo del catálogo de su tipo ("Prueba de metal").
     * Regla: D-03 — un step nuevo es un alta y se mide desde el createdAt de la instancia que se corrige, no desde el
     * nacimiento de la prestación a la que se agrega.
     * Validación: respuesta 200; el step nuevo se guarda con la prestación 7 (ArgumentCaptor);
     * shouldApply(true, createdAt de la instancia 1, any, 48h) nunca (lanzaría ConflictException) y
     * shouldApply(true, createdAt de la instancia corregida, any, 48h) se llama y devuelve true.
     */
    @Test
    void execute_newStepOnOldPrestation_measuresFromCorrectedInstanceNotPrestationBirth() {
        LocalDateTime instance1Created = hoursAgo(72);
        LocalDateTime instanceCreated = hoursAgo(1);
        instanceCreatedAt.set(instanceCreated);
        ConsultationInstance instance1 = earlierInstance(381L, instance1Created);
        PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope(Tooth.T16), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(72));
        PrestationStepInstance step70 = step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.FINISHED, hoursAgo(72));
        stepRow(step70, instance1, PrestationStepStatus.FINISHED, instance1Created, true);
        ConflictException conflict = conflict("exception.consultationInstanceCorrectionDomainService.shouldApply.outsideWindow.user");
        // Trampa que el código correcto no activa: el stub no se usa, por eso va lenient().
        lenient().doThrow(conflict).when(consultationInstanceCorrectionDomainService).shouldApply(eq(true), eq(instance1Created), any(LocalDateTime.class), eq(WINDOW));
        when(consultationInstanceCorrectionDomainService.shouldApply(eq(true), eq(instanceCreated), any(LocalDateTime.class), eq(WINDOW))).thenReturn(true);
        PrestationStep newCatalogStep = catalogStepOf(TYPE_4, 2);
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(prestationItemOf(p7).steps(stepItemOf(step70), newStepItem(newCatalogStep.getId(), PrestationStepStatus.IN_PROGRESS)).build()));

        Response<Long> result = useCase.execute(INSTANCE_ID, dto);

        assertThat(result.success()).isTrue();
        ArgumentCaptor<PrestationStepInstance> stepCaptor = ArgumentCaptor.forClass(PrestationStepInstance.class);
        verify(prestationStepInstanceRepository, atLeastOnce()).save(stepCaptor.capture());
        PrestationStepInstance created = realOnly(stepCaptor.getAllValues()).get(0);
        assertThat(created.getPrestationInstance()).isSameAs(p7);
        assertThat(created.getStep()).isSameAs(newCatalogStep);
        verify(consultationInstanceCorrectionDomainService, never()).shouldApply(eq(true), eq(instance1Created), any(LocalDateTime.class), any(Duration.class));
        verify(consultationInstanceCorrectionDomainService, atLeastOnce()).shouldApply(eq(true), eq(instanceCreated), any(LocalDateTime.class), eq(WINDOW));
    }

    /**
     * CASO: La instancia 4 de Marta se guardó hace 60 horas y sigue siendo la última. Un PUT anterior le agregó el
     * step 70, cuya fila de historial de esta consulta nació hace 1 hora. Hoy llega solo el cambio de status del step 70.
     * Regla: D-28 y D-03 — el avance se mide desde el createdAt de la instancia, no desde el de la fila (que en un PUT
     * es la hora del PUT y renovaría la ventana): fuera de ventana es 409.
     * Validación: resolveHistoryAction recibe un HistoryContext con liveRowCreatedAt igual al createdAt de la
     * instancia (hace 60 h) y no al de la fila (hace 1 h); su ConflictException (liveRowOutsideWindow) se propaga;
     * row.applyStatus(any()) y consultationEventService.create(any()) nunca.
     */
    @Test
    void execute_stateRowBornInLaterPut_measuresFromInstanceNotFromRow() {
        LocalDateTime instanceCreated = hoursAgo(60);
        LocalDateTime rowCreated = hoursAgo(1);
        instanceCreatedAt.set(instanceCreated);
        PrestationInstance p7 = prestation(PRESTATION_7, type4, null, null, scope(Tooth.T16), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, rowCreated);
        PrestationStepInstance step70 = step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, rowCreated);
        PrestationStepInstanceHistory row = stepRow(step70, instance, PrestationStepStatus.IN_PROGRESS, rowCreated, true);
        ConflictException conflict = conflict("exception.consultationInstanceCorrectionDomainService.resolveHistoryAction.liveRowOutsideWindow.user");
        when(consultationInstanceCorrectionDomainService.resolveHistoryAction(any(HistoryContext.class), any(LocalDateTime.class), eq(WINDOW)))
                .thenAnswer(inv -> {
                    HistoryContext context = inv.getArgument(0);
                    LocalDateTime now = inv.getArgument(1);
                    Duration window = inv.getArgument(2);
                    if (context.liveRowCreatedAt() != null && now.isAfter(context.liveRowCreatedAt().plus(window))) {
                        throw conflict;
                    }
                    return defaultHistoryAction(inv);
                });
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION, List.of(),
                List.of(prestationItemOf(p7).steps(new StepUpdateRequestDTO(STEP_70, null, PrestationStepStatus.FINISHED, true)).build()));

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto)).isSameAs(conflict);

        verify(consultationInstanceCorrectionDomainService).resolveHistoryAction(contextCaptor.capture(), any(LocalDateTime.class), eq(WINDOW));
        assertThat(contextCaptor.getValue().liveRowCreatedAt()).isEqualTo(instanceCreated).isNotEqualTo(rowCreated);
        verify(row, never()).applyStatus(any());
        verify(consultationEventService, never()).create(any());
    }

    // ─── Cambio neto, evento y transacción (D-05, D-23, D-26) ───

    /**
     * CASO: El request es igual a lo guardado en todos sus campos (el tratamiento 3 y la prestación 7 viajan sin
     * cambios, con la misma observation).
     * Regla: D-05 — sin ningún cambio neto es 409 y no se escribe el evento.
     * Validación: ConflictException con clave exception.updateConsultationInstanceUseCase.noNetChange.user;
     * consultationEventService.create(any()) nunca.
     */
    @Test
    void execute_noNetChange_throwsConflictWithoutEvent() {
        TreatmentInstance t3 = treatment(TREATMENT_3, scope(Tooth.T16), catalogTreatment, TreatmentConditionType.IN_PROGRESS, hoursAgo(2));
        PrestationInstance p7 = prestation(PRESTATION_7, type4, t3, null, Scope.empty(), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(2));
        step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(2));
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION,
                List.of(treatmentItemOf(t3).build()), List.of(prestationItemOf(p7).build()));

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto))
                .isInstanceOf(ConflictException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getUserMessageKey()).isEqualTo("exception.updateConsultationInstanceUseCase.noNetChange.user"));

        verify(consultationEventService, never()).create(any());
    }

    /**
     * CASO: El front manda treatmentCondition FINISHED para el tratamiento 3 (guardado IN_PROGRESS, con una
     * prestación viva) y todo lo demás igual.
     * Regla: D-05 y D-09 — el derivado que se ignora no cuenta como cambio: no hay cambio neto.
     * Validación: ConflictException con clave exception.updateConsultationInstanceUseCase.noNetChange.user;
     * consultationEventService.create(any()) nunca.
     */
    @Test
    void execute_onlyIgnoredDifferences_throwsConflictWithoutEvent() {
        TreatmentInstance t3 = treatment(TREATMENT_3, scope(Tooth.T16), catalogTreatment, TreatmentConditionType.IN_PROGRESS, hoursAgo(2));
        PrestationInstance p7 = prestation(PRESTATION_7, type4, t3, null, Scope.empty(), PrestationInstanceStatus.IN_PROGRESS, DEFAULT_PRICE, hoursAgo(2));
        step(STEP_70, p7, catalogStepOf(TYPE_4, 1), PrestationStepStatus.IN_PROGRESS, hoursAgo(2));
        ConsultationInstanceUpdateRequestDTO dto = request(STORED_OBSERVATION,
                List.of(treatmentItemOf(t3).condition(TreatmentConditionType.FINISHED).build()), List.of());

        assertThatThrownBy(() -> useCase.execute(INSTANCE_ID, dto))
                .isInstanceOf(ConflictException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getUserMessageKey()).isEqualTo("exception.updateConsultationInstanceUseCase.noNetChange.user"));

        verify(consultationEventService, never()).create(any());
    }

    /**
     * CASO: Una corrección válida con correctionObservation "Error de carga, era el diente 26" y observation "otra".
     * Regla: D-23 y D-29 — se escribe el evento CONSULTATION_INSTANCE_CORRECTED con la observación de la corrección
     * (no la de la instancia) y se responde el id de la instancia.
     * Validación: consultationEventService.create(captor, real): getConsultation() es la consulta de la instancia,
     * getEventType() es CONSULTATION_INSTANCE_CORRECTED y getObservation() es la correctionObservation; respuesta
     * success == true y data == 410 (la 10 del plan).
     */
    @Test
    void execute_success_writesCorrectionEventWithObservationAndResponds() {
        ConsultationInstanceUpdateRequestDTO dto = new ConsultationInstanceUpdateRequestDTO(CORRECTION_OBSERVATION, "otra", List.of(), List.of());

        Response<Long> result = useCase.execute(INSTANCE_ID, dto);

        verify(consultationEventService).create(eventCaptor.capture());
        ConsultationEvent event = eventCaptor.getValue();
        assertThat(event.getConsultation()).isSameAs(consultation);
        assertThat(event.getEventType()).isEqualTo(ConsultationEventType.CONSULTATION_INSTANCE_CORRECTED);
        assertThat(event.getObservation()).isEqualTo(CORRECTION_OBSERVATION);
        assertThat(result.success()).isTrue();
        assertThat(result.data()).isEqualTo(INSTANCE_ID);
    }

    /**
     * CASO: Todo el PUT corre en una sola transacción.
     * Regla: D-26 — @Transactional en execute, sin readOnly, para que cada flush no abra su propia revisión de Envers (ADR-0032).
     * Validación: UpdateConsultationInstanceUseCase.execute(Long, ConsultationInstanceUpdateRequestDTO) tiene la
     * anotación @Transactional y su readOnly es false.
     */
    @Test
    void execute_isDeclaredTransactional() throws NoSuchMethodException {
        Method execute = UpdateConsultationInstanceUseCase.class.getMethod("execute", Long.class, ConsultationInstanceUpdateRequestDTO.class);

        Transactional transactional = execute.getAnnotation(Transactional.class);

        assertThat(transactional).isNotNull();
        assertThat(transactional.readOnly()).isFalse();
    }

    // ─── Helpers de tiempo y datos ───────────────────────────────────────────

    private LocalDateTime hoursAgo(long hours) {
        return LocalDateTime.now().minusHours(hours);
    }

    /** Instancia de consulta anterior a la que se corrige (otro id), con el createdAt indicado: de ahí sale el ancla de nacimiento. */
    private ConsultationInstance earlierInstance(Long id, LocalDateTime createdAt) {
        ConsultationInstance earlier = mock(ConsultationInstance.class);
        lenient().when(earlier.getId()).thenReturn(id);
        lenient().when(earlier.getCreatedAt()).thenReturn(createdAt);
        return earlier;
    }

    private Scope scope(Tooth... teeth) {
        return Scope.build(List.of(teeth), null, null, null, false);
    }

    private ScopeRequestDTO scopeDto(Tooth... teeth) {
        return new ScopeRequestDTO(List.of(teeth), null, null, null, null);
    }

    private ScopeRequestDTO scopeDtoOf(Scope scope) {
        if (scope == null || scope.isEmpty()) {
            return null;
        }
        return new ScopeRequestDTO(scope.getTooth().isEmpty() ? null : scope.getTooth(), scope.getToothFace(), scope.getQuadrant(),
                scope.getMaxillary(), scope.isFullMouth() ? Boolean.TRUE : null);
    }

    /** Misma regla que ScopeDomainService.sameContent: dientes como conjunto, cara, cuadrante, maxilar y boca completa. */
    private boolean sameScopeContent(Scope a, Scope b) {
        if (a == null || b == null) {
            return a == b;
        }
        return new HashSet<>(a.getTooth()).equals(new HashSet<>(b.getTooth()))
                && a.getToothFace() == b.getToothFace()
                && a.getQuadrant() == b.getQuadrant()
                && a.getMaxillary() == b.getMaxillary()
                && a.isFullMouth() == b.isFullMouth();
    }

    /** Misma decisión que resolveHistoryAction del service real (D-28), salvo el 409, que acá devuelve NONE. */
    private HistoryAction defaultHistoryAction(InvocationOnMock inv) {
        HistoryContext context = inv.getArgument(0);
        if (context == null) {
            // Llamada de stubbing con matchers (los argumentos llegan null): no hay nada que decidir.
            return HistoryAction.NONE;
        }
        if (context.bornInThisPut()) {
            return HistoryAction.CREATE_ROW;
        }
        if (context.liveRowCreatedAt() != null) {
            if (context.finalEqualsPreviousLiveRow()) {
                return HistoryAction.DISABLE_ROW;
            }
            return context.liveRowStateEqualsFinal() ? HistoryAction.NONE : HistoryAction.EDIT_ROW;
        }
        if (context.disabledRowCreatedAt() != null) {
            return context.finalEqualsPreviousLiveRow() ? HistoryAction.NONE : HistoryAction.ENABLE_ROW;
        }
        return HistoryAction.NONE;
    }

    /** Orden global de las invocaciones registradas de un mock (el número de secuencia es común a todos los mocks). */
    private List<Integer> sequencesOf(Object mock, String methodName) {
        return Mockito.mockingDetails(mock).getInvocations().stream()
                .filter(call -> call.getMethod().getName().equals(methodName))
                .map(Invocation::getSequenceNumber)
                .toList();
    }

    private <T> List<T> byIds(Map<Long, T> registry, Collection<Long> requestedIds) {
        List<T> result = new ArrayList<>();
        if (requestedIds == null) {
            return result;
        }
        for (Long id : requestedIds) {
            T found = registry.get(id);
            if (found != null && !result.contains(found)) {
                result.add(found);
            }
        }
        return result;
    }

    private <T> List<T> distinct(List<T> values) {
        List<T> result = new ArrayList<>();
        for (T value : values) {
            if (result.stream().noneMatch(known -> known == value)) {
                result.add(value);
            }
        }
        return result;
    }

    /** Las entidades que el use case construyó (reales); las existentes son mocks. */
    private <T> List<T> realOnly(List<T> values) {
        return distinct(values).stream().filter(v -> !Mockito.mockingDetails(v).isMock()).toList();
    }

    private static Collection<Long> idsOf(Long... ids) {
        return argThat((Collection<Long> c) -> c != null && new HashSet<>(c).equals(Set.of(ids)));
    }

    private static Collection<Long> typeIds(Long... ids) {
        return idsOf(ids);
    }

    private ConflictException conflict(String key) {
        return new ConflictException(key, null, key.replace(".user", ".log"), new Object[]{"test"}, LogLevel.ERROR);
    }

    /** Simula el save de JPA: asigna id y createdAt a las entidades reales (no a los mocks). */
    @SuppressWarnings("unchecked")
    private <T> T persisted(T entity) {
        if (!Mockito.mockingDetails(entity).isMock() && ReflectionTestUtils.getField(entity, "id") == null) {
            ReflectionTestUtils.setField(entity, "id", ids.incrementAndGet());
            if (ReflectionTestUtils.getField(entity, "createdAt") == null) {
                ReflectionTestUtils.setField(entity, "createdAt", LocalDateTime.now());
            }
        }
        return entity;
    }

    // ─── Helpers de request ──────────────────────────────────────────────────

    private ConsultationInstanceUpdateRequestDTO request(String observation, List<TreatmentInstanceUpdateRequestDTO> treatments,
                                                         List<PrestationInstanceUpdateRequestDTO> prestations) {
        return new ConsultationInstanceUpdateRequestDTO(CORRECTION_OBSERVATION, observation, treatments, prestations);
    }

    private TreatmentInstanceUpdateRequestDTO newTreatmentItem(String tempId, ScopeRequestDTO scope, Long treatmentId, TreatmentConditionType condition) {
        return new TreatmentInstanceUpdateRequestDTO(null, tempId, scope, treatmentId, condition, true);
    }

    private PrestationInstanceUpdateRequestDTO newPrestationItem(Long typeId, TreatmentInstanceRefDTO parent, ScopeRequestDTO scope,
                                                                TreatmentInstanceRefDTO origin, Long promotionId, StepUpdateRequestDTO... steps) {
        return new PrestationInstanceUpdateRequestDTO(null, typeId, parent, scope, origin, promotionId, null, null, true, List.of(steps));
    }

    private StepUpdateRequestDTO newStepItem(Long stepId, PrestationStepStatus status) {
        return new StepUpdateRequestDTO(null, stepId, status, true);
    }

    private StepUpdateRequestDTO stepItemOf(PrestationStepInstance step) {
        return new StepUpdateRequestDTO(step.getId(), null, step.getStatus(), true);
    }

    private TreatmentInstanceRefDTO ref(Long id) {
        return new TreatmentInstanceRefDTO(id, null);
    }

    private TreatmentInstanceRefDTO ref(String tempId) {
        return new TreatmentInstanceRefDTO(null, tempId);
    }

    /** Ítem de tratamiento existente armado desde lo guardado (sin cambios, condición null); los casos lo modifican. */
    private TItem treatmentItemOf(TreatmentInstance treatment) {
        return new TItem(treatment.getId(), scopeDtoOf(treatment.getScope()), treatment.getTreatment().getId());
    }

    /** Ítem de prestación existente armado desde lo guardado (sin cambios, con todos sus steps vivos); los casos lo modifican. */
    private PItem prestationItemOf(PrestationInstance prestation) {
        PItem item = new PItem();
        item.id = prestation.getId();
        item.typeId = prestation.getType().getId();
        item.parent = prestation.getTreatmentInstance() == null ? null : ref(prestation.getTreatmentInstance().getId());
        item.origin = prestation.getOriginTreatmentInstance() == null ? null : ref(prestation.getOriginTreatmentInstance().getId());
        item.scope = scopeDtoOf(prestation.getScope());
        item.promotionId = prestation.getPromotion() == null ? null : prestation.getPromotion().getId();
        item.discountType = prestation.getDiscountType();
        item.discountValue = prestation.getDiscountValue();
        item.enabled = true;
        for (PrestationStepInstance step : stepsByPrestation.getOrDefault(prestation.getId(), List.of())) {
            item.steps.add(stepItemOf(step));
        }
        return item;
    }

    private static final class TItem {
        private final Long id;
        private ScopeRequestDTO scope;
        private Long treatmentId;
        private TreatmentConditionType condition;
        private boolean enabled = true;

        private TItem(Long id, ScopeRequestDTO scope, Long treatmentId) {
            this.id = id;
            this.scope = scope;
            this.treatmentId = treatmentId;
        }

        TItem scope(ScopeRequestDTO value) {
            this.scope = value;
            return this;
        }

        TItem treatmentId(Long value) {
            this.treatmentId = value;
            return this;
        }

        TItem condition(TreatmentConditionType value) {
            this.condition = value;
            return this;
        }

        TItem enabled(boolean value) {
            this.enabled = value;
            return this;
        }

        TreatmentInstanceUpdateRequestDTO build() {
            return new TreatmentInstanceUpdateRequestDTO(id, null, scope, treatmentId, condition, enabled);
        }
    }

    private static final class PItem {
        private Long id;
        private Long typeId;
        private TreatmentInstanceRefDTO parent;
        private ScopeRequestDTO scope;
        private TreatmentInstanceRefDTO origin;
        private Long promotionId;
        private DiscountType discountType;
        private BigDecimal discountValue;
        private boolean enabled = true;
        private final List<StepUpdateRequestDTO> steps = new ArrayList<>();

        PItem typeId(Long value) {
            this.typeId = value;
            return this;
        }

        PItem parent(TreatmentInstanceRefDTO value) {
            this.parent = value;
            return this;
        }

        PItem origin(TreatmentInstanceRefDTO value) {
            this.origin = value;
            return this;
        }

        PItem scope(ScopeRequestDTO value) {
            this.scope = value;
            return this;
        }

        PItem promotionId(Long value) {
            this.promotionId = value;
            return this;
        }

        PItem enabled(boolean value) {
            this.enabled = value;
            return this;
        }

        PItem steps(StepUpdateRequestDTO... value) {
            this.steps.clear();
            this.steps.addAll(List.of(value));
            return this;
        }

        PrestationInstanceUpdateRequestDTO build() {
            return new PrestationInstanceUpdateRequestDTO(id, typeId, parent, scope, origin, promotionId, discountType, discountValue, enabled, List.copyOf(steps));
        }
    }

    // ─── Helpers de colaboradores (mocks con estado) ─────────────────────────

    private Treatment catalogTreatment(Long id, String label, Set<DentistSpecialty> specialties) {
        Treatment catalog = mock(Treatment.class);
        lenient().when(catalog.getId()).thenReturn(id);
        lenient().when(catalog.getLabel()).thenReturn(label);
        lenient().when(catalog.getDentistSpecialties()).thenReturn(specialties);
        treatmentCatalog.put(id, catalog);
        return catalog;
    }

    /** Tipo de prestación del catálogo con dos steps de catálogo (ids tipo*10+1 y tipo*10+2, posiciones 1 y 2, no requeridos). */
    private PrestationType type(Long id, boolean requiresOrigin, PrestationScopeType... allowedScopes) {
        PrestationType type = mock(PrestationType.class);
        lenient().when(type.getId()).thenReturn(id);
        lenient().when(type.getLabel()).thenReturn("Tipo " + id);
        lenient().when(type.getDentistSpecialties()).thenReturn(Set.of());
        lenient().when(type.isRequiresOriginTreatment()).thenReturn(requiresOrigin);
        lenient().when(type.getAllowedScopes()).thenReturn(Set.of(allowedScopes));
        lenient().when(type.getTreatments()).thenReturn(Set.of());
        typeCatalog.put(id, type);
        List<PrestationStep> steps = List.of(catalogStep(id * 10 + 1, type, 1), catalogStep(id * 10 + 2, type, 2));
        catalogStepsByType.put(id, steps);
        steps.forEach(s -> catalogStepsById.put(s.getId(), s));
        return type;
    }

    private PrestationStep catalogStep(Long id, PrestationType type, int position) {
        PrestationStep step = mock(PrestationStep.class);
        lenient().when(step.getId()).thenReturn(id);
        lenient().when(step.getPrestation()).thenReturn(type);
        lenient().when(step.getPosition()).thenReturn(position);
        lenient().when(step.isRequired()).thenReturn(false);
        return step;
    }

    private PrestationStep catalogStepOf(Long typeId, int position) {
        return catalogStepsByType.get(typeId).get(position - 1);
    }

    private static final class TreatmentState {
        private Scope scope;
        private Treatment catalog;
        private TreatmentConditionType condition;
        private boolean enabled = true;
    }

    /** TreatmentInstance existente: sus métodos de dominio actualizan lo que devuelven los getters. */
    private TreatmentInstance treatment(Long id, Scope scope, Treatment catalog, TreatmentConditionType condition, LocalDateTime createdAt) {
        TreatmentInstance treatment = mock(TreatmentInstance.class);
        TreatmentState state = new TreatmentState();
        state.scope = scope;
        state.catalog = catalog;
        state.condition = condition;
        lenient().when(treatment.getId()).thenReturn(id);
        lenient().when(treatment.getPatient()).thenReturn(patient);
        lenient().when(treatment.getCreatedAt()).thenReturn(createdAt);
        lenient().when(treatment.getEnabled()).thenAnswer(inv -> state.enabled);
        lenient().when(treatment.getScope()).thenAnswer(inv -> state.scope);
        lenient().when(treatment.getTreatment()).thenAnswer(inv -> state.catalog);
        lenient().when(treatment.getTreatmentCondition()).thenAnswer(inv -> state.condition);
        lenient().doAnswer(inv -> {
            state.scope = inv.getArgument(0);
            return null;
        }).when(treatment).changeScope(any());
        lenient().doAnswer(inv -> {
            state.catalog = inv.getArgument(0);
            return null;
        }).when(treatment).changeTreatment(any());
        lenient().doAnswer(inv -> {
            state.condition = inv.getArgument(0);
            return null;
        }).when(treatment).applyCondition(any());
        lenient().doAnswer(inv -> {
            state.enabled = false;
            return null;
        }).when(treatment).disable(any());
        treatments.put(id, treatment);
        return treatment;
    }

    private static final class PrestationState {
        private TreatmentInstance parent;
        private TreatmentInstance origin;
        private Scope scope;
        private PrestationInstanceStatus status;
        private Promotion promotion;
        private BigDecimal promotionAmount;
        private DiscountType discountType;
        private BigDecimal discountValue;
        private BigDecimal finalAmount;
        private boolean enabled = true;
    }

    /** PrestationInstance existente: sus métodos de dominio actualizan lo que devuelven los getters. */
    private PrestationInstance prestation(Long id, PrestationType type, TreatmentInstance parent, TreatmentInstance origin, Scope scope,
                                          PrestationInstanceStatus status, BigDecimal price, LocalDateTime createdAt) {
        PrestationInstance prestation = mock(PrestationInstance.class);
        PrestationState state = new PrestationState();
        state.parent = parent;
        state.origin = origin;
        state.scope = scope;
        state.status = status;
        state.finalAmount = price;
        lenient().when(prestation.getId()).thenReturn(id);
        lenient().when(prestation.getPatient()).thenReturn(patient);
        lenient().when(prestation.getType()).thenReturn(type);
        lenient().when(prestation.getPrice()).thenReturn(price);
        lenient().when(prestation.getCreatedAt()).thenReturn(createdAt);
        lenient().when(prestation.getEnabled()).thenAnswer(inv -> state.enabled);
        lenient().when(prestation.getTreatmentInstance()).thenAnswer(inv -> state.parent);
        lenient().when(prestation.getOriginTreatmentInstance()).thenAnswer(inv -> state.origin);
        lenient().when(prestation.getScope()).thenAnswer(inv -> state.scope);
        lenient().when(prestation.getStatus()).thenAnswer(inv -> state.status);
        lenient().when(prestation.getPromotion()).thenAnswer(inv -> state.promotion);
        lenient().when(prestation.getPromotionAmount()).thenAnswer(inv -> state.promotionAmount);
        lenient().when(prestation.getDiscountType()).thenAnswer(inv -> state.discountType);
        lenient().when(prestation.getDiscountValue()).thenAnswer(inv -> state.discountValue);
        lenient().when(prestation.getFinalAmount()).thenAnswer(inv -> state.finalAmount);
        lenient().doAnswer(inv -> {
            state.scope = inv.getArgument(0);
            return null;
        }).when(prestation).changeScope(any());
        lenient().doAnswer(inv -> {
            state.parent = inv.getArgument(0);
            return null;
        }).when(prestation).changeTreatmentInstance(any());
        lenient().doAnswer(inv -> {
            state.origin = inv.getArgument(0);
            return null;
        }).when(prestation).changeOriginTreatmentInstance(any());
        lenient().doAnswer(inv -> {
            state.promotion = inv.getArgument(0);
            state.promotionAmount = inv.getArgument(1);
            state.discountType = inv.getArgument(2);
            state.discountValue = inv.getArgument(3);
            return null;
        }).when(prestation).changeMoney(any(), any(), any(), any());
        lenient().doAnswer(inv -> {
            state.status = inv.getArgument(0);
            return null;
        }).when(prestation).applyStatus(any());
        lenient().doAnswer(inv -> {
            state.enabled = false;
            return null;
        }).when(prestation).disable(any());
        prestations.put(id, prestation);
        return prestation;
    }

    private static final class StepState {
        private PrestationStepStatus status;
        private boolean enabled = true;
    }

    /** PrestationStepInstance existente de la prestación indicada: applyStatus y disable actualizan los getters. */
    private PrestationStepInstance step(Long id, PrestationInstance prestation, PrestationStep catalogStep, PrestationStepStatus status, LocalDateTime createdAt) {
        PrestationStepInstance step = mock(PrestationStepInstance.class);
        StepState state = new StepState();
        state.status = status;
        lenient().when(step.getId()).thenReturn(id);
        lenient().when(step.getPrestationInstance()).thenReturn(prestation);
        lenient().when(step.getStep()).thenReturn(catalogStep);
        lenient().when(step.getCreatedAt()).thenReturn(createdAt);
        lenient().when(step.getEnabled()).thenAnswer(inv -> state.enabled);
        lenient().when(step.getStatus()).thenAnswer(inv -> state.status);
        lenient().doAnswer(inv -> {
            state.status = inv.getArgument(0);
            return null;
        }).when(step).applyStatus(any());
        lenient().doAnswer(inv -> {
            state.enabled = false;
            return null;
        }).when(step).disable(any());
        stepsByPrestation.computeIfAbsent(prestation.getId(), k -> new ArrayList<>()).add(step);
        return step;
    }

    private static final class RowState {
        private boolean enabled;
        private PrestationStepStatus stepStatus;
        private TreatmentConditionType condition;
    }

    /** Fila de historial de un step (existente) de la consulta indicada; disable y enable quedan registrados en disabledRowIds. */
    private PrestationStepInstanceHistory stepRow(PrestationStepInstance step, ConsultationInstance consultationInstance,
                                                  PrestationStepStatus status, LocalDateTime createdAt, boolean enabled) {
        PrestationStepInstanceHistory row = mock(PrestationStepInstanceHistory.class);
        RowState state = new RowState();
        state.enabled = enabled;
        state.stepStatus = status;
        Long rowId = rowIds.incrementAndGet();
        lenient().when(row.getId()).thenReturn(rowId);
        lenient().when(row.getPrestationStepInstance()).thenReturn(step);
        lenient().when(row.getConsultationInstance()).thenReturn(consultationInstance);
        lenient().when(row.getCreatedAt()).thenReturn(createdAt);
        lenient().when(row.getEnabled()).thenAnswer(inv -> state.enabled);
        lenient().when(row.getStatus()).thenAnswer(inv -> state.stepStatus);
        lenient().doAnswer(inv -> {
            state.stepStatus = inv.getArgument(0);
            return null;
        }).when(row).applyStatus(any());
        lenient().doAnswer(inv -> {
            state.enabled = false;
            disabledRowIds.add(rowId);
            return null;
        }).when(row).disable(any());
        lenient().doAnswer(inv -> {
            state.enabled = true;
            return null;
        }).when(row).enable(any());
        stepRows.add(row);
        return row;
    }

    /** Fila de historial de un tratamiento (existente) de la consulta indicada. */
    private TreatmentInstanceHistory treatmentRow(TreatmentInstance treatment, ConsultationInstance consultationInstance,
                                                  TreatmentConditionType condition, LocalDateTime createdAt, boolean enabled) {
        TreatmentInstanceHistory row = mock(TreatmentInstanceHistory.class);
        RowState state = new RowState();
        state.enabled = enabled;
        state.condition = condition;
        Long rowId = rowIds.incrementAndGet();
        lenient().when(row.getId()).thenReturn(rowId);
        lenient().when(row.getTreatmentInstance()).thenReturn(treatment);
        lenient().when(row.getConsultationInstance()).thenReturn(consultationInstance);
        lenient().when(row.getCreatedAt()).thenReturn(createdAt);
        lenient().when(row.getEnabled()).thenAnswer(inv -> state.enabled);
        lenient().when(row.getTreatmentCondition()).thenAnswer(inv -> state.condition);
        lenient().doAnswer(inv -> {
            state.condition = inv.getArgument(0);
            return null;
        }).when(row).applyCondition(any());
        lenient().doAnswer(inv -> {
            state.enabled = false;
            disabledRowIds.add(rowId);
            return null;
        }).when(row).disable(any());
        lenient().doAnswer(inv -> {
            state.enabled = true;
            return null;
        }).when(row).enable(any());
        treatmentRows.add(row);
        return row;
    }
}
