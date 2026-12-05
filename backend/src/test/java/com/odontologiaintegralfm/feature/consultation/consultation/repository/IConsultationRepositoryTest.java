package com.odontologiaintegralfm.feature.consultation.consultation.repository;

import com.odontologiaintegralfm.feature.consultation.consultation.enums.ConsultationStatusType;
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

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests de integración de IConsultationRepository (REQ-021, D-02: consulta posterior en atención).
 * Marta y Pablo se insertan por JDBC (persons + patients, con DNI propios) y se borran al terminar. Las filas de
 * referencia con id 1 de dni_types, genders y nationalities vienen del script de altas iniciales; si faltan, el test
 * falla con un mensaje claro en vez de saltearse. "Posterior" es un id de consulta mayor: el id lo asigna la base en
 * orden de inserción.
 */
@Tag("integration")
@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class IConsultationRepositoryTest {

    private static final long AUDIT_USER_ID = 4L;
    private static final String DNI_PREFIX = "TST-CON-";

    @Autowired private EntityManager em;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private IConsultationRepository repository;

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
        jdbcTemplate.update("DELETE FROM consultations WHERE patient_id IN " + patients);
        jdbcTemplate.update("DELETE FROM patients WHERE person_id IN " + patients);
        jdbcTemplate.update("DELETE FROM persons WHERE dni LIKE '" + DNI_PREFIX + "%'");
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    /** Inserta una persona y su paciente (el id del paciente es el de la persona, @MapsId) y devuelve ese id. */
    private Long insertPatient(String firstName, String dni) {
        jdbcTemplate.update("""
                INSERT INTO persons (first_name, last_name, dni_type_id, dni, birth_date, gender_id, nationality_id, enabled, created_at, created_by_id)
                VALUES (?, 'ConRepoTest', 1, ?, '1990-01-01', 1, 1, true, NOW(), ?)
                """, firstName, dni, AUDIT_USER_ID);
        Long personId = jdbcTemplate.queryForObject("SELECT id FROM persons WHERE dni = ?", Long.class, dni);
        jdbcTemplate.update("INSERT INTO patients (person_id, enabled, created_at, created_by_id) VALUES (?, true, NOW(), ?)",
                personId, AUDIT_USER_ID);
        return personId;
    }

    /** Inserta una consulta del paciente con el estado pedido y devuelve su id. */
    private Long insertConsultation(Long patientId, ConsultationStatusType status) {
        jdbcTemplate.update("""
                INSERT INTO consultations (patient_id, status, enabled, created_at, created_by_id)
                VALUES (?, ?, true, NOW(), ?)
                """, patientId, status.name(), AUDIT_USER_ID);
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    // ─── existsByPatientIdAndStatusAndIdGreaterThan ───────────────────────────

    /**
     * CASO: Marta tiene la consulta 4 FINISHED y la consulta 5 IN_CONSULTATION (posterior, en atención).
     * Regla: D-02 — una consulta posterior en atención frena la corrección de la anterior.
     * Validación: existsByPatientIdAndStatusAndIdGreaterThan(Marta, IN_CONSULTATION, id de la consulta 4) devuelve true.
     */
    @Test
    void existsByPatientIdAndStatusAndIdGreaterThan_laterConsultationInConsultation_returnsTrue() {
        Long consultation4 = insertConsultation(martaId, ConsultationStatusType.FINISHED);
        Long consultation5 = insertConsultation(martaId, ConsultationStatusType.IN_CONSULTATION);
        assertThat(consultation5).as("Precondición: la consulta 5 se insertó después y tiene el id mayor").isGreaterThan(consultation4);
        em.clear();

        boolean result = repository.existsByPatientIdAndStatusAndIdGreaterThan(martaId, ConsultationStatusType.IN_CONSULTATION, consultation4);

        assertThat(result).isTrue();
    }

    /**
     * CASO: Marta tiene las consultas 4 y 5 FINISHED (la posterior ya terminó).
     * Regla: D-02 — una consulta posterior terminada no frena la corrección.
     * Validación: existsByPatientIdAndStatusAndIdGreaterThan(Marta, IN_CONSULTATION, id de la consulta 4) devuelve false.
     */
    @Test
    void existsByPatientIdAndStatusAndIdGreaterThan_laterConsultationFinished_returnsFalse() {
        Long consultation4 = insertConsultation(martaId, ConsultationStatusType.FINISHED);
        Long consultation5 = insertConsultation(martaId, ConsultationStatusType.FINISHED);
        assertThat(consultation5).as("Precondición: la consulta 5 se insertó después y tiene el id mayor").isGreaterThan(consultation4);
        em.clear();

        boolean result = repository.existsByPatientIdAndStatusAndIdGreaterThan(martaId, ConsultationStatusType.IN_CONSULTATION, consultation4);

        assertThat(result).isFalse();
    }

    /**
     * CASO: Marta tiene la consulta 3 IN_CONSULTATION (anterior) y la consulta 4 FINISHED; se pregunta con el id de la 4.
     * Regla: D-02 — solo cuentan las consultas posteriores: una anterior en atención no frena la corrección.
     * Validación: existsByPatientIdAndStatusAndIdGreaterThan(Marta, IN_CONSULTATION, id de la consulta 4) devuelve false.
     */
    @Test
    void existsByPatientIdAndStatusAndIdGreaterThan_earlierConsultationInConsultation_returnsFalse() {
        Long consultation3 = insertConsultation(martaId, ConsultationStatusType.IN_CONSULTATION);
        Long consultation4 = insertConsultation(martaId, ConsultationStatusType.FINISHED);
        assertThat(consultation3).as("Precondición: la consulta 3 se insertó antes y tiene el id menor").isLessThan(consultation4);
        em.clear();

        boolean result = repository.existsByPatientIdAndStatusAndIdGreaterThan(martaId, ConsultationStatusType.IN_CONSULTATION, consultation4);

        assertThat(result).isFalse();
    }

    /**
     * CASO: Marta solo tiene consultas FINISHED; Pablo tiene una consulta posterior IN_CONSULTATION.
     * Regla: D-02 — solo cuentan las consultas del mismo paciente.
     * Validación: existsByPatientIdAndStatusAndIdGreaterThan(Marta, IN_CONSULTATION, id de la consulta 4 de Marta)
     * devuelve false, aunque Pablo tenga una en atención con id mayor.
     */
    @Test
    void existsByPatientIdAndStatusAndIdGreaterThan_otherPatientInConsultation_returnsFalse() {
        Long consultation4 = insertConsultation(martaId, ConsultationStatusType.FINISHED);
        Long pabloConsultation = insertConsultation(pabloId, ConsultationStatusType.IN_CONSULTATION);
        assertThat(pabloConsultation).as("Precondición: la consulta de Pablo es posterior por id").isGreaterThan(consultation4);
        em.clear();

        boolean result = repository.existsByPatientIdAndStatusAndIdGreaterThan(martaId, ConsultationStatusType.IN_CONSULTATION, consultation4);

        assertThat(result).isFalse();
    }
}
