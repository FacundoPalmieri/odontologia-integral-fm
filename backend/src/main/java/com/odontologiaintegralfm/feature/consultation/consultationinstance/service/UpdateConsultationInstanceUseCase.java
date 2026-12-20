package com.odontologiaintegralfm.feature.consultation.consultationinstance.service;

import com.odontologiaintegralfm.configuration.securityconfig.core.AuthenticatedUserService;
import com.odontologiaintegralfm.feature.consultation.consultation.enums.ConsultationEventType;
import com.odontologiaintegralfm.feature.consultation.consultation.enums.ConsultationStatusType;
import com.odontologiaintegralfm.feature.consultation.consultation.model.Consultation;
import com.odontologiaintegralfm.feature.consultation.consultation.model.ConsultationEvent;
import com.odontologiaintegralfm.feature.consultation.consultation.repository.IConsultationRepository;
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
import com.odontologiaintegralfm.feature.consultation.scope.mapper.ScopeMapper;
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
import com.odontologiaintegralfm.feature.dentist.service.DentistSpecialtyDomainService;
import com.odontologiaintegralfm.feature.patient.model.Patient;
import com.odontologiaintegralfm.feature.user.model.UserSec;
import com.odontologiaintegralfm.infrastructure.logging.annotations.LogAction;
import com.odontologiaintegralfm.infrastructure.systemparameter.enums.SystemParameterKey;
import com.odontologiaintegralfm.infrastructure.systemparameter.service.interfaces.ISystemParameterService;
import com.odontologiaintegralfm.shared.dto.Response;
import com.odontologiaintegralfm.shared.enums.LogLevel;
import com.odontologiaintegralfm.shared.enums.LogType;
import com.odontologiaintegralfm.shared.exception.BadRequestException;
import com.odontologiaintegralfm.shared.exception.ConflictException;
import com.odontologiaintegralfm.shared.exception.NotFoundException;
import com.odontologiaintegralfm.shared.model.AuditableJPA;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Update (PUT) de {@link ConsultationInstance} (REQ-021): corrige dentro de la ventana de tiempo la última instancia de
 * un paciente en una sola transacción. Lee por lote todo lo que el request nombra, saca una foto de cada nodo
 * existente, compara el payload contra la foto (lo igual se ignora, lo distinto dentro de su ventana se aplica y lo
 * distinto fuera de ventana es 409), recalcula los estados, ajusta el historial, repite las reglas del create sobre los
 * nodos tocados y recién ahí escribe el {@link ConsultationEvent} (ADR-0033). Las reglas que deciden viven en los
 * domain services; el detalle de cada paso está en el § 12 del design.
 */
@Service
public class UpdateConsultationInstanceUseCase {

    private static final String CLASS_NAME = "updateConsultationInstanceUseCase";

    private final AuthenticatedUserService authenticatedUserService;
    private final ConsultationInstanceQueryService consultationInstanceQueryService;
    private final IConsultationInstanceRepository consultationInstanceRepository;
    private final IConsultationRepository consultationRepository;
    private final ConsultationInstanceDomainService consultationInstanceDomainService;
    private final ConsultationInstanceCorrectionDomainService consultationInstanceCorrectionDomainService;
    private final ConsultationEventService consultationEventService;
    private final TreatmentInstanceQueryService treatmentInstanceQueryService;
    private final ITreatmentInstanceRepository treatmentInstanceRepository;
    private final ITreatmentInstanceHistoryRepository treatmentInstanceHistoryRepository;
    private final TreatmentInstanceDomainService treatmentInstanceDomainService;
    private final PrestationInstanceQueryService prestationInstanceQueryService;
    private final IPrestationInstanceRepository prestationInstanceRepository;
    private final PrestationInstanceDomainService prestationInstanceDomainService;
    private final IPrestationStepInstanceRepository prestationStepInstanceRepository;
    private final PrestationStepInstanceQueryService prestationStepInstanceQueryService;
    private final IPrestationStepInstanceHistoryRepository prestationStepInstanceHistoryRepository;
    private final TreatmentService treatmentService;
    private final PrestationTypeService prestationTypeService;
    private final PrestationStepService prestationStepService;
    private final IPrestationStepRepository prestationStepRepository;
    private final PromotionQueryService promotionQueryService;
    private final PromotionDomainService promotionDomainService;
    private final PrestationTypePriceService prestationTypePriceService;
    private final ISystemParameterService systemParameterService;
    private final IPaymentDetailRepository paymentDetailRepository;
    private final ScopeDomainService scopeDomainService;
    private final ScopeMapper scopeMapper;
    private final DentistSpecialtyDomainService dentistSpecialtyDomainService;
    private final MessageSource messageSource;

    public UpdateConsultationInstanceUseCase(AuthenticatedUserService authenticatedUserService,
                                             ConsultationInstanceQueryService consultationInstanceQueryService,
                                             IConsultationInstanceRepository consultationInstanceRepository,
                                             IConsultationRepository consultationRepository,
                                             ConsultationInstanceDomainService consultationInstanceDomainService,
                                             ConsultationInstanceCorrectionDomainService consultationInstanceCorrectionDomainService,
                                             ConsultationEventService consultationEventService,
                                             TreatmentInstanceQueryService treatmentInstanceQueryService,
                                             ITreatmentInstanceRepository treatmentInstanceRepository,
                                             ITreatmentInstanceHistoryRepository treatmentInstanceHistoryRepository,
                                             TreatmentInstanceDomainService treatmentInstanceDomainService,
                                             PrestationInstanceQueryService prestationInstanceQueryService,
                                             IPrestationInstanceRepository prestationInstanceRepository,
                                             PrestationInstanceDomainService prestationInstanceDomainService,
                                             IPrestationStepInstanceRepository prestationStepInstanceRepository,
                                             PrestationStepInstanceQueryService prestationStepInstanceQueryService,
                                             IPrestationStepInstanceHistoryRepository prestationStepInstanceHistoryRepository,
                                             TreatmentService treatmentService,
                                             PrestationTypeService prestationTypeService,
                                             PrestationStepService prestationStepService,
                                             IPrestationStepRepository prestationStepRepository,
                                             PromotionQueryService promotionQueryService,
                                             PromotionDomainService promotionDomainService,
                                             PrestationTypePriceService prestationTypePriceService,
                                             ISystemParameterService systemParameterService,
                                             IPaymentDetailRepository paymentDetailRepository,
                                             ScopeDomainService scopeDomainService,
                                             ScopeMapper scopeMapper,
                                             DentistSpecialtyDomainService dentistSpecialtyDomainService,
                                             MessageSource messageSource) {
        this.authenticatedUserService = authenticatedUserService;
        this.consultationInstanceQueryService = consultationInstanceQueryService;
        this.consultationInstanceRepository = consultationInstanceRepository;
        this.consultationRepository = consultationRepository;
        this.consultationInstanceDomainService = consultationInstanceDomainService;
        this.consultationInstanceCorrectionDomainService = consultationInstanceCorrectionDomainService;
        this.consultationEventService = consultationEventService;
        this.treatmentInstanceQueryService = treatmentInstanceQueryService;
        this.treatmentInstanceRepository = treatmentInstanceRepository;
        this.treatmentInstanceHistoryRepository = treatmentInstanceHistoryRepository;
        this.treatmentInstanceDomainService = treatmentInstanceDomainService;
        this.prestationInstanceQueryService = prestationInstanceQueryService;
        this.prestationInstanceRepository = prestationInstanceRepository;
        this.prestationInstanceDomainService = prestationInstanceDomainService;
        this.prestationStepInstanceRepository = prestationStepInstanceRepository;
        this.prestationStepInstanceQueryService = prestationStepInstanceQueryService;
        this.prestationStepInstanceHistoryRepository = prestationStepInstanceHistoryRepository;
        this.treatmentService = treatmentService;
        this.prestationTypeService = prestationTypeService;
        this.prestationStepService = prestationStepService;
        this.prestationStepRepository = prestationStepRepository;
        this.promotionQueryService = promotionQueryService;
        this.promotionDomainService = promotionDomainService;
        this.prestationTypePriceService = prestationTypePriceService;
        this.systemParameterService = systemParameterService;
        this.paymentDetailRepository = paymentDetailRepository;
        this.scopeDomainService = scopeDomainService;
        this.scopeMapper = scopeMapper;
        this.dentistSpecialtyDomainService = dentistSpecialtyDomainService;
        this.messageSource = messageSource;
    }

