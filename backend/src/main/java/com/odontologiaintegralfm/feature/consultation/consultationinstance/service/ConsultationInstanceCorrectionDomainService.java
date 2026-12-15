package com.odontologiaintegralfm.feature.consultation.consultationinstance.service;

import com.odontologiaintegralfm.feature.consultation.consultationinstance.enums.HistoryAction;
import com.odontologiaintegralfm.feature.consultation.consultationinstance.model.ConsultationInstance;
import com.odontologiaintegralfm.shared.enums.LogLevel;
import com.odontologiaintegralfm.shared.exception.ConflictException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.Objects;

/**
 * Reglas de la corrección de una {@link ConsultationInstance} (REQ-021, ADR-0023): cuál es la última instancia, si un
 * registro está dentro de la ventana y qué hacer con una fila de historial.
 */
@Service
public class ConsultationInstanceCorrectionDomainService {

    private static final String CLASS_NAME = "consultationInstanceCorrectionDomainService";

    /**
     * Datos ya leídos de las filas de historial de una entidad en esta consulta (D-28).
     *
     * @param liveRowCreatedAt           {@code createdAt} de la fila viva de esta consulta; {@code null} si no hay
     * @param disabledRowCreatedAt       {@code createdAt} de la fila deshabilitada de esta consulta; {@code null} si no hay
     * @param liveRowStateEqualsFinal    la fila viva ya tiene el estado final
     * @param finalEqualsPreviousLiveRow el estado final es igual al de la fila viva anterior de otra consulta
     * @param bornInThisPut              la entidad nació en este PUT
     */
    public record HistoryContext(LocalDateTime liveRowCreatedAt, LocalDateTime disabledRowCreatedAt,
                                 boolean liveRowStateEqualsFinal, boolean finalEqualsPreviousLiveRow,
                                 boolean bornInThisPut) {
    }

    /** Solo se corrige la última instancia viva del paciente; si hay una posterior, 409 (D-02). */
    public void validateIsLatest(ConsultationInstance instance, ConsultationInstance latest) {
        if (!Objects.equals(instance.getId(), latest.getId())) {
            throw new ConflictException("exception.consultationInstanceCorrectionDomainService.validateIsLatest.user", null,
                    "exception.consultationInstanceCorrectionDomainService.validateIsLatest.log",
                    new Object[]{instance.getId(), latest.getId(), CLASS_NAME, "validateIsLatest"}, LogLevel.WARN);
        }
    }

    /** Si el paciente tiene una consulta posterior en atención (IN_CONSULTATION), no se corrige y es 409 (D-02). */
    public void validateNoAttentionInProgress(boolean attentionInProgress) {
        if (attentionInProgress) {
            throw new ConflictException("exception.consultationInstanceCorrectionDomainService.validateNoAttentionInProgress.user", null,
                    "exception.consultationInstanceCorrectionDomainService.validateNoAttentionInProgress.log",
                    new Object[]{CLASS_NAME, "validateNoAttentionInProgress"}, LogLevel.WARN);
        }
    }

    /** Está en ventana si {@code now} no supera {@code anchor} más {@code window} (D-03). */
    public boolean isInWindow(LocalDateTime anchor, LocalDateTime now, Duration window) {
        return !now.isAfter(anchor.plus(window));
    }

    /**
     * Decide si un cambio se aplica (D-03): {@code false} si no cambió (se ignora, aunque esté fuera de ventana),
     * {@code true} si cambió dentro de la ventana y 409 si cambió fuera.
     */
    public boolean shouldApply(boolean changed, LocalDateTime anchor, LocalDateTime now, Duration window) {
        if (!changed) {
            return false;
        }
        if (!isInWindow(anchor, now, window)) {
            throw new ConflictException("exception.consultationInstanceCorrectionDomainService.shouldApply.outsideWindow.user", null,
                    "exception.consultationInstanceCorrectionDomainService.shouldApply.outsideWindow.log",
                    new Object[]{anchor, now, window.toHours(), CLASS_NAME, "shouldApply"}, LogLevel.WARN);
        }
        return true;
    }

    /**
     * Ancla de nacimiento (D-03): la fecha más antigua entre los {@code createdAt} de las instancias de las filas de
     * historial vivas de la entidad. Sin ninguna fila no se sabe dónde nació y es 409; no hay valor de reserva, porque
     * usar el {@code createdAt} del registro reabriría la ventana.
     */
    public LocalDateTime resolveBirthAnchor(Collection<LocalDateTime> rowInstanceCreatedAts) {
        return rowInstanceCreatedAts.stream()
                .min(Comparator.naturalOrder())
                .orElseThrow(() -> new ConflictException(
                        "exception.consultationInstanceCorrectionDomainService.resolveBirthAnchor.noRows.user", null,
                        "exception.consultationInstanceCorrectionDomainService.resolveBirthAnchor.noRows.log",
                        new Object[]{CLASS_NAME, "resolveBirthAnchor"}, LogLevel.WARN));
    }

    /** Qué hacer con la fila de historial de una entidad en esta consulta (D-28, T-03). */
    public HistoryAction resolveHistoryAction(HistoryContext context, LocalDateTime now, Duration window) {
        if (context.bornInThisPut()) {
            return HistoryAction.CREATE_ROW;
        }
        if (context.liveRowCreatedAt() != null) {
            if (!isInWindow(context.liveRowCreatedAt(), now, window)) {
                throw historyConflict(
                        "exception.consultationInstanceCorrectionDomainService.resolveHistoryAction.liveRowOutsideWindow.user",
                        "exception.consultationInstanceCorrectionDomainService.resolveHistoryAction.liveRowOutsideWindow.log",
                        context.liveRowCreatedAt(), now);
            }
            if (context.finalEqualsPreviousLiveRow()) {
                return HistoryAction.DISABLE_ROW;
            }
            return context.liveRowStateEqualsFinal() ? HistoryAction.NONE : HistoryAction.EDIT_ROW;
        }
        if (context.disabledRowCreatedAt() != null) {
            if (context.finalEqualsPreviousLiveRow()) {
                return HistoryAction.NONE;
            }
            if (!isInWindow(context.disabledRowCreatedAt(), now, window)) {
                throw historyConflict(
                        "exception.consultationInstanceCorrectionDomainService.resolveHistoryAction.disabledRowOutsideWindow.user",
                        "exception.consultationInstanceCorrectionDomainService.resolveHistoryAction.disabledRowOutsideWindow.log",
                        context.disabledRowCreatedAt(), now);
            }
            return HistoryAction.ENABLE_ROW;
        }
        throw historyConflict(
                "exception.consultationInstanceCorrectionDomainService.resolveHistoryAction.neverTouched.user",
                "exception.consultationInstanceCorrectionDomainService.resolveHistoryAction.neverTouched.log",
                null, now);
    }

    private ConflictException historyConflict(String userKey, String logKey, LocalDateTime rowCreatedAt, LocalDateTime now) {
        return new ConflictException(userKey, null, logKey,
                new Object[]{rowCreatedAt, now, CLASS_NAME, "resolveHistoryAction"}, LogLevel.WARN);
    }
}
