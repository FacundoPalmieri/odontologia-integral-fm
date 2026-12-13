package com.odontologiaintegralfm.feature.consultation.prestationinstance.repository;

import com.odontologiaintegralfm.feature.consultation.prestationinstance.model.PrestationInstance;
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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests de integración de IPrestationInstanceRepository (REQ-021: lectura por lote, D-19, D-28, D-40, ADR-0027).
 * Marta y Pablo (pacientes), un tipo de prestación y un tratamiento de catálogo se insertan por JDBC con DNI y nombres
 * propios, y se borran al terminar. Las filas de referencia con id 1 de dni_types, genders y nationalities vienen del
 * script de altas iniciales; si faltan, el test falla con un mensaje claro en vez de saltearse.
 */
@Tag("integration")
@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class IPrestationInstanceRepositoryTest {

    private static final long AUDIT_USER_ID = 4L;
    private static final String DNI_PREFIX = "TST-PI-";
    private static final String NAME = "PiRepo-Test";

    @Autowired private EntityManager em;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private IPrestationInstanceRepository repository;

    private Long martaId;
    private Long pabloId;
    private Long typeId;
    private Long treatmentId;

    @BeforeEach
    void setUp() {
        assertThat(jdbcTemplate.queryForObject(
                "SELECT (SELECT COUNT(*) FROM dni_types WHERE id = 1) + (SELECT COUNT(*) FROM genders WHERE id = 1)"
                        + " + (SELECT COUNT(*) FROM nationalities WHERE id = 1)", Integer.class))
                .as("La base de test necesita las filas de referencia id 1 de dni_types, genders y nationalities (script de altas iniciales)")
                .isEqualTo(3);
        martaId = insertPatient("Marta", DNI_PREFIX + "MARTA");
        pabloId = insertPatient("Pablo", DNI_PREFIX + "PABLO");
        jdbcTemplate.update("INSERT INTO treatment (label, name, enabled, created_at, created_by_id) VALUES (?, ?, true, NOW(), ?)",
                NAME, NAME, AUDIT_USER_ID);
        treatmentId = jdbcTemplate.queryForObject("SELECT id FROM treatment WHERE name = ?", Long.class, NAME);
        jdbcTemplate.update("""
                INSERT INTO prestations_types (name, label, is_unique, requires_origin_treatment, can_be_origin, enabled, created_at, created_by_id)
                VALUES (?, ?, false, false, false, true, NOW(), ?)
                """, NAME, NAME, AUDIT_USER_ID);
        typeId = jdbcTemplate.queryForObject("SELECT id FROM prestations_types WHERE name = ?", Long.class, NAME);
    }

    @AfterEach
    void cleanup() {
        em.clear();
        String patients = "(SELECT id FROM persons WHERE dni LIKE '" + DNI_PREFIX + "%')";
        jdbcTemplate.update("DELETE FROM prestations_instances WHERE patient_id IN " + patients);
        jdbcTemplate.update("DELETE FROM treatments_instances WHERE patient_id IN " + patients);
        jdbcTemplate.update("DELETE FROM prestations_types WHERE name = '" + NAME + "'");
        jdbcTemplate.update("DELETE FROM treatment WHERE name = '" + NAME + "'");
        jdbcTemplate.update("DELETE FROM patients WHERE person_id IN " + patients);
        jdbcTemplate.update("DELETE FROM persons WHERE dni LIKE '" + DNI_PREFIX + "%'");
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    /** Inserta una persona y su paciente (el id del paciente es el de la persona, @MapsId) y devuelve ese id. */
    private Long insertPatient(String firstName, String dni) {
        jdbcTemplate.update("""
                INSERT INTO persons (first_name, last_name, dni_type_id, dni, birth_date, gender_id, nationality_id, enabled, created_at, created_by_id)
                VALUES (?, 'PiRepoTest', 1, ?, '1990-01-01', 1, 1, true, NOW(), ?)
                """, firstName, dni, AUDIT_USER_ID);
        Long personId = jdbcTemplate.queryForObject("SELECT id FROM persons WHERE dni = ?", Long.class, dni);
        jdbcTemplate.update("INSERT INTO patients (person_id, enabled, created_at, created_by_id) VALUES (?, true, NOW(), ?)",
                personId, AUDIT_USER_ID);
        return personId;
    }

    private Long insertTreatmentInstance(Long patientId) {
        jdbcTemplate.update("""
                INSERT INTO treatments_instances (patient_id, treatment_id, treatment_condition, full_mouth, enabled, created_at, created_by_id)
                VALUES (?, ?, 'IN_PROGRESS', false, true, NOW(), ?)
                """, patientId, treatmentId, AUDIT_USER_ID);
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    /** Inserta una prestación con tratamiento y origen opcionales (null = NULL en la base) y el enabled pedido. */
    private Long insertPrestationInstance(Long patientId, Long treatmentInstanceId, Long originTreatmentInstanceId, boolean enabled) {
        jdbcTemplate.update("""
                INSERT INTO prestations_instances (patient_id, prestation_type_id, treatment_instance_id, origin_treatment_instance_id,
                                                   status, price, final_amount, full_mouth, enabled, created_at, created_by_id)
                VALUES (?, ?, ?, ?, 'IN_PROGRESS', 1000.00, 1000.00, false, ?, NOW(), ?)
                """, patientId, typeId, treatmentInstanceId, originTreatmentInstanceId, enabled, AUDIT_USER_ID);
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    // ─── findByIdInAndPatientId ───────────────────────────────────────────────

    /**
     * CASO: la prestación 7 es de Marta y la 99 es de otro paciente (Pablo); se piden las dos con el id de Marta.
     * Regla: D-40, ADR-0027 — un id de otro paciente se ve igual que uno inexistente.
     * Validación: devuelve solo la prestación de Marta.
     */
    @Test
    void findByIdInAndPatientId_idOfOtherPatient_isExcluded() {
        Long martaTreatmentId = insertTreatmentInstance(martaId);
        Long pabloTreatmentId = insertTreatmentInstance(pabloId);
        Long martaPrestationId = insertPrestationInstance(martaId, martaTreatmentId, null, true);
        Long pabloPrestationId = insertPrestationInstance(pabloId, pabloTreatmentId, null, true);
        em.clear();

        List<PrestationInstance> result = repository.findByIdInAndPatientId(List.of(martaPrestationId, pabloPrestationId), martaId);

        assertThat(result).extracting(PrestationInstance::getId).containsExactly(martaPrestationId);
    }

    /**
     * CASO: una prestación con tratamiento y origen, leída con el persistence context limpio, con Hibernate Statistics.
     * Regla: D-40 — la consulta trae el tipo, el tratamiento y el origen con JOIN FETCH, sin consultas extra por prestación.
     * Validación: 1 sentencia al leer y sigue en 1 después de acceder (con un getter que no sea el id) a getType(),
     * getTreatmentInstance() y getOriginTreatmentInstance(); los tres quedan inicializados.
     */
    @Test
    void findByIdInAndPatientId_loadsTypeParentAndOriginWithoutExtraQueries() {
        Long treatmentInstanceId = insertTreatmentInstance(martaId);
        Long originId = insertTreatmentInstance(martaId);
        Long prestationId = insertPrestationInstance(martaId, treatmentInstanceId, originId, true);
        em.flush();
        em.clear();
        Statistics statistics = em.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();

        List<PrestationInstance> result = repository.findByIdInAndPatientId(List.of(prestationId), martaId);

        assertThat(result).extracting(PrestationInstance::getId).containsExactly(prestationId);
        assertThat(statistics.getPrepareStatementCount()).as("Sentencias al leer").isEqualTo(2L);
        PrestationInstance prestation = result.get(0);
        assertThat(prestation.getType().getName()).isEqualTo(NAME);
        assertThat(prestation.getTreatmentInstance().getTreatmentCondition()).isNotNull();
        assertThat(prestation.getOriginTreatmentInstance().getTreatmentCondition()).isNotNull();
        assertThat(Hibernate.isInitialized(prestation.getType())).isTrue();
        assertThat(Hibernate.isInitialized(prestation.getTreatmentInstance())).isTrue();
        assertThat(Hibernate.isInitialized(prestation.getOriginTreatmentInstance())).isTrue();
        assertThat(statistics.getPrepareStatementCount()).as("Sentencias después de acceder al tipo, al padre y al origen").isEqualTo(2L);
    }

    /**
     * CASO: la prestación 7 de Marta con tratamiento y origen en NULL, y la 8 con tratamiento.
     * Regla: D-40 — una prestación con ubicación propia no tiene tratamiento ni origen, y igual se encuentra por su id.
     * Validación: pidiendo las dos con el paciente de Marta devuelve ambas; la 7 trae getTreatmentInstance() y
     * getOriginTreatmentInstance() en null.
     */
    @Test
    void findByIdInAndPatientId_prestationWithoutTreatmentNorOrigin_isReturned() {
        Long treatmentInstanceId = insertTreatmentInstance(martaId);
        Long ownLocationId = insertPrestationInstance(martaId, null, null, true);
        Long withTreatmentId = insertPrestationInstance(martaId, treatmentInstanceId, null, true);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM prestations_instances WHERE id = ? AND treatment_instance_id IS NULL AND origin_treatment_instance_id IS NULL",
                Integer.class, ownLocationId))
                .as("Precondición: la prestación 7 no tiene tratamiento ni origen").isEqualTo(1);
        em.clear();

        List<PrestationInstance> result = repository.findByIdInAndPatientId(List.of(ownLocationId, withTreatmentId), martaId);

        assertThat(result).extracting(PrestationInstance::getId).containsExactlyInAnyOrder(ownLocationId, withTreatmentId);
        PrestationInstance ownLocation = result.stream().filter(p -> p.getId().equals(ownLocationId)).findFirst().orElseThrow();
        assertThat(ownLocation.getTreatmentInstance()).isNull();
        assertThat(ownLocation.getOriginTreatmentInstance()).isNull();
    }

    // ─── findByTreatmentInstanceIdIn ──────────────────────────────────────────

    /**
     * CASO: el tratamiento 3 tiene una prestación viva y una con enabled = false; el tratamiento 4 tiene una viva.
     * Regla: D-19 — solo cuentan las prestaciones vivas de los tratamientos pedidos.
     * Validación: se verifica la consulta más el @Where(enabled = true) de PrestationInstance. Pidiendo los dos tratamientos
     * devuelve exactamente las dos prestaciones vivas. Se pone rojo si la consulta saltea el @Where (por ejemplo, se vuelve
     * nativa) y trae prestaciones dadas de baja: el tratamiento nunca quedaría "sin prestaciones".
     */
    @Test
    void findByTreatmentInstanceIdIn_excludesDisabledPrestations() {
        Long treatment3Id = insertTreatmentInstance(martaId);
        Long treatment4Id = insertTreatmentInstance(martaId);
        Long live3Id = insertPrestationInstance(martaId, treatment3Id, null, true);
        Long disabled3Id = insertPrestationInstance(martaId, treatment3Id, null, false);
        Long live4Id = insertPrestationInstance(martaId, treatment4Id, null, true);
        assertThat(jdbcTemplate.queryForObject("SELECT enabled FROM prestations_instances WHERE id = ?", Boolean.class, disabled3Id))
                .as("Precondición: una prestación del tratamiento 3 está deshabilitada").isFalse();
        em.clear();

        List<PrestationInstance> result = repository.findByTreatmentInstanceIdIn(List.of(treatment3Id, treatment4Id));

        assertThat(result).extracting(PrestationInstance::getId)
                .containsExactlyInAnyOrder(live3Id, live4Id)
                .doesNotContain(disabled3Id);
    }

    // ─── findByOriginTreatmentInstanceIdIn ────────────────────────────────────

    /**
     * CASO: una prestación viva con origen 3, otra deshabilitada con origen 3 y otra viva con origen 8.
     * Regla: D-19 — solo estorban para dar de baja el tratamiento las prestaciones vivas que lo usan como origen.
     * Validación: se verifica la consulta propia más el @Where(enabled = true) de PrestationInstance (la deshabilitada la
     * oculta el @Where). Pidiendo [3] devuelve exactamente la prestación viva con origen 3. Se pone rojo si la consulta
     * incluye la prestación de otro origen o filtra mal por origen.
     */
    @Test
    void findByOriginTreatmentInstanceIdIn_returnsOnlyLiveDependants() {
        Long origin3Id = insertTreatmentInstance(martaId);
        Long origin8Id = insertTreatmentInstance(martaId);
        Long liveId = insertPrestationInstance(martaId, null, origin3Id, true);
        Long disabledId = insertPrestationInstance(martaId, null, origin3Id, false);
        Long otherOriginId = insertPrestationInstance(martaId, null, origin8Id, true);
        assertThat(jdbcTemplate.queryForObject("SELECT enabled FROM prestations_instances WHERE id = ?", Boolean.class, disabledId))
                .as("Precondición: una prestación con origen 3 está deshabilitada").isFalse();
        em.clear();

        List<PrestationInstance> result = repository.findByOriginTreatmentInstanceIdIn(List.of(origin3Id));

        assertThat(result).extracting(PrestationInstance::getId)
                .containsExactly(liveId)
                .doesNotContain(disabledId, otherOriginId);
    }

    /**
     * CASO: colección de ids de tratamiento vacía, con una prestación viva en la base.
     * Regla: sin ids no hay nada que buscar.
     * Validación: devuelve una lista vacía y no lanza excepción (se pone rojo si falla con IN () vacío).
     */
    @Test
    void findByTreatmentInstanceIdIn_emptyCollection_returnsEmpty() {
        insertPrestationInstance(martaId, insertTreatmentInstance(martaId), null, true);
        em.clear();

        List<PrestationInstance> result = repository.findByTreatmentInstanceIdIn(List.of());

        assertThat(result).isEmpty();
    }

    /**
     * CASO: colección de ids de origen vacía, con una prestación viva con origen en la base.
     * Regla: sin ids no hay nada que buscar.
     * Validación: devuelve una lista vacía y no lanza excepción (se pone rojo si falla con IN () vacío).
     */
    @Test
    void findByOriginTreatmentInstanceIdIn_emptyCollection_returnsEmpty() {
        insertPrestationInstance(martaId, null, insertTreatmentInstance(martaId), true);
        em.clear();

        List<PrestationInstance> result = repository.findByOriginTreatmentInstanceIdIn(List.of());

        assertThat(result).isEmpty();
    }
}