    @LogAction(
            value = "updateConsultationInstanceUseCase.logAction.update.ok",
            args = {"#result.data"},
            type = LogType.SYSTEM,
            level = LogLevel.INFO
    )
    @Transactional
    public Response<Long> execute(Long consultationInstanceId, ConsultationInstanceUpdateRequestDTO dto) {
        Flow flow = new Flow(dto);

        // --- 1. Validar la forma (ya hecha por @Valid), el acceso y la última instancia ---
        flow.instance = consultationInstanceQueryService.findByIdForUpdate(consultationInstanceId);
        flow.consultation = flow.instance.getConsultation();
        flow.user = authenticatedUserService.getAuthenticatedUser();
        validateAccess(flow);
        flow.patient = flow.consultation.getPatient();
        flow.patientId = flow.patient.getId();
        flow.dentist = flow.consultation.getDentist();
        ConsultationInstance latest = consultationInstanceRepository
                .findFirstByConsultationPatientIdOrderByCreatedAtDescIdDesc(flow.patientId)
                .orElse(flow.instance);
        consultationInstanceCorrectionDomainService.validateIsLatest(flow.instance, latest);
        boolean attentionInProgress = consultationRepository.existsByPatientIdAndStatusAndIdGreaterThan(
                flow.patientId, ConsultationStatusType.IN_CONSULTATION, flow.consultation.getId());
        consultationInstanceCorrectionDomainService.validateNoAttentionInProgress(attentionInProgress);

        // --- 2. Cargar la ventana y lo que el request referencia ---
        loadWindow(flow);
        loadTreatmentsAndPrestations(flow);
        loadCatalogs(flow);
        loadPaymentsAndHistory(flow);
        takeSnapshots(flow);

        // --- 3. Validar el request contra lo persistido ---
        validateAgainstPersisted(flow);

        // --- 4. Validar y crear lo que nace ---
        createNewTreatments(flow);
        createNewPrestations(flow);

        // --- 5. Aplicar los cambios de lo existente ---
        applyExisting(flow);
        prestationInstanceRepository.flush();

        // --- 6. Recalcular estados ---
        recalculatePrestations(flow);
        recalculateTreatments(flow);

        // --- 7. Ajustar el historial ---
        adjustHistory(flow);

        // --- 8. Validar sobre lo persistido (ADR-0033) ---
        prestationInstanceRepository.flush();
        validateSingleNodeRules(flow);
        validateCrossRules(flow);

        // --- 9. Verificar el cambio neto, registrar el evento y responder ---
        if (!hasNetChange(flow)) {
            throw new ConflictException("exception.updateConsultationInstanceUseCase.noNetChange.user", null,
                    "exception.updateConsultationInstanceUseCase.noNetChange.log",
                    new Object[]{flow.instance.getId(), CLASS_NAME, "execute"}, LogLevel.WARN);
        }
        consultationEventService.create(ConsultationEvent.build(flow.consultation,
                ConsultationEventType.CONSULTATION_INSTANCE_CORRECTED, dto.correctionObservation()));

        return new Response<>(
                true,
                messageSource.getMessage("updateConsultationInstanceUseCase.update.ok", null, LocaleContextHolder.getLocale()),
                flow.instance.getId()
        );
    }

    // Paso 1 y 2: acceso, ventana y lecturas por lote

    /** Quien tiene solo el rol DENTIST y no es el odontólogo de la consulta ve la instancia como inexistente (D-01, ADR-0027). */
    private void validateAccess(Flow flow) {
        if (!consultationInstanceDomainService.canCorrect(flow.consultation, flow.user)) {
            throw new NotFoundException("exception.getConsultationInstanceUseCase.notFound.user", null,
                    "exception.updateConsultationInstanceUseCase.instanceNotOwned.log",
                    new Object[]{flow.instance.getId(), flow.user.getId(), CLASS_NAME, "validateAccess"}, LogLevel.WARN);
        }
    }

    /** 2.1: la ventana sale del parámetro del sistema y {@code now} se fija una sola vez para todo el flujo (D-03). */
    private void loadWindow(Flow flow) {
        String hours = systemParameterService.getByKey(SystemParameterKey.CONSULTATION_INSTANCE_CORRECTIONS);
        flow.window = Duration.ofHours(Integer.parseInt(hours.trim()));
        flow.now = LocalDateTime.now();
    }

    /** 2.2, 2.3 y 2.6: tratamientos, prestaciones, steps vivos y prestaciones vivas de los tratamientos tocados (D-40, T-02). */
    private void loadTreatmentsAndPrestations(Flow flow) {
        Set<Long> requestedTreatmentIds = new LinkedHashSet<>();
        flow.treatmentItems.stream().map(TreatmentInstanceUpdateRequestDTO::id).filter(Objects::nonNull).forEach(requestedTreatmentIds::add);
        for (PrestationInstanceUpdateRequestDTO item : flow.prestationItems) {
            addRefId(requestedTreatmentIds, item.treatmentInstanceRef());
            addRefId(requestedTreatmentIds, item.originTreatmentInstanceRef());
        }
        if (!requestedTreatmentIds.isEmpty()) {
            for (TreatmentInstance treatment : treatmentInstanceQueryService.findAllByIdsAndPatientId(requestedTreatmentIds, flow.patientId)) {
                flow.treatmentsById.put(treatment.getId(), treatment);
            }
        }

        Set<Long> prestationIds = flow.prestationItems.stream().map(PrestationInstanceUpdateRequestDTO::id).filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (!prestationIds.isEmpty()) {
            List<PrestationInstance> prestations = prestationInstanceQueryService.findAllByIdsAndPatientId(prestationIds, flow.patientId);
            for (PrestationInstance prestation : prestations) {
                flow.prestationsById.put(prestation.getId(), prestation);
            }
            for (PrestationStepInstance step : prestationStepInstanceRepository.findByPrestationInstanceIn(new ArrayList<>(prestations))) {
                flow.liveStepsByPrestationId.computeIfAbsent(step.getPrestationInstance().getId(), key -> new ArrayList<>()).add(step);
            }
            for (PrestationInstanceUpdateRequestDTO item : flow.prestationItems) {
                if (item.id() != null) {
                    validateStepIdsBelongToPrestation(item, flow.liveStepsByPrestationId.getOrDefault(item.id(), List.of()));
                }
            }
        }

        // Tratamientos tocados: los que viajan, el padre anterior de cada prestación que viaja y el padre nuevo referenciado por id.
        for (TreatmentInstanceUpdateRequestDTO item : flow.treatmentItems) {
            if (item.id() != null) {
                flow.touchedTreatmentIds.add(item.id());
            }
        }
        for (PrestationInstanceUpdateRequestDTO item : flow.prestationItems) {
            if (item.id() != null) {
                TreatmentInstance oldParent = flow.prestationsById.get(item.id()).getTreatmentInstance();
                if (oldParent != null) {
                    flow.touchedTreatmentIds.add(oldParent.getId());
                    flow.treatmentsById.putIfAbsent(oldParent.getId(), oldParent);
                }
            }
            if (item.treatmentInstanceRef() != null && item.treatmentInstanceRef().id() != null) {
                flow.touchedTreatmentIds.add(item.treatmentInstanceRef().id());
            }
        }
        if (!flow.touchedTreatmentIds.isEmpty()) {
            for (PrestationInstance prestation : prestationInstanceRepository.findByTreatmentInstanceIdIn(flow.touchedTreatmentIds)) {
                flow.livePrestationsBeforeByTreatmentId
                        .computeIfAbsent(prestation.getTreatmentInstance().getId(), key -> new ArrayList<>()).add(prestation);
            }
        }
    }

    /** Un step con id que no es de los steps vivos de su prestación se ve como inexistente (404, D-40, ADR-0027). */
    private void validateStepIdsBelongToPrestation(PrestationInstanceUpdateRequestDTO item, List<PrestationStepInstance> liveSteps) {
        Set<Long> liveIds = liveSteps.stream().map(PrestationStepInstance::getId).collect(Collectors.toSet());
        for (StepUpdateRequestDTO step : item.steps()) {
            if (step.id() != null && !liveIds.contains(step.id())) {
                throw new NotFoundException("exception.prestationStepInstanceQueryService.notFoundForPrestation.user", null,
                        "exception.prestationStepInstanceQueryService.notFoundForPrestation.log",
                        new Object[]{step.id(), item.id(), CLASS_NAME, "validateStepIdsBelongToPrestation"}, LogLevel.WARN);
            }
        }
    }

