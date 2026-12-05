import { Component, ChangeDetectionStrategy, input, output, computed } from "@angular/core";
import { PatientDto } from "../../../data/dtos/patient.dto";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { ZardAvatarComponent } from "@/shared/components/avatar/avatar.component";
import { ZardDropdownImports } from "@/shared/components/dropdown/dropdown.imports";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { lucideEllipsis, lucideFileSearch, lucideMail, lucidePhone, lucidePlus, lucideShieldPlus, lucideStethoscope } from "@ng-icons/lucide";

@Component({
  viewProviders: [provideIcons({ lucideEllipsis, lucideFileSearch, lucideMail, lucidePhone, lucidePlus, lucideShieldPlus, lucideStethoscope })],
  selector: "app-patient-card",
  templateUrl: "./patient-card.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    ZardAvatarComponent,
    NgIcon,
    ...ZardDropdownImports,
    ZardButtonComponent,
  ],
})
export class PatientCardComponent {
  readonly patient = input.required<PatientDto>();

  readonly initials = computed(() => ((this.patient().person.firstName?.[0] ?? "") + (this.patient().person.lastName?.[0] ?? "")).toUpperCase());
  readonly viewProfile = output<PatientDto>();
  readonly clinicalState = output<PatientDto>();
}
