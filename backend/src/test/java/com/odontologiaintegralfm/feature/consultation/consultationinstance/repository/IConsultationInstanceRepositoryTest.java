package com.odontologiaintegralfm.feature.consultation.consultationinstance.repository;

import com.odontologiaintegralfm.feature.consultation.consultationinstance.model.ConsultationInstance;
import jakarta.persistence.EntityManager;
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
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests de integración de IConsultationInstanceRepository (REQ-021: última instancia del paciente y lectura con lock).
 * Marta y Pablo se insertan por JDBC (persons + patients, con DNI propios) y se borran al terminar. Las filas de
 * referencia con id 1 de dni_types, genders y nationalities vienen del script de altas iniciales; si faltan, el test
 * falla con un mensaje claro en vez de saltearse.
 */
@Tag("integration")
@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class IConsultationInstanceRepositoryTest {

    private static final long AUDIT_USER_ID = 4L;
    private static final String DNI_PREFIX = "TST-CI-";
    private static final LocalDateTime NEWER = LocalDateTime.of(2026, 5, 20, 10, 0, 0);
    private static final LocalDateTime OLDER = LocalDateTime.of(2026, 5, 10, 10, 0, 0);

    @Autowired private EntityManager em;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private IConsultationInstanceRepository repository;

    private Long martaId;
    private Long pabloId;

    @BeforeEach
    void setUp() {
        assertThat(jdbcTemplate.queryForObject(
                "SELECT (SELECT COUNT(*) FROM dni_types WHERE id = 1) + (SELECT COUNT(*) FROM genders WHERE id = 1)"
                        + " + (SELECT COUNT(*) FROM nationalities WHERE id = 1)", Integer.class))
                .as("La base de test necesita las filas de referencia id 1 de dni_types, genders y nationalities (script de altas iniciales)")
                .isEqualTo(3);
        martaId = insertPatient("Marta", DNI_PREFIX + "MARTA");
        pabloId = insertPatient("Pablo", DNI_PREFIX + "PABLO");
    }

    @AfterEach
    void cleanup() {
        em.clear();
        String patients = "(SELECT id FROM persons WHERE dni LIKE '" + DNI_PREFIX + "%')";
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
                VALUES (?, 'CiRepoTest', 1, ?, '1990-01-01', 1, 1, true, NOW(), ?)
                """, firstName, dni, AUDIT_USER_ID);
        Long personId = jdbcTemplate.queryForObject("SELECT id FROM persons WHERE dni = ?", Long.class, dni);
        jdbcTemplate.update("INSERT INTO patients (person_id, enabled, created_at, created_by_id) VALUES (?, true, NOW(), ?)",
                personId, AUDIT_USER_ID);
        return personId;
    }

    /** Inserta una consulta del paciente y su instancia con el created_at y el enabled pedidos; devuelve el id de la instancia. */
    private Long insertConsultationInstance(Long patientId, LocalDateTime createdAt, boolean enabled) {
        jdbcTemplate.update("""
                INSERT INTO consultations (patient_id, status, enabled, created_at, created_by_id)
                VALUES (?, 'WAITING_ROOM', true, NOW(), ?)
                """, patientId, AUDIT_USER_ID);
        Long consultationId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbcTemplate.update("""
                INSERT INTO consultations_instances (consultation_id, enabled, created_at, created_by_id)
                VALUES (?, ?, ?, ?)
                """, consultationId, enabled, createdAt, AUDIT_USER_ID);
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    // ─── findFirstByConsultationPatientIdOrderByCreatedAtDescIdDesc ───────────

    /**
     * CASO: Marta con dos instancias vivas; la de mayor created_at tiene el id menor.
     * Regla: D-02 — la última instancia es la de created_at más nuevo, no la de id más alto.
     * Validación: devuelve la instancia de mayor created_at (la de id menor), no la de mayor id.
     */
    @Test
    void findFirstByConsultationPatientIdOrderByCreatedAtDescIdDesc_returnsLatestByCreatedAt() {
        Long newestId = insertConsultationInstance(martaId, NEWER, true);
        Long olderId = insertConsultationInstance(martaId, OLDER, true);
        assertThat(newestId).as("Precondición: la instancia más nueva por created_at debe tener el id menor").isLessThan(olderId);
        em.clear();

        Optional<ConsultationInstance> latest = repository.findFirstByConsultationPatientIdOrderByCreatedAtDescIdDesc(martaId);

        assertThat(latest).isPresent();
        assertThat(latest.get().getId()).isEqualTo(newestId);
    }

    /**
     * CASO: Marta con dos instancias vivas con el mismo created_at.
     * Regla: D-02 — con el mismo created_at desempata el id más alto.
     * Validación: devuelve la instancia de mayor id.
     */
    @Test
    void findFirstByConsultationPatientIdOrderByCreatedAtDescIdDesc_sameCreatedAt_returnsHigherId() {
        Long firstId = insertConsultationInstance(martaId, NEWER, true);
        Long secondId = insertConsultationInstance(martaId, NEWER, true);
        assertThat(secondId).as("Precondición: la segunda instancia insertada tiene el id mayor").isGreaterThan(firstId);
        em.clear();

        Optional<ConsultationInstance> latest = repository.findFirstByConsultationPatientIdOrderByCreatedAtDescIdDesc(martaId);

        assertThat(latest).isPresent();
        assertThat(latest.get().getId()).isEqualTo(secondId);
    }

    /**
     * CASO: la instancia más nueva de Marta está deshabilitada y Pablo tiene una instancia todavía más nueva.
     * Regla: D-02 — solo cuentan las instancias vivas del mismo paciente.
     * Validación: se verifica la consulta derivada más el @Where(enabled = true) de ConsultationInstance (la deshabilitada la
     * oculta el @Where). Devuelve la instancia viva más nueva de Marta, no la deshabilitada ni la de Pablo. Se pone rojo si
     * la consulta no filtra por paciente y cuenta la instancia de Pablo.
     */
    @Test
    void findFirstByConsultationPatientIdOrderByCreatedAtDescIdDesc_ignoresDisabledAndOtherPatients() {
        Long martaLiveId = insertConsultationInstance(martaId, OLDER, true);
        Long martaDisabledId = insertConsultationInstance(martaId, NEWER, false);
        Long pabloId2 = insertConsultationInstance(pabloId, NEWER.plusDays(5), true);
        assertThat(jdbcTemplate.queryForObject("SELECT enabled FROM consultations_instances WHERE id = ?", Boolean.class, martaDisabledId))
                .as("Precondición: la instancia más nueva de Marta está deshabilitada").isFalse();
        em.clear();

        Optional<ConsultationInstance> latest = repository.findFirstByConsultationPatientIdOrderByCreatedAtDescIdDesc(martaId);

        assertThat(latest).isPresent();
        assertThat(latest.get().getId()).isEqualTo(martaLiveId).isNotEqualTo(martaDisabledId).isNotEqualTo(pabloId2);
    }

    // ─── findByIdForUpdate ────────────────────────────────────────────────────

    /**
     * CASO: instancia de Marta con enabled = false.
     * Regla: D-41 — una instancia dada de baja no se bloquea ni se corrige.
     * Validación: se verifica la consulta con lock más el @Where(enabled = true) de ConsultationInstance. Optional.empty()
     * aunque la fila exista en la tabla. Se pone rojo si la consulta saltea el @Where (por ejemplo, se vuelve nativa) y
     * devuelve la instancia dada de baja.
     */
    @Test
    void findByIdForUpdate_disabledInstance_returnsEmpty() {
        Long disabledId = insertConsultationInstance(martaId, NEWER, false);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM consultations_instances WHERE id = ? AND enabled = false", Integer.class, disabledId))
                .as("Precondición: la instancia existe y está deshabilitada").isEqualTo(1);
        em.clear();

        Optional<ConsultationInstance> found = repository.findByIdForUpdate(disabledId);

        assertThat(found).isEmpty();
    }
}
