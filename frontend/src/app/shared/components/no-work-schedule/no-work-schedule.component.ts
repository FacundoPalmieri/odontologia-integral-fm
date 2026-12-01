import { Component, input } from "@angular/core";

import { NgIcon, provideIcons } from "@ng-icons/core";
import { lucideCalendarOff } from "@ng-icons/lucide";

@Component({
  viewProviders: [provideIcons({ lucideCalendarOff })],
  selector: "app-no-work-schedule",
  standalone: true,
  imports: [
    NgIcon,
  ],
  templateUrl: "./no-work-schedule.component.html",
})
export class NoWorkScheduleComponent {
  readonly message = input<string>(
    "No tienes una jornada laboral configurada. Configurá tu disponibilidad para poder utilizar el calendario y gestionar tus turnos.",
  );
}