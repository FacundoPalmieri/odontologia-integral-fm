import { Component, inject } from "@angular/core";

import { ReactiveFormsModule, FormControl, Validators } from "@angular/forms";
import { AppointmentConflictInterface } from "../../../../appointments/data/interfaces/appointment.inteface";
import { DIALOG_DATA } from "@/shared/services/dialog.service";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { DialogCloseDirective } from "@/shared/directives/dialog-close.directive";
import { ZardFieldImports } from "@/shared/components/field/field.imports";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { ZardInputComponent } from "@/shared/components/input/input.component";
import { lucideBan } from "@ng-icons/lucide";

@Component({
  viewProviders: [provideIcons({ lucideBan })],
  selector: "app-cancel-appointment-dialog",
  standalone: true,
  imports: [
    ReactiveFormsModule,
    DialogCloseDirective,
    NgIcon,
    ZardInputComponent,
    ...ZardFieldImports,
    ZardButtonComponent,
  ],
  templateUrl: "./cancel-appointment-dialog.component.html",
})
export class CancelAppointmentDialog {
  data: { conflict: AppointmentConflictInterface } = inject(DIALOG_DATA);
  observationControl = new FormControl("", [Validators.required]);
}