    /** 2.4: catálogos por lote (tratamientos, tipos, promociones, steps) y steps del catálogo de cada tipo (D-40, T-02). */
    private void loadCatalogs(Flow flow) {
        Set<Long> treatmentCatalogIds = new LinkedHashSet<>();
        flow.treatmentItems.stream().map(TreatmentInstanceUpdateRequestDTO::treatmentId).filter(Objects::nonNull).forEach(treatmentCatalogIds::add);
        for (TreatmentInstance treatment : flow.treatmentsById.values()) {
            if (treatment.getTreatment() != null) {
                treatmentCatalogIds.add(treatment.getTreatment().getId());
            }
        }
        if (!treatmentCatalogIds.isEmpty()) {
            for (Treatment treatment : treatmentService.findAllByIds(treatmentCatalogIds)) {
                flow.treatmentCatalogById.put(treatment.getId(), treatment);
            }
        }

        Set<Long> typeIds = new LinkedHashSet<>();
        flow.prestationItems.stream().map(PrestationInstanceUpdateRequestDTO::prestationTypeId).filter(Objects::nonNull).forEach(typeIds::add);
        flow.prestationsById.values().forEach(prestation -> typeIds.add(prestation.getType().getId()));
        flow.livePrestationsBeforeByTreatmentId.values().forEach(list -> list.forEach(prestation -> typeIds.add(prestation.getType().getId())));
        if (!typeIds.isEmpty()) {
            for (PrestationType type : prestationTypeService.findAllByIds(typeIds)) {
                flow.typesById.put(type.getId(), type);
            }
        }

        Set<Long> promotionIds = flow.prestationItems.stream().map(PrestationInstanceUpdateRequestDTO::promotionId).filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (!promotionIds.isEmpty()) {
            for (Promotion promotion : promotionQueryService.findAllByIds(promotionIds)) {
                flow.promotionsById.put(promotion.getId(), promotion);
            }
        }

        Set<Long> catalogStepIds = new LinkedHashSet<>();
        for (PrestationInstanceUpdateRequestDTO item : flow.prestationItems) {
            item.steps().stream().map(StepUpdateRequestDTO::stepId).filter(Objects::nonNull).forEach(catalogStepIds::add);
        }
        if (!catalogStepIds.isEmpty()) {
            for (PrestationStep step : prestationStepService.findAllByIds(catalogStepIds)) {
                flow.catalogStepsById.put(step.getId(), step);
            }
        }

        Set<Long> typeIdsWithSteps = new LinkedHashSet<>();
        flow.prestationsById.values().forEach(prestation -> typeIdsWithSteps.add(prestation.getType().getId()));
        flow.prestationItems.stream().filter(item -> item.id() == null).map(PrestationInstanceUpdateRequestDTO::prestationTypeId)
                .filter(Objects::nonNull).forEach(typeIdsWithSteps::add);
        if (!typeIdsWithSteps.isEmpty()) {
            for (PrestationStep step : prestationStepRepository.findByPrestationIdInFetchStep(typeIdsWithSteps)) {
                flow.catalogStepsByTypeId.computeIfAbsent(step.getPrestation().getId(), key -> new ArrayList<>()).add(step);
            }
        }
    }

