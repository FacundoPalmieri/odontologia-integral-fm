package com.odontologiaintegralfm.feature.consultation.consultationinstance.service;

import com.odontologiaintegralfm.feature.consultation.consultationinstance.enums.HistoryAction;
import com.odontologiaintegralfm.feature.consultation.consultationinstance.model.ConsultationInstance;
import com.odontologiaintegralfm.feature.consultation.consultationinstance.service.ConsultationInstanceCorrectionDomainService.HistoryContext;
import com.odontologiaintegralfm.shared.exception.AppException;
import com.odontologiaintegralfm.shared.exception.ConflictException;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Tests de ConsultationInstanceCorrectionDomainService (REQ-021, D-02, D-03, D-28).
 *
 * Lógica pura sin colaboradores. ConsultationInstance es un dato de entrada que el service solo lee (su id): se
 * mockea. Cada mock devuelve un Long propio (ids mayores a 127 en el caso "mismo id") para que una comparación con
 * == o con equals de la instancia, en lugar de comparar los ids con equals, se ponga en rojo.
 */
@Tag("unit")
class ConsultationInstanceCorrectionDomainServiceTest {

    private static final String KEY_PREFIX = "exception.consultationInstanceCorrectionDomainService.";
    private static final Duration WINDOW = Duration.ofHours(48);
    /** Viernes 2026-12-04 12:00: el "ahora" fijo de todos los casos. */
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 4, 12, 0);

    private final ConsultationInstanceCorrectionDomainService service = new ConsultationInstanceCorrectionDomainService();

    private static ConsultationInstance instanceWithId(Long id) {
        ConsultationInstance instance = mock(ConsultationInstance.class);
        when(instance.getId()).thenReturn(id);
        return instance;
    }

    private static HistoryContext context(LocalDateTime liveRowCreatedAt, LocalDateTime disabledRowCreatedAt,
                                          boolean liveRowStateEqualsFinal, boolean finalEqualsPreviousLiveRow,
                                          boolean bornInThisPut) {
        return new HistoryContext(liveRowCreatedAt, disabledRowCreatedAt, liveRowStateEqualsFinal,
                finalEqualsPreviousLiveRow, bornInThisPut);
    }

    private static void assertConflictWithUserKey(Throwable thrown, String expectedUserKey) {
        assertThat(thrown).isInstanceOf(ConflictException.class);
        assertThat(((AppException) thrown).getUserMessageKey()).isEqualTo(expectedUserKey);
    }

    // ─── validateIsLatest ─────────────────────────────────────────────────────

    /**
     * CASO: la instancia 500 de Marta es la última: instance y latest son dos objetos distintos con el mismo id
     * (Long 500 distintos en memoria).
     * Regla: D-02 — se compara por id con equals, no por referencia ni por ==.
     * Validación: validateIsLatest no lanza.
     */
    @Test
    void validateIsLatest_sameInstance_doesNotThrow() {
        ConsultationInstance instance = instanceWithId(Long.valueOf(500L));
        ConsultationInstance latest = instanceWithId(Long.valueOf(500L));

        assertThat(instance).isNotSameAs(latest);
        assertThatCode(() -> service.validateIsLatest(instance, latest)).doesNotThrowAnyException();
    }

    /**
     * CASO: ya existe la consulta 5 y piden corregir la 4.
     * Regla: D-02 — solo se corrige la última instancia del paciente.
     * Validación: ConflictException con clave de usuario exception.consultationInstanceCorrectionDomainService.validateIsLatest.user
     * y los ids 4 y 5 entre los argumentos de la excepción (de usuario o de log; el design no fija en cuál van).
     */
    @Test
    void validateIsLatest_laterInstanceExists_throwsConflict() {
        ConsultationInstance instance = instanceWithId(4L);
        ConsultationInstance latest = instanceWithId(5L);

        assertThatThrownBy(() -> service.validateIsLatest(instance, latest))
                .isInstanceOf(ConflictException.class)
                .satisfies(e -> {
                    AppException exception = (AppException) e;
                    assertThat(exception.getUserMessageKey()).isEqualTo(KEY_PREFIX + "validateIsLatest.user");
                    List<Object> args = new ArrayList<>();
                    if (exception.getUserArgs() != null) args.addAll(List.of(exception.getUserArgs()));
                    if (exception.getLogArgs() != null) args.addAll(List.of(exception.getLogArgs()));
                    assertThat(args).contains(4L, 5L);
                });
    }

    // ─── validateNoAttentionInProgress ────────────────────────────────────────

    /**
     * CASO: Marta tiene una consulta posterior a la de la instancia en atención (attentionInProgress = true).
     * Regla: D-02 — mientras atienden al paciente en una consulta posterior no se corrige.
     * Validación: ConflictException con clave de usuario
     * exception.consultationInstanceCorrectionDomainService.validateNoAttentionInProgress.user.
     */
    @Test
    void validateNoAttentionInProgress_attentionInProgress_throwsConflict() {
        assertThatThrownBy(() -> service.validateNoAttentionInProgress(true))
                .satisfies(e -> assertConflictWithUserKey(e, KEY_PREFIX + "validateNoAttentionInProgress.user"));
    }

    /**
     * CASO: Marta no tiene ninguna consulta posterior en atención (attentionInProgress = false).
     * Regla: D-02 — sin consulta posterior en atención la corrección sigue.
     * Validación: validateNoAttentionInProgress no lanza.
     */
    @Test
    void validateNoAttentionInProgress_noAttentionInProgress_doesNotThrow() {
        assertThatCode(() -> service.validateNoAttentionInProgress(false)).doesNotThrowAnyException();
    }

    // ─── isInWindow ───────────────────────────────────────────────────────────

    /**
     * CASO: una fila creada hace exactamente 48 horas (anchor = now - 48h, window = 48h).
     * Regla: D-03 — está en ventana si now no supera anchor + window; el último instante todavía entra.
     * Validación: isInWindow devuelve true.
     */
    @Test
    void isInWindow_anchorExactlyAtLimit_returnsTrue() {
        assertThat(service.isInWindow(NOW.minus(WINDOW), NOW, WINDOW)).isTrue();
    }

    /**
     * CASO: una fila creada hace 48 horas y 1 segundo.
     * Regla: D-03 — pasado el límite está fuera de ventana.
     * Validación: isInWindow devuelve false.
     */
    @Test
    void isInWindow_anchorOneSecondPastLimit_returnsFalse() {
        assertThat(service.isInWindow(NOW.minus(WINDOW).minusSeconds(1), NOW, WINDOW)).isFalse();
    }

    // ─── shouldApply ──────────────────────────────────────────────────────────

    /**
     * CASO: un campo que llega igual al guardado (changed = false) en un registro de hace 10 días.
     * Regla: D-03 — lo que no cambió se ignora sin error, aunque el registro esté fuera de ventana.
     * Validación: shouldApply devuelve false y no lanza.
     */
    @Test
    void shouldApply_unchanged_returnsFalseEvenOutsideWindow() {
        boolean result = service.shouldApply(false, NOW.minusDays(10), NOW, WINDOW);

        assertThat(result).isFalse();
    }

    /**
     * CASO: un campo distinto (changed = true) en un registro de hace 1 hora.
     * Regla: D-03 — lo que cambió dentro de la ventana se aplica.
     * Validación: shouldApply devuelve true.
     */
    @Test
    void shouldApply_changedInsideWindow_returnsTrue() {
        assertThat(service.shouldApply(true, NOW.minusHours(1), NOW, WINDOW)).isTrue();
    }

    /**
     * CASO: un campo distinto (changed = true) en un registro de hace 72 horas.
     * Regla: D-03 — lo que cambió fuera de la ventana se rechaza con 409.
     * Validación: ConflictException con clave de usuario exception.consultationInstanceCorrectionDomainService.shouldApply.outsideWindow.user.
     */
    @Test
    void shouldApply_changedOutsideWindow_throwsConflict() {
        assertThatThrownBy(() -> service.shouldApply(true, NOW.minusHours(72), NOW, WINDOW))
                .satisfies(e -> assertConflictWithUserKey(e, KEY_PREFIX + "shouldApply.outsideWindow.user"));
    }

    // ─── resolveHistoryAction ─────────────────────────────────────────────────

    /**
     * CASO: un step que nace en este PUT (bornInThisPut = true), sin filas de esta consulta.
     * Regla: D-28 — una entidad que nace en el PUT crea su fila de historial.
     * Validación: resolveHistoryAction devuelve CREATE_ROW.
     */
    @Test
    void resolveHistoryAction_bornInThisPut_returnsCreateRow() {
        HistoryContext context = context(null, null, false, false, true);

        assertThat(service.resolveHistoryAction(context, NOW, WINDOW)).isEqualTo(HistoryAction.CREATE_ROW);
    }

    /**
     * CASO: fila viva de esta consulta de hace 1 hora; el estado final es igual al de la fila anterior de otra consulta
     * (finalEqualsPreviousLiveRow = true) y distinto del de la fila viva (liveRowStateEqualsFinal = false).
     * Regla: D-28 — si el estado vuelve al de la consulta anterior, la fila de esta consulta se da de baja.
     * Validación: resolveHistoryAction devuelve DISABLE_ROW.
     */
    @Test
    void resolveHistoryAction_liveRowFinalEqualsPrevious_returnsDisableRow() {
        HistoryContext context = context(NOW.minusHours(1), null, false, true, false);

        assertThat(service.resolveHistoryAction(context, NOW, WINDOW)).isEqualTo(HistoryAction.DISABLE_ROW);
    }

    /**
     * CASO: fila viva en ventana (hace 1 hora); el estado final es distinto del de la consulta anterior
     * (finalEqualsPreviousLiveRow = false) y distinto del de la fila viva (liveRowStateEqualsFinal = false).
     * Regla: D-28 — la fila de esta consulta se edita en el lugar.
     * Validación: resolveHistoryAction devuelve EDIT_ROW.
     */
    @Test
    void resolveHistoryAction_liveRowDifferentFromPrevious_returnsEditRow() {
        HistoryContext context = context(NOW.minusHours(1), null, false, false, false);

        assertThat(service.resolveHistoryAction(context, NOW, WINDOW)).isEqualTo(HistoryAction.EDIT_ROW);
    }

    /**
     * CASO: fila viva en ventana (hace 1 hora) que ya tiene el estado final (liveRowStateEqualsFinal = true) y no
     * coincide con el de la consulta anterior (finalEqualsPreviousLiveRow = false).
     * Regla: D-28 — no hay nada que escribir.
     * Validación: resolveHistoryAction devuelve NONE.
     */
    @Test
    void resolveHistoryAction_liveRowAlreadyHasFinalState_returnsNone() {
        HistoryContext context = context(NOW.minusHours(1), null, true, false, false);

        assertThat(service.resolveHistoryAction(context, NOW, WINDOW)).isEqualTo(HistoryAction.NONE);
    }

    /**
     * CASO: la fila viva de esta consulta es de hace 60 horas y el estado cambia (liveRowStateEqualsFinal = false,
     * finalEqualsPreviousLiveRow = false).
     * Regla: D-28 — un avance fuera de ventana no se corrige.
     * Validación: ConflictException con clave de usuario
     * exception.consultationInstanceCorrectionDomainService.resolveHistoryAction.liveRowOutsideWindow.user.
     */
    @Test
    void resolveHistoryAction_liveRowOutsideWindow_throwsConflict() {
        HistoryContext context = context(NOW.minusHours(60), null, false, false, false);

        assertThatThrownBy(() -> service.resolveHistoryAction(context, NOW, WINDOW))
                .satisfies(e -> assertConflictWithUserKey(e, KEY_PREFIX + "resolveHistoryAction.liveRowOutsideWindow.user"));
    }

    /**
     * CASO: la fila viva de esta consulta es de hace exactamente 48 horas (liveRowCreatedAt = now - 48h),
     * finalEqualsPreviousLiveRow = false y liveRowStateEqualsFinal = false.
     * Regla: D-03 — el último instante de la ventana todavía se corrige.
     * Validación: resolveHistoryAction devuelve EDIT_ROW sin lanzar.
     */
    @Test
    void resolveHistoryAction_liveRowAtWindowLimit_isInside() {
        HistoryContext context = context(NOW.minus(WINDOW), null, false, false, false);

        assertThat(service.resolveHistoryAction(context, NOW, WINDOW)).isEqualTo(HistoryAction.EDIT_ROW);
    }

    /**
     * CASO: sin fila viva (liveRowCreatedAt = null) y con una fila deshabilitada de esta consulta de hace 1 hora; el
     * estado final sigue igual al de la consulta anterior (finalEqualsPreviousLiveRow = true).
     * Regla: D-28 — la fila sigue deshabilitada.
     * Validación: resolveHistoryAction devuelve NONE.
     */
    @Test
    void resolveHistoryAction_disabledRowFinalEqualsPrevious_returnsNone() {
        HistoryContext context = context(null, NOW.minusHours(1), false, true, false);

        assertThat(service.resolveHistoryAction(context, NOW, WINDOW)).isEqualTo(HistoryAction.NONE);
    }

    /**
     * CASO: Marta deshace su corrección: fila deshabilitada de hace 1 hora (sin fila viva) y el estado vuelve a
     * avanzar (finalEqualsPreviousLiveRow = false).
     * Regla: D-28 — máximo una fila por consulta: se vuelve a habilitar la existente en lugar de crear otra.
     * Validación: resolveHistoryAction devuelve ENABLE_ROW.
     */
    @Test
    void resolveHistoryAction_disabledRowInWindowStateAdvances_returnsEnableRow() {
        HistoryContext context = context(null, NOW.minusHours(1), false, false, false);

        assertThat(service.resolveHistoryAction(context, NOW, WINDOW)).isEqualTo(HistoryAction.ENABLE_ROW);
    }

    /**
     * CASO: la fila deshabilitada es de hace 60 horas (sin fila viva) y el estado avanza (finalEqualsPreviousLiveRow = false).
     * Regla: D-28 — no se rehabilita una fila fuera de ventana.
     * Validación: ConflictException con clave de usuario
     * exception.consultationInstanceCorrectionDomainService.resolveHistoryAction.disabledRowOutsideWindow.user.
     */
    @Test
    void resolveHistoryAction_disabledRowOutsideWindow_throwsConflict() {
        HistoryContext context = context(null, NOW.minusHours(60), false, false, false);

        assertThatThrownBy(() -> service.resolveHistoryAction(context, NOW, WINDOW))
                .satisfies(e -> assertConflictWithUserKey(e, KEY_PREFIX + "resolveHistoryAction.disabledRowOutsideWindow.user"));
    }

    /**
     * CASO: un step que ya existía (bornInThisPut = false) y al que esta consulta nunca le escribió una fila (ni viva
     * ni deshabilitada).
     * Regla: D-28 — no se corrige un avance que no es de esta consulta.
     * Validación: ConflictException con clave de usuario
     * exception.consultationInstanceCorrectionDomainService.resolveHistoryAction.neverTouched.user.
     */
    @Test
    void resolveHistoryAction_existingEntityWithoutRows_throwsConflictNeverTouched() {
        HistoryContext context = context(null, null, false, false, false);

        assertThatThrownBy(() -> service.resolveHistoryAction(context, NOW, WINDOW))
                .satisfies(e -> assertConflictWithUserKey(e, KEY_PREFIX + "resolveHistoryAction.neverTouched.user"));
    }

    /**
     * CASO: la fila deshabilitada de esta consulta es de hace 60 horas (sin fila viva) y el estado sigue igual al
     * de la consulta anterior (finalEqualsPreviousLiveRow = true).
     * Regla: D-28 — si el estado repite el anterior, la fila sigue deshabilitada y no se mide la ventana.
     * Validación: resolveHistoryAction devuelve NONE y no lanza.
     */
    @Test
    void resolveHistoryAction_disabledRowOutsideWindowFinalEqualsPrevious_returnsNoneWithoutThrowing() {
        HistoryContext context = context(null, NOW.minusHours(60), false, true, false);

        assertThat(service.resolveHistoryAction(context, NOW, WINDOW)).isEqualTo(HistoryAction.NONE);
    }

    /**
     * CASO: la fila viva de esta consulta es de hace 60 horas, el estado final es igual al de la consulta anterior
     * (finalEqualsPreviousLiveRow = true) y distinto del de la fila viva (liveRowStateEqualsFinal = false).
     * Regla: D-28 — con fila viva, la ventana se mide antes de decidir DISABLE_ROW: fuera de ventana se rechaza.
     * Validación: ConflictException con clave de usuario
     * exception.consultationInstanceCorrectionDomainService.resolveHistoryAction.liveRowOutsideWindow.user.
     */
    @Test
    void resolveHistoryAction_liveRowOutsideWindowFinalEqualsPrevious_throwsConflict() {
        HistoryContext context = context(NOW.minusHours(60), null, false, true, false);

        assertThatThrownBy(() -> service.resolveHistoryAction(context, NOW, WINDOW))
                .satisfies(e -> assertConflictWithUserKey(e, KEY_PREFIX + "resolveHistoryAction.liveRowOutsideWindow.user"));
    }

    // ─── resolveBirthAnchor ───────────────────────────────────────────────────

    /**
     * CASO: un tratamiento de la consulta 1 con filas de historial de las consultas 3, 1 y 2, entregadas en ese
     * orden desordenado: su nacimiento es el de la consulta 1.
     * Regla: D-03 — el ancla de nacimiento es la fecha más antigua entre las instancias de las filas vivas.
     * Validación: resolveBirthAnchor devuelve la fecha de la consulta 1, sin depender del orden de la colección.
     */
    @Test
    void resolveBirthAnchor_severalRowsUnsorted_returnsEarliest() {
        LocalDateTime consultation1 = NOW.minusDays(5);
        LocalDateTime consultation2 = NOW.minusDays(3);
        LocalDateTime consultation3 = NOW.minusHours(1);

        LocalDateTime anchor = service.resolveBirthAnchor(List.of(consultation3, consultation1, consultation2));

        assertThat(anchor).isEqualTo(consultation1);
    }

    /**
     * CASO: un step con una sola fila viva, de la consulta 1 de hace 10 días.
     * Regla: D-03 — con una sola fila, el nacimiento es el de esa fila.
     * Validación: resolveBirthAnchor devuelve ese mismo valor.
     */
    @Test
    void resolveBirthAnchor_singleRow_returnsThatValue() {
        LocalDateTime onlyRow = NOW.minusDays(10);

        assertThat(service.resolveBirthAnchor(List.of(onlyRow))).isEqualTo(onlyRow);
    }

    /**
     * CASO: una entidad existente sin ninguna fila de historial viva (dato inconsistente): no se puede saber en qué
     * consulta nació.
     * Regla: D-03 — sin filas no hay ancla; no se usa una fecha de reserva porque reabriría la ventana.
     * Validación: ConflictException con clave de usuario
     * exception.consultationInstanceCorrectionDomainService.resolveBirthAnchor.noRows.user.
     */
    @Test
    void resolveBirthAnchor_empty_throwsConflictNoRows() {
        assertThatThrownBy(() -> service.resolveBirthAnchor(List.of()))
                .satisfies(e -> assertConflictWithUserKey(e, KEY_PREFIX + "resolveBirthAnchor.noRows.user"));
    }
}
