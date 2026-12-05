package com.odontologiaintegralfm.feature.consultation.treatmentinstance.repository;

import com.odontologiaintegralfm.feature.consultation.treatmentinstance.model.TreatmentInstance;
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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests de integración de ITreatmentInstanceRepository.findByIdInAndPatientId (REQ-021, D-40, ADR-0027).
 * Marta y Pablo se insertan por JDBC con DNI propios, cada uno con un tratamiento, y se borran al terminar.
 * Las filas de referencia con id 1 de dni_types, genders y nationalities vienen del script de altas iniciales; si faltan,
 * el test falla con un mensaje claro en vez de saltearse.
 */
@Tag("integration")
@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ITreatmentInstanceRepositoryTest {

    private static final long AUDIT_USER_ID = 4L;
    private static final String DNI_PREFIX = "TST-TI-";
    private static final String NAME = "TiRepo-Test";

    @Autowired private EntityManager em;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private ITreatmentInstanceRepository repository;

    private Long martaId;
    private Long martaTreatmentInstanceId;
    private Long pabloTreatmentInstanceId;

    @BeforeEach
    void setUp() {
        assertThat(jdbcTemplate.queryForObject(
                "SELECT (SELECT COUNT(*) FROM dni_types WHERE id = 1) + (SELECT COUNT(*) FROM genders WHERE id = 1)"
                        + " + (SELECT COUNT(*) FROM nationalities WHERE id = 1)", Integer.class))
                .as("La base de test necesita las filas de referencia id 1 de dni_types, genders y nationalities (script de altas iniciales)")
                .isEqualTo(3);
        martaId = insertPatient("Marta", DNI_PREFIX + "MARTA");
        Long pabloId = insertPatient("Pablo", DNI_PREFIX + "PABLO");
        jdbcTemplate.update("INSERT INTO treatment (label, name, enabled, created_at, created_by_id) VALUES (?, ?, true, NOW(), ?)",
                NAME, NAME, AUDIT_USER_ID);
        Long treatmentId = jdbcTemplate.queryForObject("SELECT id FROM treatment WHERE name = ?", Long.class, NAME);
        martaTreatmentInstanceId = insertTreatmentInstance(martaId, treatmentId);
        pabloTreatmentInstanceId = insertTreatmentInstance(pabloId, treatmentId);
    }

    @AfterEach
    void cleanup() {
        em.clear();
        String patients = "(SELECT id FROM persons WHERE dni LIKE '" + DNI_PREFIX + "%')";
        jdbcTemplate.update("DELETE FROM treatments_instances WHERE patient_id IN " + patients);
        jdbcTemplate.update("DELETE FROM treatment WHERE name = '" + NAME + "'");
        jdbcTemplate.update("DELETE FROM patients WHERE person_id IN " + patients);
        jdbcTemplate.update("DELETE FROM persons WHERE dni LIKE '" + DNI_PREFIX + "%'");
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    /** Inserta una persona y su paciente (el id del paciente es el de la persona, @MapsId) y devuelve ese id. */
    private Long insertPatient(String firstName, String dni) {
        jdbcTemplate.update("""
                INSERT INTO persons (first_name, last_name, dni_type_id, dni, birth_date, gender_id, nationality_id, enabled, created_at, created_by_id)
                VALUES (?, 'TiRepoTest', 1, ?, '1990-01-01', 1, 1, true, NOW(), ?)
                """, firstName, dni, AUDIT_USER_ID);
        Long personId = jdbcTemplate.queryForObject("SELECT id FROM persons WHERE dni = ?", Long.class, dni);
        jdbcTemplate.update("INSERT INTO patients (person_id, enabled, created_at, created_by_id) VALUES (?, true, NOW(), ?)",
                personId, AUDIT_USER_ID);
        return personId;
    }

    private Long insertTreatmentInstance(Long patientId, Long treatmentId) {
        jdbcTemplate.update("""
                INSERT INTO treatments_instances (patient_id, treatment_id, treatment_condition, full_mouth, enabled, created_at, created_by_id)
                VALUES (?, ?, 'IN_PROGRESS', false, true, NOW(), ?)
                """, patientId, treatmentId, AUDIT_USER_ID);
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    // ─── Tests ────────────────────────────────────────────────────────────────

    /**
     * CASO: el tratamiento 3 es de Marta y el 98 es de otro paciente (Pablo); se piden los dos con el id de Marta.
     * Regla: D-40, ADR-0027 — un id de otro paciente se ve igual que uno inexistente.
     * Validación: devuelve solo el tratamiento de Marta.
     */
    @Test
    void findByIdInAndPatientId_idOfOtherPatient_isExcluded() {
        em.clear();

        List<TreatmentInstance> result = repository
                .findByIdInAndPatientId(List.of(martaTreatmentInstanceId, pabloTreatmentInstanceId), martaId);

        assertThat(result).extracting(TreatmentInstance::getId).containsExactly(martaTreatmentInstanceId);
    }
}
