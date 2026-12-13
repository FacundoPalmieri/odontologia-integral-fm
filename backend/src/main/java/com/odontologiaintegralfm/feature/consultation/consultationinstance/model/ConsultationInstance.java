package com.odontologiaintegralfm.feature.consultation.consultationinstance.model;

import com.odontologiaintegralfm.feature.consultation.consultation.model.Consultation;
import com.odontologiaintegralfm.shared.model.AuditableJPA;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Where;
import org.hibernate.envers.Audited;

/**
 * Entidad que representa una instancia de consulta.
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
@Table(name = "consultations_instances")
@Where(clause = "enabled = true")
@Audited
public class ConsultationInstance extends AuditableJPA {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "consultation_id", nullable = false, unique = true)
    private Consultation consultation;

    @Lob
    private String observation;

    private ConsultationInstance(Consultation consultation, String observation) {
        this.consultation = consultation;
        this.observation = observation;
    }

    public static ConsultationInstance build(Consultation consultation, String observation) {
        return new ConsultationInstance(consultation, observation);
    }

    /** Corrección de la observación de la instancia dentro de su ventana de nacimiento (D-06). */
    public void updateObservation(String observation) {
        this.observation = observation;
    }
}