    /** 2.5 y 2.7: pagos de las prestaciones que viajan y filas de historial de los steps y tratamientos que viajan (D-13, D-28). */
    private void loadPaymentsAndHistory(Flow flow) {
        if (!flow.prestationsById.isEmpty()) {
            flow.prestationIdsWithPayment.addAll(paymentDetailRepository.findPrestationInstanceIdsWithPayment(flow.prestationsById.keySet()));
        }

        Set<Long> stepIds = flow.liveStepsByPrestationId.values().stream().flatMap(List::stream).map(PrestationStepInstance::getId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (!stepIds.isEmpty()) {
            for (PrestationStepInstanceHistory row : prestationStepInstanceHistoryRepository.findByPrestationStepInstanceIdIn(stepIds)) {
                flow.stepLiveRows.computeIfAbsent(row.getPrestationStepInstance().getId(), key -> new ArrayList<>()).add(row);
            }
            for (PrestationStepInstanceHistory row : prestationStepInstanceHistoryRepository
                    .findDisabledByConsultationInstanceIdAndPrestationStepInstanceIdIn(flow.instance.getId(), stepIds)) {
                flow.stepDisabledRows.computeIfAbsent(row.getPrestationStepInstance().getId(), key -> new ArrayList<>()).add(row);
            }
        }
        Set<Long> treatmentIds = new LinkedHashSet<>(flow.treatmentsById.keySet());
        if (!treatmentIds.isEmpty()) {
            for (TreatmentInstanceHistory row : treatmentInstanceHistoryRepository.findByTreatmentInstanceIdIn(treatmentIds)) {
                flow.treatmentLiveRows.computeIfAbsent(row.getTreatmentInstance().getId(), key -> new ArrayList<>()).add(row);
            }
            for (TreatmentInstanceHistory row : treatmentInstanceHistoryRepository
                    .findDisabledByConsultationInstanceIdAndTreatmentInstanceIdIn(flow.instance.getId(), treatmentIds)) {
                flow.treatmentDisabledRows.computeIfAbsent(row.getTreatmentInstance().getId(), key -> new ArrayList<>()).add(row);
            }
        }
    }

    /** 2.8: la foto de cada nodo existente con sus campos no derivados; alimenta la comparación y el cambio neto (T-01). */
    private void takeSnapshots(Flow flow) {
        flow.observationBefore = flow.instance.getObservation();
        flow.treatmentsById.forEach((id, treatment) -> flow.treatmentSnapshots.put(id, NodeSnapshot.of(treatment)));
        flow.prestationsById.forEach((id, prestation) -> flow.prestationSnapshots.put(id, NodeSnapshot.of(prestation)));
        flow.liveStepsByPrestationId.values().forEach(steps -> steps.forEach(step -> flow.stepSnapshots.put(step.getId(), NodeSnapshot.of(step))));
    }

    // Paso 3: validar el request contra lo persistido

    private void validateAgainstPersisted(Flow flow) {
        List<PrestationInstanceUpdateRequestDTO> existingItems = flow.prestationItems.stream().filter(item -> item.id() != null).toList();

        // 3.1 y 3.2
        for (PrestationInstanceUpdateRequestDTO item : existingItems) {
            prestationInstanceDomainService.validateTypeUnchanged(flow.prestationsById.get(item.id()), item.prestationTypeId());
        }
        for (PrestationInstanceUpdateRequestDTO item : existingItems) {
            validateAllLiveStepsPresent(flow.prestationsById.get(item.id()), flow.liveStepsByPrestationId.getOrDefault(item.id(), List.of()), item.steps());
        }

        // 3.3: la ventana se mide contra la instancia a la que pertenece cada dato (D-03). Las altas y la observation,
        // contra la instancia que se corrige; tratamientos, prestaciones y bajas de steps, contra la instancia donde nacieron.
        if (hasNewItems(flow)) {
            consultationInstanceCorrectionDomainService.shouldApply(true, flow.instance.getCreatedAt(), flow.now, flow.window);
        }
        boolean observationChanged = !Objects.equals(flow.dto.observation(), flow.instance.getObservation());
        flow.applyObservation = consultationInstanceCorrectionDomainService.shouldApply(
                observationChanged, flow.instance.getCreatedAt(), flow.now, flow.window);

        for (TreatmentInstanceUpdateRequestDTO item : flow.treatmentItems) {
            if (item.id() == null) {
                continue;
            }
            TreatmentInstance treatment = flow.treatmentsById.get(item.id());
            Scope newScope = scopeMapper.toScope(item.scope());
            boolean scopeChanged = !scopeDomainService.sameContent(treatment.getScope(), newScope);
            boolean typeChanged = !Objects.equals(item.treatmentId(), treatment.getTreatment().getId());
            boolean disable = Boolean.FALSE.equals(item.enabled());
            boolean apply = consultationInstanceCorrectionDomainService.shouldApply(
                    scopeChanged || typeChanged || disable, treatmentBirthAnchor(flow, item.id()), flow.now, flow.window);
            flow.treatmentChanges.put(item.id(), apply
                    ? new TreatmentChange(newScope, scopeChanged, typeChanged, disable)
                    : new TreatmentChange(newScope, false, false, false));
        }

        for (PrestationInstanceUpdateRequestDTO item : existingItems) {
            PrestationInstance prestation = flow.prestationsById.get(item.id());
            Scope newScope = scopeMapper.toScope(item.scope());
            boolean scopeChanged = !scopeDomainService.sameContent(prestation.getScope(), newScope);
            boolean parentChanged = !sameRef(item.treatmentInstanceRef(), prestation.getTreatmentInstance());
            boolean originChanged = !sameRef(item.originTreatmentInstanceRef(), prestation.getOriginTreatmentInstance());
            boolean moneyChanged = isMoneyChanged(item, prestation);
            boolean disable = Boolean.FALSE.equals(item.enabled());
            boolean apply = consultationInstanceCorrectionDomainService.shouldApply(
                    scopeChanged || parentChanged || originChanged || moneyChanged || disable,
                    prestationBirthAnchor(flow, item.id()), flow.now, flow.window);
            flow.prestationChanges.put(item.id(), apply
                    ? new PrestationChange(newScope, scopeChanged, parentChanged, originChanged, moneyChanged, disable)
                    : new PrestationChange(newScope, false, false, false, false, false));

            for (StepUpdateRequestDTO stepItem : item.steps()) {
                if (stepItem.id() != null && Boolean.FALSE.equals(stepItem.enabled())) {
                    PrestationStepInstance step = findLiveStep(flow, item.id(), stepItem.id());
                    if (consultationInstanceCorrectionDomainService.shouldApply(true, stepBirthAnchor(flow, step.getId()), flow.now, flow.window)) {
                        flow.stepsToDisable.add(step.getId());
                    }
                }
            }
        }

        // 3.4: dinero editable solo sin pagos y promoción vigente al createdAt de la instancia.
        for (PrestationInstanceUpdateRequestDTO item : existingItems) {
            PrestationChange change = flow.prestationChanges.get(item.id());
            if (change.money()) {
                PrestationInstance prestation = flow.prestationsById.get(item.id());
                prestationInstanceDomainService.validateMoneyEditable(prestation, flow.prestationIdsWithPayment.contains(item.id()));
                if (isPromotionChanged(item, prestation) && item.promotionId() != null) {
                    promotionDomainService.validateValidAt(flow.promotionsById.get(item.promotionId()), flow.instance.getCreatedAt());
                }
            }
        }

        // 3.5: la baja de una prestación exige ningún pago; la ventana ya la decidió 3.3.
        for (PrestationInstanceUpdateRequestDTO item : existingItems) {
            if (Boolean.FALSE.equals(item.enabled())) {
                PrestationInstance prestation = flow.prestationsById.get(item.id());
                prestationInstanceDomainService.validateDisableAllowed(prestation, flow.prestationIdsWithPayment.contains(item.id()));
            }
        }
    }

    /** De una prestación que viaja tienen que venir todos sus steps vivos; una baja se declara con enabled = false, nunca por ausencia (D-08). */
    private void validateAllLiveStepsPresent(PrestationInstance prestation, List<PrestationStepInstance> liveSteps, List<StepUpdateRequestDTO> items) {
        Set<Long> sentIds = items.stream().map(StepUpdateRequestDTO::id).filter(Objects::nonNull).collect(Collectors.toSet());
        for (PrestationStepInstance live : liveSteps) {
            if (!sentIds.contains(live.getId())) {
                throw new ConflictException("exception.updateConsultationInstanceUseCase.missingLiveStep.user", null,
                        "exception.updateConsultationInstanceUseCase.missingLiveStep.log",
                        new Object[]{prestation.getId(), live.getId(), CLASS_NAME, "validateAllLiveStepsPresent"}, LogLevel.WARN);
            }
        }
    }

    private PrestationStepInstance findLiveStep(Flow flow, Long prestationId, Long stepId) {
        return flow.liveStepsByPrestationId.getOrDefault(prestationId, List.of()).stream()
                .filter(step -> Objects.equals(step.getId(), stepId)).findFirst().orElseThrow();
    }

    /** El dinero cambia si la promoción o el descuento (tipo o valor, con compareTo) son distintos de lo guardado (D-13). */
    private boolean isMoneyChanged(PrestationInstanceUpdateRequestDTO item, PrestationInstance prestation) {
        boolean sameValue = item.discountValue() == null
                ? prestation.getDiscountValue() == null
                : prestation.getDiscountValue() != null && item.discountValue().compareTo(prestation.getDiscountValue()) == 0;
        return isPromotionChanged(item, prestation) || item.discountType() != prestation.getDiscountType() || !sameValue;
    }

    private boolean isPromotionChanged(PrestationInstanceUpdateRequestDTO item, PrestationInstance prestation) {
        Long storedPromotionId = prestation.getPromotion() == null ? null : prestation.getPromotion().getId();
        return !Objects.equals(item.promotionId(), storedPromotionId);
    }

    /** Hay alguna alta en el request: un tratamiento o una prestación sin {@code id}, o un step sin {@code id} (D-03). */
    private boolean hasNewItems(Flow flow) {
        return flow.treatmentItems.stream().anyMatch(item -> item.id() == null)
                || flow.prestationItems.stream().anyMatch(item -> item.id() == null
                || item.steps().stream().anyMatch(step -> step.id() == null));
    }

    /** Ancla de nacimiento de un tratamiento: la instancia más antigua de sus filas de historial vivas (D-03). */
    private LocalDateTime treatmentBirthAnchor(Flow flow, Long treatmentId) {
        return consultationInstanceCorrectionDomainService.resolveBirthAnchor(
                flow.treatmentLiveRows.getOrDefault(treatmentId, List.of()).stream()
                        .map(row -> row.getConsultationInstance().getCreatedAt()).toList());
    }

    /** Ancla de nacimiento de un step: la instancia más antigua de sus filas de historial vivas (D-03). */
    private LocalDateTime stepBirthAnchor(Flow flow, Long stepId) {
        return consultationInstanceCorrectionDomainService.resolveBirthAnchor(
                flow.stepLiveRows.getOrDefault(stepId, List.of()).stream()
                        .map(row -> row.getConsultationInstance().getCreatedAt()).toList());
    }

    /** Ancla de nacimiento de una prestación, que no tiene historial propio: la instancia más antigua entre las filas de todos sus steps vivos (D-03). */
    private LocalDateTime prestationBirthAnchor(Flow flow, Long prestationId) {
        return consultationInstanceCorrectionDomainService.resolveBirthAnchor(
                flow.liveStepsByPrestationId.getOrDefault(prestationId, List.of()).stream()
                        .flatMap(step -> flow.stepLiveRows.getOrDefault(step.getId(), List.of()).stream())
                        .map(row -> row.getConsultationInstance().getCreatedAt()).toList());
    }

    /** Una referencia por {@code tempId} apunta a un tratamiento que nace en este PUT: nunca es igual a uno guardado. */
    private boolean sameRef(TreatmentInstanceRefDTO ref, TreatmentInstance stored) {
        if (ref == null) {
            return stored == null;
        }
        return ref.tempId() == null && stored != null && Objects.equals(ref.id(), stored.getId());
    }

    //  Paso 4: lo que nace

    /** 4.1: los tratamientos nuevos; referenciado nace REQUIRED provisional y se deriva en 6.2 (D-07). */
    private void createNewTreatments(Flow flow) {
        Set<String> referencedTempIds = flow.prestationItems.stream()
                .filter(item -> Boolean.TRUE.equals(item.enabled()) && item.treatmentInstanceRef() != null && item.treatmentInstanceRef().tempId() != null)
                .map(item -> item.treatmentInstanceRef().tempId())
                .collect(Collectors.toSet());
        for (TreatmentInstanceUpdateRequestDTO item : flow.treatmentItems) {
            if (item.id() != null) {
                continue;
            }
            boolean referenced = item.tempId() != null && referencedTempIds.contains(item.tempId());
            TreatmentConditionType condition = referenced ? TreatmentConditionType.REQUIRED : item.treatmentCondition();
            Treatment treatment = flow.treatmentCatalogById.get(item.treatmentId());
            TreatmentInstance created = treatmentInstanceRepository.save(
                    TreatmentInstance.build(flow.patient, scopeMapper.toScope(item.scope()), treatment, condition));
            flow.newTreatments.add(created);
            flow.newReferencedTreatments.put(created.getId(), referenced);
            if (item.tempId() != null) {
                flow.treatmentsByTempId.put(item.tempId(), created);
            }
        }
    }

    /** 4.2 y 4.3: resuelve las referencias, calcula el precio del día de la instancia y crea las prestaciones nuevas (D-13, D-40). */
    private void createNewPrestations(Flow flow) {
        List<NewPrestationDraft> drafts = new ArrayList<>();
        for (PrestationInstanceUpdateRequestDTO item : flow.prestationItems) {
            if (item.id() == null) {
                drafts.add(new NewPrestationDraft(item, flow.typesById.get(item.prestationTypeId()),
                        resolveRef(flow, item.treatmentInstanceRef()), resolveRef(flow, item.originTreatmentInstanceRef())));
            }
        }
        if (drafts.isEmpty()) {
            return;
        }
        Set<Long> typeIds = drafts.stream().map(draft -> draft.item().prestationTypeId()).collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, BigDecimal> prices = prestationTypePriceService.pricesAtDate(typeIds, flow.instance.getCreatedAt().toLocalDate());

        for (NewPrestationDraft draft : drafts) {
            PrestationInstanceUpdateRequestDTO item = draft.item();
            BigDecimal price = prices.get(item.prestationTypeId());
            Promotion promotion = item.promotionId() == null ? null : flow.promotionsById.get(item.promotionId());
            BigDecimal promotionAmount = null;
            if (promotion != null) {
                promotionDomainService.validateValidAt(promotion, flow.instance.getCreatedAt());
                promotionAmount = promotion.calculateAmount(price);
            }
            PrestationInstance created = prestationInstanceRepository.save(PrestationInstance.build(
                    flow.patient, draft.type(), draft.parent(), draft.origin(), scopeMapper.toScope(item.scope()),
                    PrestationInstanceStatus.IN_PROGRESS, price, promotion, promotionAmount, item.discountType(), item.discountValue()));
            flow.newPrestations.add(created);
            for (StepUpdateRequestDTO stepItem : item.steps()) {
                createStep(flow, created, draft.type().getId(), stepItem);
            }
        }
    }

    /** Crea un step nuevo del catálogo del tipo de la prestación (400 si no es del catálogo) y lo anota (D-10, D-11). */
    private void createStep(Flow flow, PrestationInstance prestation, Long typeId, StepUpdateRequestDTO stepItem) {
        prestationInstanceDomainService.validateStepInCatalog(typeId, stepItem.stepId(),
                flow.catalogStepsByTypeId.getOrDefault(typeId, List.of()));
        PrestationStep catalogStep = flow.catalogStepsById.get(stepItem.stepId());
        PrestationStepInstance created = prestationStepInstanceRepository.save(
                PrestationStepInstance.build(prestation, catalogStep, stepItem.status()));
        flow.createdStepsByPrestationId.computeIfAbsent(prestation.getId(), key -> new ArrayList<>()).add(created);
    }

    /**
     * Resuelve la referencia a un tratamiento: por {@code tempId} entre los que nacen en este PUT (400 si no está) o por
     * {@code id} entre los del paciente ya leídos (D-40).
     */
    private TreatmentInstance resolveRef(Flow flow, TreatmentInstanceRefDTO ref) {
        if (ref == null) {
            return null;
        }
        if (ref.tempId() != null) {
            TreatmentInstance byTempId = flow.treatmentsByTempId.get(ref.tempId());
            if (byTempId == null) {
                throw new BadRequestException("exception.createConsultationInstanceUseCase.tempIdNotFound.user", new Object[]{ref.tempId()},
                        "exception.createConsultationInstanceUseCase.tempIdNotFound.log",
                        new Object[]{ref.tempId(), CLASS_NAME, "resolveRef"}, LogLevel.ERROR);
            }
            return byTempId;
        }
        return flow.treatmentsById.get(ref.id());
    }

    // Paso 5: aplicar los cambios de lo existente

    private void applyExisting(Flow flow) {
        // 5.1
        if (flow.applyObservation) {
            flow.instance.updateObservation(flow.dto.observation());
        }
        // 5.2
        for (TreatmentInstanceUpdateRequestDTO item : flow.treatmentItems) {
            if (item.id() == null) {
                continue;
            }
            TreatmentInstance treatment = flow.treatmentsById.get(item.id());
            TreatmentChange change = flow.treatmentChanges.get(item.id());
            if (change.scope()) {
                treatment.changeScope(change.newScope());
            }
            if (change.treatment()) {
                treatment.changeTreatment(flow.treatmentCatalogById.get(item.treatmentId()));
            }
            if (change.disable()) {
                treatment.disable(flow.user);
            }
        }
        // 5.3
        for (PrestationInstanceUpdateRequestDTO item : flow.prestationItems) {
            if (item.id() == null) {
                continue;
            }
            PrestationInstance prestation = flow.prestationsById.get(item.id());
            PrestationChange change = flow.prestationChanges.get(item.id());
            if (change.scope()) {
                prestation.changeScope(change.newScope());
            }
            if (change.parent()) {
                prestation.changeTreatmentInstance(resolveRef(flow, item.treatmentInstanceRef()));
            }
            if (change.origin()) {
                prestation.changeOriginTreatmentInstance(resolveRef(flow, item.originTreatmentInstanceRef()));
            }
            if (change.money()) {
                Promotion promotion = item.promotionId() == null ? null : flow.promotionsById.get(item.promotionId());
                BigDecimal promotionAmount = promotion == null ? null : promotion.calculateAmount(prestation.getPrice());
                prestation.changeMoney(promotion, promotionAmount, item.discountType(), item.discountValue());
            }
            if (change.disable()) {
                prestation.disable(flow.user);
            }
        }
        // 5.4
        validateReferencesToExistingTreatments(flow);
        // 5.5
        for (PrestationInstanceUpdateRequestDTO item : flow.prestationItems) {
            if (item.id() == null) {
                continue;
            }
            PrestationInstance prestation = flow.prestationsById.get(item.id());
            for (StepUpdateRequestDTO stepItem : item.steps()) {
                if (stepItem.id() != null) {
                    PrestationStepInstance step = findLiveStep(flow, item.id(), stepItem.id());
                    if (flow.stepsToDisable.contains(step.getId())) {
                        step.disable(flow.user);
                    } else if (!Boolean.FALSE.equals(stepItem.enabled()) && step.getStatus() != stepItem.status()) {
                        step.applyStatus(stepItem.status());
                    }
                } else {
                    createStep(flow, prestation, prestation.getType().getId(), stepItem);
                }
            }
        }
    }

    /**
     * 5.4: por cada tratamiento existente del que cuelga una prestación nueva o movida, verifica que se pueda: con
     * {@code FINISHED}, su fila de historial de esta consulta tiene que estar en la ventana (D-22).
     */
    private void validateReferencesToExistingTreatments(Flow flow) {
        Map<Long, TreatmentInstance> referenced = new LinkedHashMap<>();
        for (PrestationInstanceUpdateRequestDTO item : flow.prestationItems) {
            boolean newOrMoved = item.id() == null || flow.prestationChanges.get(item.id()).parent();
            if (newOrMoved && Boolean.TRUE.equals(item.enabled())) {
                TreatmentInstance parent = resolveRef(flow, item.treatmentInstanceRef());
                if (parent != null && flow.treatmentSnapshots.containsKey(parent.getId())) {
                    referenced.putIfAbsent(parent.getId(), parent);
                }
            }
        }
        for (TreatmentInstance treatment : referenced.values()) {
            LocalDateTime anchor = thisConsultationTreatmentAnchor(flow, treatment.getId());
            boolean inWindow = anchor != null
                    && consultationInstanceCorrectionDomainService.isInWindow(anchor, flow.now, flow.window);
            treatmentInstanceDomainService.validateReferenceAllowedInCorrection(
                    treatment, flow.treatmentSnapshots.get(treatment.getId()).treatmentCondition(), inWindow);
        }
    }

    /**
     * Ancla de estado de un tratamiento (D-03, D-22): el {@code createdAt} de la instancia que se corrige si esta consulta
     * tiene alguna fila del tratamiento, viva o deshabilitada, y {@code null} si no tiene ninguna. El {@code createdAt} de
     * la fila no se usa: en un PUT es la hora del PUT y renovaría la ventana.
     */
    private LocalDateTime thisConsultationTreatmentAnchor(Flow flow, Long treatmentId) {
        boolean hasRow = thisConsultationRow(flow, flow.treatmentLiveRows.get(treatmentId), row -> row.getConsultationInstance().getId()).isPresent()
                || thisConsultationRow(flow, flow.treatmentDisabledRows.get(treatmentId), row -> row.getConsultationInstance().getId()).isPresent();
        return hasRow ? flow.instance.getCreatedAt() : null;
    }

    private <R> Optional<R> thisConsultationRow(Flow flow, List<R> rows, Function<R, Long> consultationInstanceIdOf) {
        if (rows == null) {
            return Optional.empty();
        }
        return rows.stream().filter(row -> Objects.equals(consultationInstanceIdOf.apply(row), flow.instance.getId())).findFirst();
    }

    //  Paso 6: recalcular estados

    /** 6.1: por cada prestación tocada y viva, valida la baja de steps y la cadena final, y recién ahí recalcula su estado (D-10, D-11, D-15). */
    private void recalculatePrestations(Flow flow) {
        List<PrestationInstance> alive = new ArrayList<>();
        for (PrestationInstanceUpdateRequestDTO item : flow.prestationItems) {
            if (item.id() != null && !Boolean.FALSE.equals(item.enabled())) {
                alive.add(flow.prestationsById.get(item.id()));
            }
        }
        alive.addAll(flow.newPrestations);

        for (PrestationInstance prestation : alive) {
            List<PrestationStepInstance> liveBefore = flow.liveStepsByPrestationId.getOrDefault(prestation.getId(), List.of());
            List<PrestationStepInstance> disabled = liveBefore.stream().filter(step -> !Boolean.TRUE.equals(step.getEnabled())).toList();
            List<PrestationStepInstance> finalLive = new ArrayList<>(liveBefore.stream().filter(step -> Boolean.TRUE.equals(step.getEnabled())).toList());
            finalLive.addAll(flow.createdStepsByPrestationId.getOrDefault(prestation.getId(), List.of()));
            flow.finalLiveStepsByPrestationId.put(prestation.getId(), finalLive);

            if (!disabled.isEmpty()) {
                prestationInstanceDomainService.validateStepsDisabledOnlyFromEnd(new ArrayList<>(disabled), finalLive);
            }
            List<PrestationStep> catalog = flow.catalogStepsByTypeId.getOrDefault(prestation.getType().getId(), List.of());
            prestationInstanceDomainService.validateFinalStepChain(catalog, finalLive);
            PrestationInstanceStatus status = prestationInstanceDomainService.calculatePrestationInstanceStatus(catalog, finalLive);
            if (status != prestation.getStatus()) {
                prestation.applyStatus(status);
            }
        }
    }

    /** 6.2 y 6.3: condición de los tratamientos tocados y vivos, y verificación de la baja de los tratamientos (D-08, D-09, D-17, D-18, D-19). */
    private void recalculateTreatments(Flow flow) {
        Set<Long> readIds = new LinkedHashSet<>(flow.touchedTreatmentIds);
        flow.newTreatments.forEach(treatment -> readIds.add(treatment.getId()));
        Map<Long, List<PrestationInstance>> liveAfterByTreatmentId = new HashMap<>();
        if (!readIds.isEmpty()) {
            for (PrestationInstance prestation : prestationInstanceRepository.findByTreatmentInstanceIdIn(readIds)) {
                liveAfterByTreatmentId.computeIfAbsent(prestation.getTreatmentInstance().getId(), key -> new ArrayList<>()).add(prestation);
            }
        }
        flow.livePrestationsAfterByTreatmentId.putAll(liveAfterByTreatmentId);

        Map<Long, TreatmentInstanceUpdateRequestDTO> itemsById = new HashMap<>();
        flow.treatmentItems.stream().filter(item -> item.id() != null).forEach(item -> itemsById.put(item.id(), item));

        List<TreatmentInstance> toRecalculate = new ArrayList<>();
        for (Long id : flow.touchedTreatmentIds) {
            TreatmentInstance treatment = flow.treatmentsById.get(id);
            if (treatment != null && Boolean.TRUE.equals(treatment.getEnabled())) {
                toRecalculate.add(treatment);
            }
        }
        flow.newTreatments.stream().filter(treatment -> flow.newReferencedTreatments.get(treatment.getId())).forEach(toRecalculate::add);

        for (TreatmentInstance treatment : toRecalculate) {
            List<PrestationInstance> after = liveAfterByTreatmentId.getOrDefault(treatment.getId(), List.of());
            if (!after.isEmpty()) {
                TreatmentConditionType derived = treatmentInstanceDomainService.calculateTreatmentCondition(after);
                if (derived != treatment.getTreatmentCondition()) {
                    treatment.applyCondition(derived);
                }
                continue;
            }
            List<PrestationInstance> before = flow.livePrestationsBeforeByTreatmentId.getOrDefault(treatment.getId(), List.of());
            boolean removedByThisPut = !before.isEmpty();
            TreatmentInstanceUpdateRequestDTO item = itemsById.get(treatment.getId());
            if (removedByThisPut && item == null) {
                throw new ConflictException("exception.updateConsultationInstanceUseCase.previousTreatmentMustTravel.user", null,
                        "exception.updateConsultationInstanceUseCase.previousTreatmentMustTravel.log",
                        new Object[]{treatment.getId(), CLASS_NAME, "recalculateTreatments"}, LogLevel.WARN);
            }
            TreatmentConditionType declared = item == null ? null : item.treatmentCondition();
            treatmentInstanceDomainService.validateDeclaredCondition(treatment, declared, removedByThisPut);
            if (declared != null && declared != treatment.getTreatmentCondition()) {
                treatment.applyCondition(declared);
            }
        }

        // 6.3: la baja de un tratamiento exige que no le quede ninguna prestación viva ni ninguna que lo use como origen.
        List<TreatmentInstance> disabledTreatments = new ArrayList<>();
        for (TreatmentInstanceUpdateRequestDTO item : flow.treatmentItems) {
            if (item.id() != null && flow.treatmentChanges.get(item.id()).disable()) {
                disabledTreatments.add(flow.treatmentsById.get(item.id()));
            }
        }
        if (!disabledTreatments.isEmpty()) {
            Set<Long> disabledIds = disabledTreatments.stream().map(TreatmentInstance::getId).collect(Collectors.toCollection(LinkedHashSet::new));
            Map<Long, List<PrestationInstance>> dependantsByOriginId = new HashMap<>();
            for (PrestationInstance prestation : prestationInstanceRepository.findByOriginTreatmentInstanceIdIn(disabledIds)) {
                dependantsByOriginId.computeIfAbsent(prestation.getOriginTreatmentInstance().getId(), key -> new ArrayList<>()).add(prestation);
            }
            for (TreatmentInstance treatment : disabledTreatments) {
                treatmentInstanceDomainService.validateDisableAllowed(treatment,
                        liveAfterByTreatmentId.getOrDefault(treatment.getId(), new ArrayList<>()),
                        dependantsByOriginId.getOrDefault(treatment.getId(), new ArrayList<>()));
            }
        }
    }

    //  Paso 7: ajustar el historial

    private void adjustHistory(Flow flow) {
        // 7.1 y 7.2: steps cuyo estado final difiere de su foto, o que nacieron en este PUT.
        for (PrestationInstanceUpdateRequestDTO item : flow.prestationItems) {
            if (item.id() == null || Boolean.FALSE.equals(item.enabled())) {
                continue;
            }
            for (PrestationStepInstance step : flow.liveStepsByPrestationId.getOrDefault(item.id(), List.of())) {
                if (Boolean.TRUE.equals(step.getEnabled()) && step.getStatus() != flow.stepSnapshots.get(step.getId()).stepStatus()) {
                    adjustStepHistory(flow, step, false);
                }
            }
        }
        for (List<PrestationStepInstance> created : flow.createdStepsByPrestationId.values()) {
            created.forEach(step -> adjustStepHistory(flow, step, true));
        }
        // Tratamientos cuya condición final difiere de su foto, o que nacieron en este PUT.
        for (Long id : flow.touchedTreatmentIds) {
            TreatmentInstance treatment = flow.treatmentsById.get(id);
            if (treatment != null && Boolean.TRUE.equals(treatment.getEnabled())
                    && treatment.getTreatmentCondition() != flow.treatmentSnapshots.get(id).treatmentCondition()) {
                adjustTreatmentHistory(flow, treatment, false);
            }
        }
        flow.newTreatments.forEach(treatment -> adjustTreatmentHistory(flow, treatment, true));

        // 7.3: al dar de baja una entidad se dan de baja todas sus filas de historial vivas: steps, prestación, tratamiento.
        for (List<PrestationStepInstance> steps : flow.liveStepsByPrestationId.values()) {
            for (PrestationStepInstance step : steps) {
                if (!Boolean.TRUE.equals(step.getEnabled())) {
                    flow.stepLiveRows.getOrDefault(step.getId(), List.of()).forEach(row -> row.disable(flow.user));
                }
            }
        }
        for (TreatmentInstanceUpdateRequestDTO item : flow.treatmentItems) {
            if (item.id() != null && flow.treatmentChanges.get(item.id()).disable()) {
                flow.treatmentLiveRows.getOrDefault(item.id(), List.of()).forEach(row -> row.disable(flow.user));
            }
        }
    }

    private void adjustStepHistory(Flow flow, PrestationStepInstance step, boolean born) {
        PrestationStepStatus finalStatus = step.getStatus();
        adjustHistory(flow, born, finalStatus,
                flow.stepLiveRows.getOrDefault(step.getId(), List.of()), flow.stepDisabledRows.get(step.getId()),
                row -> row.getConsultationInstance().getId(), PrestationStepInstanceHistory::getStatus,
                PrestationStepInstanceHistory::applyStatus,
                () -> prestationStepInstanceHistoryRepository.save(PrestationStepInstanceHistory.build(step, flow.instance, finalStatus)));
    }

    private void adjustTreatmentHistory(Flow flow, TreatmentInstance treatment, boolean born) {
        TreatmentConditionType finalCondition = treatment.getTreatmentCondition();
        adjustHistory(flow, born, finalCondition,
                flow.treatmentLiveRows.getOrDefault(treatment.getId(), List.of()), flow.treatmentDisabledRows.get(treatment.getId()),
                row -> row.getConsultationInstance().getId(), TreatmentInstanceHistory::getTreatmentCondition,
                TreatmentInstanceHistory::applyCondition,
                () -> treatmentInstanceHistoryRepository.save(TreatmentInstanceHistory.build(treatment, flow.instance, finalCondition)));
    }

    /**
     * Regla D-28 del historial, común a steps y tratamientos: junta la fila viva de esta consulta, la deshabilitada de esta
     * consulta y la última viva de una consulta anterior, le pide la acción a {@code resolveHistoryAction} y la ejecuta.
     * Lo que cambia entre las dos entidades llega como parámetro: cómo leer el valor, cómo aplicarlo y cómo crear la fila.
     */
    private <H extends AuditableJPA, V> void adjustHistory(Flow flow, boolean born, V finalValue, List<H> liveRows, List<H> disabledRows,
                                                           Function<H, Long> consultationInstanceIdOf, Function<H, V> valueOf,
                                                           BiConsumer<H, V> applyValue, Runnable createRow) {
        H thisLive = thisConsultationRow(flow, liveRows, consultationInstanceIdOf).orElse(null);
        H thisDisabled = thisConsultationRow(flow, disabledRows, consultationInstanceIdOf).orElse(null);
        H previous = liveRows.stream()
                .filter(row -> !Objects.equals(consultationInstanceIdOf.apply(row), flow.instance.getId()))
                .max(Comparator.comparing(H::getCreatedAt)).orElse(null);
        HistoryContext context = new HistoryContext(
                thisLive == null ? null : flow.instance.getCreatedAt(),
                thisDisabled == null ? null : flow.instance.getCreatedAt(),
                thisLive != null && valueOf.apply(thisLive) == finalValue,
                previous != null && valueOf.apply(previous) == finalValue,
                born);
        HistoryAction action = consultationInstanceCorrectionDomainService.resolveHistoryAction(context, flow.now, flow.window);
        switch (action) {
            case CREATE_ROW -> createRow.run();
            case EDIT_ROW -> applyValue.accept(thisLive, finalValue);
            case DISABLE_ROW -> thisLive.disable(flow.user);
            case ENABLE_ROW -> {
                thisDisabled.enable(flow.user);
                applyValue.accept(thisDisabled, finalValue);
            }
            default -> {
            }
        }
    }

    // Paso 8: reglas del create sobre los nodos tocados

    /**
     * Tratamientos tocados: los que nacen, los que tienen algún cambio aplicado y los que cambiaron de condición contra
     * su foto (por declaración o por recálculo), sin los dados de baja (D-04, T-01).
     */
    private List<TreatmentInstance> touchedTreatments(Flow flow) {
        List<TreatmentInstance> touched = new ArrayList<>(flow.newTreatments);
        for (TreatmentInstanceUpdateRequestDTO item : flow.treatmentItems) {
            if (item.id() != null && flow.treatmentChanges.get(item.id()).any() && !flow.treatmentChanges.get(item.id()).disable()) {
                addIdentity(touched, flow.treatmentsById.get(item.id()));
            }
        }
        flow.treatmentsById.forEach((id, treatment) -> {
            TreatmentChange change = flow.treatmentChanges.get(id);
            boolean disabled = change != null && change.disable();
            boolean conditionChanged = treatment.getTreatmentCondition() != flow.treatmentSnapshots.get(id).treatmentCondition();
            if (conditionChanged && !disabled) {
                addIdentity(touched, treatment);
            }
        });
        return touched;
    }

    /**
     * Prestaciones tocadas y vivas: las que nacen, las que tienen alguna diferencia contra su foto y las prestaciones
     * vivas de un tratamiento cuyo {@code treatmentId} o {@code scope} cambió (D-04, D-20).
     */
    private List<PrestationInstance> touchedPrestations(Flow flow) {
        List<PrestationInstance> touched = new ArrayList<>();
        for (PrestationInstanceUpdateRequestDTO item : flow.prestationItems) {
            if (item.id() == null || Boolean.FALSE.equals(item.enabled())) {
                continue;
            }
            PrestationInstance prestation = flow.prestationsById.get(item.id());
            boolean stepsChanged = flow.liveStepsByPrestationId.getOrDefault(item.id(), List.of()).stream()
                    .anyMatch(step -> !Boolean.TRUE.equals(step.getEnabled())
                            || step.getStatus() != flow.stepSnapshots.get(step.getId()).stepStatus())
                    || !flow.createdStepsByPrestationId.getOrDefault(item.id(), List.of()).isEmpty();
            boolean statusChanged = prestation.getStatus() != flow.prestationSnapshots.get(item.id()).prestationStatus();
            if (flow.prestationChanges.get(item.id()).any() || stepsChanged || statusChanged) {
                addIdentity(touched, prestation);
            }
        }
        flow.newPrestations.forEach(prestation -> addIdentity(touched, prestation));
        for (TreatmentInstanceUpdateRequestDTO item : flow.treatmentItems) {
            if (item.id() != null && (flow.treatmentChanges.get(item.id()).scope() || flow.treatmentChanges.get(item.id()).treatment())
                    && !flow.treatmentChanges.get(item.id()).disable()) {
                flow.livePrestationsAfterByTreatmentId.getOrDefault(item.id(), List.of()).forEach(prestation -> addIdentity(touched, prestation));
            }
        }
        return touched;
    }

    /** 8.2: reglas del create que miran un solo nodo (D-04, D-14, D-20, D-36). */
    private void validateSingleNodeRules(Flow flow) {
        Map<String, Runnable> specialtyChecks = new LinkedHashMap<>();
        for (TreatmentInstance treatment : touchedTreatments(flow)) {
            scopeDomainService.validateToothListDoesNotCompleteLevel(treatment.getScope());
            addTreatmentSpecialtyCheck(flow, specialtyChecks, treatment.getTreatment());
        }

        List<PrestationInstance> touched = touchedPrestations(flow);
        flow.touchedPrestations = touched;
        if (!touched.isEmpty()) {
            prestationInstanceDomainService.validatePrestationUnique(touched.stream().map(PrestationInstance::getType).toList());
        }
        for (PrestationInstance prestation : touched) {
            PrestationType type = prestation.getType();
            TreatmentInstance parent = prestation.getTreatmentInstance();
            TreatmentInstance origin = prestation.getOriginTreatmentInstance();
            Scope ownScope = prestation.getScope();

            prestationInstanceDomainService.validateTreatmentAllowedForType(type, parent);
            if (parent != null) {
                addTreatmentSpecialtyCheck(flow, specialtyChecks, parent.getTreatment());
            } else {
                specialtyChecks.putIfAbsent("P" + type.getId(), () ->
                        dentistSpecialtyDomainService.validateAllowed(flow.dentist, type.getDentistSpecialties(), type.getLabel()));
            }
            if (ownScope != null && !ownScope.isEmpty()) {
                scopeDomainService.validateToothListDoesNotCompleteLevel(ownScope);
            }
            prestationInstanceDomainService.validatePrestationWithoutOwnLocationOfEntities(type, ownScope, parent, origin);
            prestationInstanceDomainService.validateOriginRequired(type, origin);
            prestationInstanceDomainService.validateOriginNotAllowed(type, origin);

            Set<PrestationScopeType> allowedScopes = type.getAllowedScopes();
            if (allowedScopes != null && !allowedScopes.isEmpty()) {
                Scope effectiveScope = prestationInstanceDomainService.resolveLocation(ownScope, parent);
                prestationInstanceDomainService.validateScopeAllowedForType(type, effectiveScope);
                prestationInstanceDomainService.validateMaxTooth(type, effectiveScope);
                prestationInstanceDomainService.validateSameMaxillary(type, effectiveScope);
                prestationInstanceDomainService.validateSplintingContiguity(type, effectiveScope);
            }
        }
        specialtyChecks.values().forEach(Runnable::run);
    }

    /** La especialidad se valida contra el odontólogo de la consulta, nunca contra quien corrige, una vez por tratamiento (D-01, D-04). */
    private void addTreatmentSpecialtyCheck(Flow flow, Map<String, Runnable> checks, Treatment treatment) {
        checks.putIfAbsent("T" + treatment.getId(), () ->
                dentistSpecialtyDomainService.validateAllowed(flow.dentist, treatment.getDentistSpecialties(), treatment.getLabel()));
    }

    /** 8.3: reglas cruzadas sobre los nodos tocados (D-04, D-18). */
    private void validateCrossRules(Flow flow) {
        List<TreatmentInstance> explicitReplaced = new ArrayList<>();
        for (TreatmentInstanceUpdateRequestDTO item : flow.treatmentItems) {
            if (item.id() == null) {
                continue;
            }
            TreatmentInstance treatment = flow.treatmentsById.get(item.id());
            if (treatment.getTreatmentCondition() == TreatmentConditionType.REPLACED
                    && flow.treatmentSnapshots.get(item.id()).treatmentCondition() != TreatmentConditionType.REPLACED) {
                explicitReplaced.add(treatment);
            }
        }
        List<PrestationInstance> replacedByTreatment = new ArrayList<>();
        List<PrestationInstance> replacedWithoutTreatment = new ArrayList<>();
        for (PrestationInstance prestation : flow.touchedPrestations) {
            NodeSnapshot snapshot = flow.prestationSnapshots.get(prestation.getId());
            boolean existing = snapshot != null;
            if (existing && prestation.getStatus() == PrestationInstanceStatus.REPLACED
                    && snapshot.prestationStatus() != PrestationInstanceStatus.REPLACED) {
                (prestation.getTreatmentInstance() != null ? replacedByTreatment : replacedWithoutTreatment).add(prestation);
            }
        }
        treatmentInstanceDomainService.validateReplacementTraceability(explicitReplaced, replacedByTreatment,
                new ArrayList<>(flow.newTreatments), new ArrayList<>(flow.newPrestations));
        prestationInstanceDomainService.validatePrestationInstanceReplacementTraceability(replacedWithoutTreatment,
                new ArrayList<>(flow.newTreatments), new ArrayList<>(flow.newPrestations));

        List<TreatmentInstance> origins = new ArrayList<>();
        flow.touchedPrestations.forEach(prestation -> {
            if (prestation.getOriginTreatmentInstance() != null) {
                addIdentity(origins, prestation.getOriginTreatmentInstance());
            }
        });
        origins.forEach(treatmentInstanceDomainService::validateOriginState);

        List<TreatmentInstance> activeTreatments = treatmentInstanceRepository.findActiveByPatientId(flow.patientId);
        treatmentInstanceDomainService.validateLocationCollision(touchedTreatments(flow), activeTreatments);
        List<PrestationInstance> inProgress = prestationInstanceRepository.findInProgressByPatientId(flow.patientId);
        prestationInstanceDomainService.validatePrestationInstancePending(flow.touchedPrestations, inProgress);
    }

    //  Paso 9: cambio neto

    /** Compara el estado final de cada nodo contra su foto, incluidas altas, bajas y la observation (D-05). */
    private boolean hasNetChange(Flow flow) {
        if (!Objects.equals(flow.observationBefore, flow.instance.getObservation())) {
            return true;
        }
        if (!flow.newTreatments.isEmpty() || !flow.newPrestations.isEmpty() || !flow.createdStepsByPrestationId.isEmpty()) {
            return true;
        }
        for (Map.Entry<Long, NodeSnapshot> entry : flow.treatmentSnapshots.entrySet()) {
            if (!NodeSnapshot.of(flow.treatmentsById.get(entry.getKey())).sameAs(entry.getValue(), scopeDomainService)) {
                return true;
            }
        }
        for (Map.Entry<Long, NodeSnapshot> entry : flow.prestationSnapshots.entrySet()) {
            if (!NodeSnapshot.of(flow.prestationsById.get(entry.getKey())).sameAs(entry.getValue(), scopeDomainService)) {
                return true;
            }
        }
        for (List<PrestationStepInstance> steps : flow.liveStepsByPrestationId.values()) {
            for (PrestationStepInstance step : steps) {
                if (!NodeSnapshot.of(step).sameAs(flow.stepSnapshots.get(step.getId()), scopeDomainService)) {
                    return true;
                }
            }
        }
        return false;
    }

    //  Utilidades

    private static void addRefId(Set<Long> ids, TreatmentInstanceRefDTO ref) {
        if (ref != null && ref.id() != null) {
            ids.add(ref.id());
        }
    }

    /** Agrega a la lista solo si no está ya, comparando por identidad (las entidades nuevas y las leídas son objetos distintos). */
    private static <T> void addIdentity(List<T> list, T element) {
        if (list.stream().noneMatch(known -> known == element)) {
            list.add(element);
        }
    }

    //  Tipos internos

    /** Estado de un request en curso: todo lo que cada paso anota para los siguientes. */
    private static final class Flow {
        private final ConsultationInstanceUpdateRequestDTO dto;
        private final List<TreatmentInstanceUpdateRequestDTO> treatmentItems;
        private final List<PrestationInstanceUpdateRequestDTO> prestationItems;

        private ConsultationInstance instance;
        private Consultation consultation;
        private Patient patient;
        private Long patientId;
        private Dentist dentist;
        private UserSec user;
        private Duration window;
        private LocalDateTime now;
        private String observationBefore;
        private boolean applyObservation;

        private final Map<Long, TreatmentInstance> treatmentsById = new LinkedHashMap<>();
        private final Map<Long, PrestationInstance> prestationsById = new LinkedHashMap<>();
        private final Map<Long, List<PrestationStepInstance>> liveStepsByPrestationId = new LinkedHashMap<>();
        private final Set<Long> touchedTreatmentIds = new LinkedHashSet<>();
        private final Map<Long, List<PrestationInstance>> livePrestationsBeforeByTreatmentId = new LinkedHashMap<>();
        private final Map<Long, List<PrestationInstance>> livePrestationsAfterByTreatmentId = new LinkedHashMap<>();

        private final Map<Long, Treatment> treatmentCatalogById = new HashMap<>();
        private final Map<Long, PrestationType> typesById = new HashMap<>();
        private final Map<Long, Promotion> promotionsById = new HashMap<>();
        private final Map<Long, PrestationStep> catalogStepsById = new HashMap<>();
        private final Map<Long, List<PrestationStep>> catalogStepsByTypeId = new HashMap<>();
        private final Set<Long> prestationIdsWithPayment = new LinkedHashSet<>();

        private final Map<Long, List<PrestationStepInstanceHistory>> stepLiveRows = new HashMap<>();
        private final Map<Long, List<PrestationStepInstanceHistory>> stepDisabledRows = new HashMap<>();
        private final Map<Long, List<TreatmentInstanceHistory>> treatmentLiveRows = new HashMap<>();
        private final Map<Long, List<TreatmentInstanceHistory>> treatmentDisabledRows = new HashMap<>();

        private final Map<Long, NodeSnapshot> treatmentSnapshots = new LinkedHashMap<>();
        private final Map<Long, NodeSnapshot> prestationSnapshots = new LinkedHashMap<>();
        private final Map<Long, NodeSnapshot> stepSnapshots = new LinkedHashMap<>();

        private final Map<Long, TreatmentChange> treatmentChanges = new HashMap<>();
        private final Map<Long, PrestationChange> prestationChanges = new HashMap<>();
        private final Set<Long> stepsToDisable = new LinkedHashSet<>();

        private final List<TreatmentInstance> newTreatments = new ArrayList<>();
        private final Map<Long, Boolean> newReferencedTreatments = new HashMap<>();
        private final Map<String, TreatmentInstance> treatmentsByTempId = new HashMap<>();
        private final List<PrestationInstance> newPrestations = new ArrayList<>();
        private final Map<Long, List<PrestationStepInstance>> createdStepsByPrestationId = new LinkedHashMap<>();
        private final Map<Long, List<PrestationStepInstance>> finalLiveStepsByPrestationId = new HashMap<>();
        private List<PrestationInstance> touchedPrestations = new ArrayList<>();

        private Flow(ConsultationInstanceUpdateRequestDTO dto) {
            this.dto = dto;
            this.treatmentItems = dto.treatmentInstance() == null ? List.of() : dto.treatmentInstance();
            this.prestationItems = dto.prestationInstance() == null ? List.of() : dto.prestationInstance();
        }
    }

    /** Los campos no derivados de un nodo existente antes de aplicar nada (T-01); sirve para ignorar lo igual y para el cambio neto. */
    private record NodeSnapshot(Scope scope, Treatment treatment, TreatmentConditionType treatmentCondition,
                                TreatmentInstance parent, TreatmentInstance origin, Promotion promotion,
                                BigDecimal promotionAmount, DiscountType discountType, BigDecimal discountValue,
                                BigDecimal finalAmount, PrestationInstanceStatus prestationStatus,
                                PrestationStepStatus stepStatus, boolean enabled) {

        static NodeSnapshot of(TreatmentInstance treatment) {
            return new NodeSnapshot(treatment.getScope(), treatment.getTreatment(), treatment.getTreatmentCondition(),
                    null, null, null, null, null, null, null, null, null, Boolean.TRUE.equals(treatment.getEnabled()));
        }

        static NodeSnapshot of(PrestationInstance prestation) {
            return new NodeSnapshot(prestation.getScope(), null, null, prestation.getTreatmentInstance(),
                    prestation.getOriginTreatmentInstance(), prestation.getPromotion(), prestation.getPromotionAmount(),
                    prestation.getDiscountType(), prestation.getDiscountValue(), prestation.getFinalAmount(),
                    prestation.getStatus(), null, Boolean.TRUE.equals(prestation.getEnabled()));
        }

        static NodeSnapshot of(PrestationStepInstance step) {
            return new NodeSnapshot(null, null, null, null, null, null, null, null, null, null, null,
                    step.getStatus(), Boolean.TRUE.equals(step.getEnabled()));
        }

        /** Dos fotos del mismo nodo son iguales si todos sus campos no derivados coinciden ({@code Scope} por contenido, importes con compareTo). */
        boolean sameAs(NodeSnapshot other, ScopeDomainService scopeDomainService) {
            boolean sameScope = scope == null || other.scope == null ? scope == other.scope : scopeDomainService.sameContent(scope, other.scope);
            return sameScope
                    && Objects.equals(treatmentId(treatment), treatmentId(other.treatment))
                    && treatmentCondition == other.treatmentCondition
                    && parent == other.parent
                    && origin == other.origin
                    && promotion == other.promotion
                    && sameAmount(promotionAmount, other.promotionAmount)
                    && discountType == other.discountType
                    && sameAmount(discountValue, other.discountValue)
                    && sameAmount(finalAmount, other.finalAmount)
                    && prestationStatus == other.prestationStatus
                    && stepStatus == other.stepStatus
                    && enabled == other.enabled;
        }

        private static Long treatmentId(Treatment treatment) {
            return treatment == null ? null : treatment.getId();
        }

        private static boolean sameAmount(BigDecimal a, BigDecimal b) {
            return a == null || b == null ? a == b : a.compareTo(b) == 0;
        }
    }

    private record TreatmentChange(Scope newScope, boolean scope, boolean treatment, boolean disable) {
        boolean any() {
            return scope || treatment || disable;
        }
    }

    private record PrestationChange(Scope newScope, boolean scope, boolean parent, boolean origin, boolean money, boolean disable) {
        boolean any() {
            return scope || parent || origin || money || disable;
        }
    }

    private record NewPrestationDraft(PrestationInstanceUpdateRequestDTO item, PrestationType type,
                                      TreatmentInstance parent, TreatmentInstance origin) {
    }
}
