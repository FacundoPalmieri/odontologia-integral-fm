import { Component, inject } from "@angular/core";

import { ReactiveFormsModule, FormControl, Validators } from "@angular/forms";
import { DIALOG_DATA } from "@/shared/services/dialog.service";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { DialogCloseDirective } from "@/shared/directives/dialog-close.directive";
import { ZardFieldImports } from "@/shared/components/field/field.imports";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { ZardInputComponent } from "@/shared/components/input/input.component";
import { lucideCalendarX } from "@ng-icons/lucide";

export interface CancelAllAppointmentsDialogData {
  date: Date;
  dentistId: number;
}

@Component({
  viewProviders: [provideIcons({ lucideCalendarX })],
  selector: "app-cancel-all-appointments-dialog",
  standalone: true,
  imports: [
    ReactiveFormsModule,
    DialogCloseDirective,
    NgIcon,
    ZardInputComponent,
    ...ZardFieldImports,
    ZardButtonComponent,
  ],
  templateUrl: "./cancel-all-appointments-dialog.component.html",
})
export class CancelAllAppointmentsDialog {
  data: CancelAllAppointmentsDialogData = inject(DIALOG_DATA);
  observationControl = new FormControl("", [Validators.required]);

  getFormattedDate(): string {
    return this.data.date.toLocaleDateString("es-ES", {
      weekday: "long",
      day: "numeric",
      month: "long",
      year: "numeric",
    });
  }
}
