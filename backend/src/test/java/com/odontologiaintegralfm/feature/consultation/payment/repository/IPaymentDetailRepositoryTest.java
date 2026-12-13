package com.odontologiaintegralfm.feature.consultation.payment.repository;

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
 * Tests de integración de IPaymentDetailRepository.findPrestationInstanceIdsWithPayment (REQ-021, D-13, D-16, T-08).
 * Marta (paciente), tres prestaciones suyas y sus pagos se insertan por JDBC con DNI y nombres propios, y se borran al
 * terminar. Las filas de referencia con id 1 de dni_types, genders y nationalities vienen del script de altas iniciales;
 * si faltan, el test falla con un mensaje claro en vez de saltearse.
 */
@Tag("integration")
@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class IPaymentDetailRepositoryTest {

    private static final long AUDIT_USER_ID = 4L;
    private static final String DNI_PREFIX = "TST-PD-";
    private static final String TYPE_NAME = "PdRepo-Test";

    @Autowired private EntityManager em;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private IPaymentDetailRepository repository;

    private Long martaId;
    private Long prestation7Id;
    private Long prestation8Id;
    private Long prestation9Id;

    @BeforeEach
    void setUp() {
        assertThat(jdbcTemplate.queryForObject(
                "SELECT (SELECT COUNT(*) FROM dni_types WHERE id = 1) + (SELECT COUNT(*) FROM genders WHERE id = 1)"
                        + " + (SELECT COUNT(*) FROM nationalities WHERE id = 1)", Integer.class))
                .as("La base de test necesita las filas de referencia id 1 de dni_types, genders y nationalities (script de altas iniciales)")
                .isEqualTo(3);
        martaId = insertPatient("Marta", DNI_PREFIX + "MARTA");
        jdbcTemplate.update("""
                INSERT INTO prestations_types (name, label, is_unique, requires_origin_treatment, can_be_origin, enabled, created_at, created_by_id)
                VALUES (?, ?, false, false, false, true, NOW(), ?)
                """, TYPE_NAME, TYPE_NAME, AUDIT_USER_ID);
        Long typeId = jdbcTemplate.queryForObject("SELECT id FROM prestations_types WHERE name = ?", Long.class, TYPE_NAME);
        prestation7Id = insertPrestationInstance(martaId, typeId);
        prestation8Id = insertPrestationInstance(martaId, typeId);
        prestation9Id = insertPrestationInstance(martaId, typeId);
    }

    @AfterEach
    void cleanup() {
        em.clear();
        String patients = "(SELECT id FROM persons WHERE dni LIKE '" + DNI_PREFIX + "%')";
        jdbcTemplate.update("DELETE FROM payments_details WHERE payment_id IN (SELECT id FROM payments WHERE patient_id IN " + patients + ")");
        jdbcTemplate.update("DELETE FROM payments WHERE patient_id IN " + patients);
        jdbcTemplate.update("DELETE FROM prestations_instances WHERE patient_id IN " + patients);
        jdbcTemplate.update("DELETE FROM prestations_types WHERE name = '" + TYPE_NAME + "'");
        jdbcTemplate.update("DELETE FROM patients WHERE person_id IN " + patients);
        jdbcTemplate.update("DELETE FROM persons WHERE dni LIKE '" + DNI_PREFIX + "%'");
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    /** Inserta una persona y su paciente (el id del paciente es el de la persona, @MapsId) y devuelve ese id. */
    private Long insertPatient(String firstName, String dni) {
        jdbcTemplate.update("""
                INSERT INTO persons (first_name, last_name, dni_type_id, dni, birth_date, gender_id, nationality_id, enabled, created_at, created_by_id)
                VALUES (?, 'PdRepoTest', 1, ?, '1990-01-01', 1, 1, true, NOW(), ?)
                """, firstName, dni, AUDIT_USER_ID);
        Long personId = jdbcTemplate.queryForObject("SELECT id FROM persons WHERE dni = ?", Long.class, dni);
        jdbcTemplate.update("INSERT INTO patients (person_id, enabled, created_at, created_by_id) VALUES (?, true, NOW(), ?)",
                personId, AUDIT_USER_ID);
        return personId;
    }

    private Long insertPrestationInstance(Long patientId, Long typeId) {
        jdbcTemplate.update("""
                INSERT INTO prestations_instances (patient_id, prestation_type_id, status, price, final_amount, full_mouth, enabled, created_at, created_by_id)
                VALUES (?, ?, 'IN_PROGRESS', 1000.00, 1000.00, false, true, NOW(), ?)
                """, patientId, typeId, AUDIT_USER_ID);
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    /** Inserta un pago de Marta con un solo detalle de 100.00 sobre la prestación indicada. */
    private void insertPaymentWithDetail(Long prestationInstanceId) {
        jdbcTemplate.update("""
                INSERT INTO payments (patient_id, date, total_amount, method, enabled, created_at, created_by_id)
                VALUES (?, NOW(), 100.00, 'CASH', true, NOW(), ?)
                """, martaId, AUDIT_USER_ID);
        Long paymentId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbcTemplate.update("""
                INSERT INTO payments_details (payment_id, prestation_instance_id, amount, enabled, created_at, created_by_id)
                VALUES (?, ?, 100.00, true, NOW(), ?)
                """, paymentId, prestationInstanceId, AUDIT_USER_ID);
    }

    // ─── Tests ────────────────────────────────────────────────────────────────

    /**
     * CASO: la prestación 7 tiene dos pagos, la 8 ninguno y la 9 uno.
     * Regla: T-08 — la consulta devuelve cada prestación con pago una sola vez (DISTINCT).
     * Validación: devuelve exactamente los ids de la 7 y la 9, con 2 elementos (el 7 no se repite) y sin el de la 8.
     */
    @Test
    void findPrestationInstanceIdsWithPayment_returnsDistinctIdsOfPrestationsWithPayment() {
        insertPaymentWithDetail(prestation7Id);
        insertPaymentWithDetail(prestation7Id);
        insertPaymentWithDetail(prestation9Id);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM payments_details WHERE prestation_instance_id = ?", Integer.class, prestation7Id))
                .as("Precondición: la prestación 7 tiene dos pagos").isEqualTo(2);
        em.clear();

        List<Long> result = repository.findPrestationInstanceIdsWithPayment(List.of(prestation7Id, prestation8Id, prestation9Id));

        assertThat(result).hasSize(2).containsExactlyInAnyOrder(prestation7Id, prestation9Id).doesNotContain(prestation8Id);
    }

    /**
     * CASO: colección de ids vacía, con un pago existente en la base.
     * Regla: sin ids no hay nada que buscar.
     * Validación: devuelve una lista vacía y no lanza excepción.
     */
    @Test
    void findPrestationInstanceIdsWithPayment_emptyCollection_returnsEmpty() {
        insertPaymentWithDetail(prestation7Id);
        em.clear();

        List<Long> result = repository.findPrestationInstanceIdsWithPayment(List.of());

        assertThat(result).isEmpty();
    }
}
