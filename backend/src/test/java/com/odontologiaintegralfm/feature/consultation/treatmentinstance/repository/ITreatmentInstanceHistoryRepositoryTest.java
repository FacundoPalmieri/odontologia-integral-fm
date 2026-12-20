package com.odontologiaintegralfm.feature.consultation.treatmentinstance.repository;

import com.odontologiaintegralfm.feature.consultation.treatmentinstance.model.TreatmentInstanceHistory;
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
 * Tests de integración de ITreatmentInstanceHistoryRepository (REQ-021, D-12, D-28, ADR-0020, ADR-0032).
 * Marta (paciente) y dos tratamientos suyos se insertan por JDBC con DNI y nombre propios, y se borran al terminar.
 * Las filas de referencia con id 1 de dni_types, genders y nationalities vienen del script de altas iniciales; si faltan,
 * el test falla con un mensaje claro en vez de saltearse.
 */
@Tag("integration")
@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ITreatmentInstanceHistoryRepositoryTest {

    private static final long AUDIT_USER_ID = 4L;
    private static final String DNI_PREFIX = "TST-TIH-";
    private static final String NAME = "TihRepo-Test";

    @Autowired private EntityManager em;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private ITreatmentInstanceHistoryRepository repository;

    private Long consultation3Id;
    private Long consultation4Id;
    private Long treatment3Id;
    private Long treatment8Id;

    @BeforeEach
    void setUp() {
        assertThat(jdbcTemplate.queryForObject(
                "SELECT (SELECT COUNT(*) FROM dni_types WHERE id = 1) + (SELECT COUNT(*) FROM genders WHERE id = 1)"
                        + " + (SELECT COUNT(*) FROM nationalities WHERE id = 1)", Integer.class))
                .as("La base de test necesita las filas de referencia id 1 de dni_types, genders y nationalities (script de altas iniciales)")
                .isEqualTo(3);
        Long martaId = insertPatient("Marta", DNI_PREFIX + "MARTA");
        consultation3Id = insertConsultationInstance(martaId);
        consultation4Id = insertConsultationInstance(martaId);

        jdbcTemplate.update("INSERT INTO treatment (label, name, enabled, created_at, created_by_id) VALUES (?, ?, true, NOW(), ?)",
                NAME, NAME, AUDIT_USER_ID);
        Long treatmentId = jdbcTemplate.queryForObject("SELECT id FROM treatment WHERE name = ?", Long.class, NAME);
        treatment3Id = insertTreatmentInstance(martaId, treatmentId);
        treatment8Id = insertTreatmentInstance(martaId, treatmentId);
    }

    @AfterEach
    void cleanup() {
        em.clear();
        String patients = "(SELECT id FROM persons WHERE dni LIKE '" + DNI_PREFIX + "%')";
        jdbcTemplate.update("DELETE FROM treatments_instances_history WHERE consultation_instance_id IN "
                + "(SELECT ci.id FROM consultations_instances ci WHERE ci.consultation_id IN (SELECT id FROM consultations WHERE patient_id IN " + patients + "))");
        jdbcTemplate.update("DELETE FROM treatments_instances WHERE patient_id IN " + patients);
        jdbcTemplate.update("DELETE FROM treatment WHERE name = '" + NAME + "'");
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
                VALUES (?, 'TihRepoTest', 1, ?, '1990-01-01', 1, 1, true, NOW(), ?)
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

    private Long insertTreatmentInstance(Long patientId, Long treatmentId) {
        jdbcTemplate.update("""
                INSERT INTO treatments_instances (patient_id, treatment_id, treatment_condition, full_mouth, enabled, created_at, created_by_id)
                VALUES (?, ?, 'IN_PROGRESS', false, true, NOW(), ?)
                """, patientId, treatmentId, AUDIT_USER_ID);
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private Long insertHistory(Long treatmentInstanceId, Long consultationInstanceId, String condition, boolean enabled) {
        jdbcTemplate.update("""
                INSERT INTO treatments_instances_history (treatment_instance_id, consultation_instance_id, treatment_condition, enabled, created_at, created_by_id)
                VALUES (?, ?, ?, ?, ?, ?)
                """, treatmentInstanceId, consultationInstanceId, condition, enabled, LocalDateTime.now(), AUDIT_USER_ID);
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    // ─── Tests ────────────────────────────────────────────────────────────────

    /**
     * CASO: el tratamiento 3 tiene una fila deshabilitada de la consulta 4, una viva de la 4 y una deshabilitada de la 3;
     * el tratamiento 8 tiene una fila deshabilitada de la 4.
     * Regla: D-28 — la corrección lee las filas que @Where oculta, solo las de esta consulta y de los tratamientos pedidos.
     * Validación: devuelve exactamente la fila deshabilitada de la consulta 4 del tratamiento 3.
     */
    @Test
    void findDisabledByConsultationInstanceIdAndTreatmentInstanceIdIn_returnsOnlyDisabledOfThatConsultation() {
        Long expectedId = insertHistory(treatment3Id, consultation4Id, "IN_PROGRESS", false);
        insertHistory(treatment3Id, consultation4Id, "FINISHED", true);
        insertHistory(treatment3Id, consultation3Id, "REQUIRED", false);
        insertHistory(treatment8Id, consultation4Id, "IN_PROGRESS", false);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM treatments_instances_history WHERE treatment_instance_id = ? AND enabled = false", Integer.class, treatment3Id))
                .as("Precondición: el tratamiento 3 tiene dos filas deshabilitadas (consultas 3 y 4)").isEqualTo(2);
        em.clear();

        List<TreatmentInstanceHistory> result = repository
                .findDisabledByConsultationInstanceIdAndTreatmentInstanceIdIn(consultation4Id, List.of(treatment3Id));

        assertThat(result).extracting(TreatmentInstanceHistory::getId).containsExactly(expectedId);
        assertThat(result.get(0).getEnabled()).isFalse();
    }

    /**
     * CASO: el tratamiento 3 tiene una fila viva de la consulta 3, una viva de la 4 y una deshabilitada de la 4.
     * Regla: ADR-0032 — @Where oculta las filas deshabilitadas a todo lector normal.
     * Validación: devuelve exactamente las dos filas vivas, sin la deshabilitada.
     */
    @Test
    void findByTreatmentInstanceIdIn_returnsLiveRowsOfAllConsultationsAndHidesDisabled() {
        Long live3Id = insertHistory(treatment3Id, consultation3Id, "REQUIRED", true);
        Long live4Id = insertHistory(treatment3Id, consultation4Id, "IN_PROGRESS", true);
        Long disabled4Id = insertHistory(treatment3Id, consultation4Id, "FINISHED", false);
        em.clear();

        List<TreatmentInstanceHistory> result = repository.findByTreatmentInstanceIdIn(List.of(treatment3Id));

        assertThat(result).extracting(TreatmentInstanceHistory::getId)
                .containsExactlyInAnyOrder(live3Id, live4Id)
                .doesNotContain(disabled4Id);
    }

    /**
     * CASO: colección de ids de tratamiento vacía, consultation_instance_id válido y una fila deshabilitada de esa consulta.
     * Regla: sin ids no hay nada que buscar.
     * Validación: devuelve una lista vacía y no lanza excepción (se pone rojo si la consulta nativa falla con IN () vacío).
     */
    @Test
    void findDisabledByConsultationInstanceIdAndTreatmentInstanceIdIn_emptyCollection_returnsEmpty() {
        insertHistory(treatment3Id, consultation4Id, "IN_PROGRESS", false);
        em.clear();

        List<TreatmentInstanceHistory> result = repository
                .findDisabledByConsultationInstanceIdAndTreatmentInstanceIdIn(consultation4Id, List.of());

        assertThat(result).isEmpty();
    }

    /**
     * CASO: colección de ids de tratamiento vacía, con una fila viva en la base.
     * Regla: sin ids no hay nada que buscar.
     * Validación: devuelve una lista vacía y no lanza excepción (se pone rojo si falla con IN () vacío).
     */
    @Test
    void findByTreatmentInstanceIdIn_emptyCollection_returnsEmpty() {
        insertHistory(treatment3Id, consultation4Id, "IN_PROGRESS", true);
        em.clear();

        List<TreatmentInstanceHistory> result = repository.findByTreatmentInstanceIdIn(List.of());

        assertThat(result).isEmpty();
    }

    /**
     * CASO: el tratamiento 3 tiene una fila viva de la consulta 3 y el tratamiento 8 una fila viva de la consulta 4
     * (dos instancias de consulta distintas), leídas con el persistence context limpio y Hibernate Statistics.
     * Regla: D-03 — el use case lee row.getConsultationInstance().getCreatedAt() de cada fila para medir la ventana;
     * la consulta trae la instancia con JOIN FETCH y no dispara una sentencia por fila.
     * Validación: la cantidad de sentencias con 2 filas (2 instancias distintas) es igual a la de 1 fila, y cada fila
     * tiene su consultationInstance inicializada con createdAt legible.
     */
    @Test
    void findByTreatmentInstanceIdIn_loadsConsultationInstanceWithoutExtraQueries() {
        insertHistory(treatment3Id, consultation3Id, "REQUIRED", true);
        insertHistory(treatment8Id, consultation4Id, "REQUIRED", true);
        em.flush();
        em.clear();
        Statistics statistics = em.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);

        statistics.clear();
        List<TreatmentInstanceHistory> oneRow = repository.findByTreatmentInstanceIdIn(List.of(treatment3Id));
        oneRow.forEach(row -> assertThat(row.getConsultationInstance().getCreatedAt()).isNotNull());
        long statementsWithOneRow = statistics.getPrepareStatementCount();
        em.clear();

        statistics.clear();
        List<TreatmentInstanceHistory> twoRows = repository.findByTreatmentInstanceIdIn(List.of(treatment3Id, treatment8Id));
        twoRows.forEach(row -> assertThat(row.getConsultationInstance().getCreatedAt()).isNotNull());
        long statementsWithTwoRows = statistics.getPrepareStatementCount();

        assertThat(oneRow).hasSize(1);
        assertThat(twoRows).hasSize(2);
        assertThat(twoRows).allSatisfy(row -> assertThat(Hibernate.isInitialized(row.getConsultationInstance())).isTrue());
        assertThat(statementsWithTwoRows).as("Sentencias con 2 filas igual a las de 1 fila").isEqualTo(statementsWithOneRow);
    }
}
