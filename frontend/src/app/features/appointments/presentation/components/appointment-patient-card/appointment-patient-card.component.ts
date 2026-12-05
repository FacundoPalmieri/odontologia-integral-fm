import { Component, ChangeDetectionStrategy, effect, inject, input, output, computed } from "@angular/core";
import { CommonModule } from "@angular/common";
import { AppointmentActionsMenuComponent } from "../appointment-actions-menu/appointment-actions-menu.component";

import { AvatarService } from "../../../../../shared/services/avatar.service";
import { APPOINTMENT_STATUS_CLASS } from "../../../utils/appointment-status";
import { ZardAvatarComponent } from "@/shared/components/avatar/avatar.component";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { lucideClock } from "@ng-icons/lucide";

@Component({
  viewProviders: [provideIcons({ lucideClock })],
  selector: "app-appointment-patient-card",
  templateUrl: "./appointment-patient-card.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    CommonModule,
    AppointmentActionsMenuComponent,
    ZardAvatarComponent,
    NgIcon,
  ],
})
export class AppointmentPatientCardComponent {
  readonly statusClass = APPOINTMENT_STATUS_CLASS;
  readonly avatars = inject(AvatarService);
  readonly appointment = input.required<any>();
  readonly actionPerformed = output<void>();
  readonly initials = computed(() => ((this.appointment().firstName?.[0] ?? "") + (this.appointment().lastName?.[0] ?? "")).toUpperCase());

  constructor() {
    effect(() => this.avatars.load([this.appointment().patientId]));
  }
}
