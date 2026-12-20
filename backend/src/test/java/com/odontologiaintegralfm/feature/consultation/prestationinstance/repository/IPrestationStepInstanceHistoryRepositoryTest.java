package com.odontologiaintegralfm.feature.consultation.prestationinstance.repository;

import com.odontologiaintegralfm.feature.consultation.prestationinstance.model.PrestationStepInstanceHistory;
import jakarta.persistence.EntityManager;
import org.hibernate.Hibernate;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests de integración de IPrestationStepInstanceHistoryRepository (REQ-021, D-13, D-28, ADR-0020, ADR-0032).
 * Marta (paciente) y su prestación con dos steps se insertan por JDBC con DNI y nombres propios, y se borran al terminar.
 * Las filas de referencia con id 1 de dni_types, genders y nationalities vienen del script de altas iniciales; si faltan,
 * el test falla con un mensaje claro en vez de saltearse.
 */
@Tag("integration")
@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class IPrestationStepInstanceHistoryRepositoryTest {

    private static final long AUDIT_USER_ID = 4L;
    private static final String DNI_PREFIX = "TST-PSH-";
    private static final String NAME = "PshRepo-Test";

    @Autowired private EntityManager em;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private IPrestationStepInstanceHistoryRepository repository;

    private Long martaId;
    private Long consultation3Id;
    private Long consultation4Id;
    private Long step70Id;
    private Long otherStepId;

    @BeforeEach
    void setUp() {
        assertThat(jdbcTemplate.queryForObject(
                "SELECT (SELECT COUNT(*) FROM dni_types WHERE id = 1) + (SELECT COUNT(*) FROM genders WHERE id = 1)"
                        + " + (SELECT COUNT(*) FROM nationalities WHERE id = 1)", Integer.class))
                .as("La base de test necesita las filas de referencia id 1 de dni_types, genders y nationalities (script de altas iniciales)")
                .isEqualTo(3);
        martaId = insertPatient("Marta", DNI_PREFIX + "MARTA");
        consultation3Id = insertConsultationInstance(martaId);
        consultation4Id = insertConsultationInstance(martaId);

        jdbcTemplate.update("""
                INSERT INTO prestations_types (name, label, is_unique, requires_origin_treatment, can_be_origin, enabled, created_at, created_by_id)
                VALUES (?, ?, false, false, false, true, NOW(), ?)
                """, NAME, NAME, AUDIT_USER_ID);
        Long typeId = jdbcTemplate.queryForObject("SELECT id FROM prestations_types WHERE name = ?", Long.class, NAME);
        Long prestationId = insertPrestationInstance(martaId, typeId);
        Long prestationStepId = insertPrestationStep(typeId, NAME + "-1", 1);
        Long otherPrestationStepId = insertPrestationStep(typeId, NAME + "-2", 2);
        step70Id = insertStepInstance(prestationId, prestationStepId);
        otherStepId = insertStepInstance(prestationId, otherPrestationStepId);
    }

    @AfterEach
    void cleanup() {
        em.clear();
        String patients = "(SELECT id FROM persons WHERE dni LIKE '" + DNI_PREFIX + "%')";
        String types = "(SELECT id FROM prestations_types WHERE name = '" + NAME + "')";
        jdbcTemplate.update("DELETE FROM prestations_steps_instances_history WHERE consultation_instance_id IN "
                + "(SELECT ci.id FROM consultations_instances ci WHERE ci.consultation_id IN (SELECT id FROM consultations WHERE patient_id IN " + patients + "))");
        jdbcTemplate.update("DELETE FROM prestations_steps_instances WHERE prestation_instance_id IN "
                + "(SELECT id FROM prestations_instances WHERE patient_id IN " + patients + ")");
        jdbcTemplate.update("DELETE FROM prestations_instances WHERE patient_id IN " + patients);
        jdbcTemplate.update("DELETE FROM prestation_steps WHERE prestation_id IN " + types);
        jdbcTemplate.update("DELETE FROM steps WHERE name LIKE '" + NAME + "%'");
        jdbcTemplate.update("DELETE FROM prestations_types WHERE name = '" + NAME + "'");
        jdbcTemplate.update("DELETE FROM consultations_instances WHERE consultation_id IN (SELECT id FROM consultations WHERE patient_id IN " + patients + ")");
        jdbcTemplate.update("DELETE FROM consultations WHERE patient_id IN " + patients);
        jdbcTemplate.update("DELETE FROM patients WHERE person_id IN " + patients);
        jdbcTemplate.update("DELETE FROM persons WHERE dni LIKE '" + DNI_PREFIX + "%'");
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    /** Inserta una persona y su paciente (el id del paciente es el de la persona, @MapsId) y devuelve ese id. */
    private Long insertPatient(String firstName, String dni) {
        jdbcTemplate.update("""
                INSERT INTO persons (first_name, last_name, dni_type_id, dni, birth_date, gender_id, nationality_id, enabled, created_at, created_by_id)
                VALUES (?, 'PshRepoTest', 1, ?, '1990-01-01', 1, 1, true, NOW(), ?)
                """, firstName, dni, AUDIT_USER_ID);
        Long personId = jdbcTemplate.queryForObject("SELECT id FROM persons WHERE dni = ?", Long.class, dni);
        jdbcTemplate.update("INSERT INTO patients (person_id, enabled, created_at, created_by_id) VALUES (?, true, NOW(), ?)",
                personId, AUDIT_USER_ID);
        return personId;
    }

    /** Inserta una consulta del paciente con su instancia viva y devuelve el id de la instancia. */
    private Long insertConsultationInstance(Long patientId) {
        jdbcTemplate.update("INSERT INTO consultations (patient_id, status, enabled, created_at, created_by_id) VALUES (?, 'WAITING_ROOM', true, NOW(), ?)",
                patientId, AUDIT_USER_ID);
        Long consultationId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbcTemplate.update("INSERT INTO consultations_instances (consultation_id, enabled, created_at, created_by_id) VALUES (?, true, NOW(), ?)",
                consultationId, AUDIT_USER_ID);
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private Long insertPrestationInstance(Long patientId, Long typeId) {
        jdbcTemplate.update("""
                INSERT INTO prestations_instances (patient_id, prestation_type_id, status, price, final_amount, full_mouth, enabled, created_at, created_by_id)
                VALUES (?, ?, 'IN_PROGRESS', 1000.00, 1000.00, false, true, NOW(), ?)
                """, patientId, typeId, AUDIT_USER_ID);
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    /** Inserta un step de catálogo y su vínculo con el tipo de prestación; devuelve el id de prestation_steps. */
    private Long insertPrestationStep(Long typeId, String stepName, int position) {
        jdbcTemplate.update("INSERT INTO steps (name, label, enabled, created_at, created_by_id) VALUES (?, ?, true, NOW(), ?)",
                stepName, stepName, AUDIT_USER_ID);
        Long stepId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbcTemplate.update("""
                INSERT INTO prestation_steps (prestation_id, step_id, position, required, enabled, created_at, created_by_id)
                VALUES (?, ?, ?, true, true, NOW(), ?)
                """, typeId, stepId, position, AUDIT_USER_ID);
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private Long insertStepInstance(Long prestationInstanceId, Long prestationStepId) {
        jdbcTemplate.update("""
                INSERT INTO prestations_steps_instances (prestation_instance_id, prestation_step_id, status, enabled, created_at, created_by_id)
                VALUES (?, ?, 'IN_PROGRESS', true, NOW(), ?)
                """, prestationInstanceId, prestationStepId, AUDIT_USER_ID);
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private Long insertHistory(Long stepInstanceId, Long consultationInstanceId, String status, boolean enabled) {
        jdbcTemplate.update("""
                INSERT INTO prestations_steps_instances_history (prestation_step_instance_id, consultation_instance_id, status, enabled, created_at, created_by_id)
                VALUES (?, ?, ?, ?, ?, ?)
                """, stepInstanceId, consultationInstanceId, status, enabled, LocalDateTime.now(), AUDIT_USER_ID);
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    // ─── Tests ────────────────────────────────────────────────────────────────

    /**
     * CASO: el step 70 tiene una fila deshabilitada de la consulta 4, una viva de la 4 y una deshabilitada de la 3;
     * otro step tiene una fila deshabilitada de la 4.
     * Regla: D-28 — la corrección lee las filas que @Where oculta, solo las de esta consulta y de los steps pedidos.
     * Validación: devuelve exactamente la fila deshabilitada de la consulta 4 del step 70.
     */
    @Test
    void findDisabledByConsultationInstanceIdAndPrestationStepInstanceIdIn_returnsOnlyDisabledOfThatConsultation() {
        Long expectedId = insertHistory(step70Id, consultation4Id, "FINISHED", false);
        insertHistory(step70Id, consultation4Id, "IN_PROGRESS", true);
        insertHistory(step70Id, consultation3Id, "IN_PROGRESS", false);
        insertHistory(otherStepId, consultation4Id, "FINISHED", false);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM prestations_steps_instances_history WHERE prestation_step_instance_id = ? AND enabled = false", Integer.class, step70Id))
                .as("Precondición: el step 70 tiene dos filas deshabilitadas (consultas 3 y 4)").isEqualTo(2);
        em.clear();

        List<PrestationStepInstanceHistory> result = repository
                .findDisabledByConsultationInstanceIdAndPrestationStepInstanceIdIn(consultation4Id, List.of(step70Id));

        assertThat(result).extracting(PrestationStepInstanceHistory::getId).containsExactly(expectedId);
        assertThat(result.get(0).getEnabled()).isFalse();
    }

    /**
     * CASO: el step 70 tiene una fila viva de la consulta 3, una viva de la 4 y una deshabilitada de la 4.
     * Regla: ADR-0032 — @Where oculta las filas deshabilitadas a todo lector normal.
     * Validación: devuelve exactamente las dos filas vivas, sin la deshabilitada.
     */
    @Test
    void findByPrestationStepInstanceIdIn_returnsLiveRowsOfAllConsultationsAndHidesDisabled() {
        Long live3Id = insertHistory(step70Id, consultation3Id, "IN_PROGRESS", true);
        Long live4Id = insertHistory(step70Id, consultation4Id, "FINISHED", true);
        Long disabled4Id = insertHistory(step70Id, consultation4Id, "OMITTED", false);
        em.clear();

        List<PrestationStepInstanceHistory> result = repository.findByPrestationStepInstanceIdIn(List.of(step70Id));

        assertThat(result).extracting(PrestationStepInstanceHistory::getId)
                .containsExactlyInAnyOrder(live3Id, live4Id)
                .doesNotContain(disabled4Id);
    }

    /**
     * CASO: colección de ids de step vacía, consultation_instance_id válido y una fila deshabilitada de esa consulta.
     * Regla: sin ids no hay nada que buscar.
     * Validación: devuelve una lista vacía y no lanza excepción (se pone rojo si la consulta nativa falla con IN () vacío).
     */
    @Test
    void findDisabledByConsultationInstanceIdAndPrestationStepInstanceIdIn_emptyCollection_returnsEmpty() {
        insertHistory(step70Id, consultation4Id, "FINISHED", false);
        em.clear();

        List<PrestationStepInstanceHistory> result = repository
                .findDisabledByConsultationInstanceIdAndPrestationStepInstanceIdIn(consultation4Id, List.of());

        assertThat(result).isEmpty();
    }

    /**
     * CASO: colección de ids de step vacía, con una fila viva en la base.
     * Regla: sin ids no hay nada que buscar.
     * Validación: devuelve una lista vacía y no lanza excepción (se pone rojo si falla con IN () vacío).
     */
    @Test
    void findByPrestationStepInstanceIdIn_emptyCollection_returnsEmpty() {
        insertHistory(step70Id, consultation4Id, "IN_PROGRESS", true);
        em.clear();

        List<PrestationStepInstanceHistory> result = repository.findByPrestationStepInstanceIdIn(List.of());

        assertThat(result).isEmpty();
    }

    /**
     * CASO: el step 70 tiene una fila viva de la consulta 3 y el otro step una fila viva de la consulta 4 (dos
     * instancias de consulta distintas), leídas con el persistence context limpio y Hibernate Statistics.
     * Regla: D-03 — el use case lee row.getConsultationInstance().getCreatedAt() de cada fila para medir la ventana;
     * la consulta trae la instancia con JOIN FETCH y no dispara una sentencia por fila.
     * Validación: la cantidad de sentencias con 2 filas (2 instancias distintas) es igual a la de 1 fila, y cada fila
     * tiene su consultationInstance inicializada con createdAt legible.
     */
    @Test
    void findByPrestationStepInstanceIdIn_loadsConsultationInstanceWithoutExtraQueries() {
        insertHistory(step70Id, consultation3Id, "IN_PROGRESS", true);
        insertHistory(otherStepId, consultation4Id, "IN_PROGRESS", true);
        em.flush();
        em.clear();
        Statistics statistics = em.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);

        statistics.clear();
        List<PrestationStepInstanceHistory> oneRow = repository.findByPrestationStepInstanceIdIn(List.of(step70Id));
        oneRow.forEach(row -> assertThat(row.getConsultationInstance().getCreatedAt()).isNotNull());
        long statementsWithOneRow = statistics.getPrepareStatementCount();
        em.clear();

        statistics.clear();
        List<PrestationStepInstanceHistory> twoRows = repository.findByPrestationStepInstanceIdIn(List.of(step70Id, otherStepId));
        twoRows.forEach(row -> assertThat(row.getConsultationInstance().getCreatedAt()).isNotNull());
        long statementsWithTwoRows = statistics.getPrepareStatementCount();

        assertThat(oneRow).hasSize(1);
        assertThat(twoRows).hasSize(2);
        assertThat(twoRows).allSatisfy(row -> assertThat(Hibernate.isInitialized(row.getConsultationInstance())).isTrue());
        assertThat(statementsWithTwoRows).as("Sentencias con 2 filas igual a las de 1 fila").isEqualTo(statementsWithOneRow);
    }
}
