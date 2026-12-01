import { ZardAvatarComponent } from "@/shared/components/avatar/avatar.component";
import { Component, ChangeDetectionStrategy, input, output } from "@angular/core";
import { FormsModule } from "@angular/forms";
import { BackButtonComponent } from "../../../../../shared/components/back-button/back-button.component";
import { ZardCardImports } from "@/shared/components/card/card.imports";
import { ZardFieldImports } from "@/shared/components/field/field.imports";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { ZardSelectImports } from "@/shared/components/select/select.imports";
import { lucideCake, lucideCalendar, lucideIdCard } from "@ng-icons/lucide";

export interface MockConsultation {
  id: number;
  date: Date;
  label: string;
}

@Component({
  viewProviders: [provideIcons({ lucideCake, lucideCalendar, lucideIdCard })],
  selector: "app-consultation-patient-header",
  templateUrl: "./consultation-patient-header.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    ZardAvatarComponent,
    FormsModule,
    BackButtonComponent,
    ...ZardCardImports,
    ...ZardSelectImports,
    NgIcon,
    ...ZardFieldImports,
  ],
})
export class ConsultationPatientHeaderComponent {
  patientName = input<string>("Paciente");
  patientDni = input<string>("—");
  patientAge = input<number | null>(null);
  avatarUrl = input<string>("img/men-avatar.webp");
  lastVisit = input<string | null>(null);
  consultations = input<MockConsultation[]>([]);
  selectedConsultation = input<MockConsultation | null>(null);

  consultationChange = output<MockConsultation>();

  onConsultationChange(consultation: MockConsultation): void {
    this.consultationChange.emit(consultation);
  }

  compareConsultations(a: MockConsultation, b: MockConsultation): boolean {
    return a?.id === b?.id;
  }
}
