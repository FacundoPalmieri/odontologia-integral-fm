import { Component, inject } from "@angular/core";

import { ReactiveFormsModule, FormControl, Validators } from "@angular/forms";
import { CalendarLockDayInterface } from "../../../data/interfaces/calendar-lock.interface";
import { DIALOG_DATA } from "@/shared/services/dialog.service";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { DialogCloseDirective } from "@/shared/directives/dialog-close.directive";
import { ZardFieldImports } from "@/shared/components/field/field.imports";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { ZardInputComponent } from "@/shared/components/input/input.component";
import { lucideLockOpen } from "@ng-icons/lucide";

@Component({
  viewProviders: [provideIcons({ lucideLockOpen })],
  selector: "app-unlock-calendar-dialog",
  standalone: true,
  imports: [
    ReactiveFormsModule,
    DialogCloseDirective,
    NgIcon,
    ZardInputComponent,
    ...ZardFieldImports,
    ZardButtonComponent,
  ],
  templateUrl: "./unlock-calendar-dialog.component.html",
})
export class UnlockCalendarDialog {
  data: { calendarLock: CalendarLockDayInterface } = inject(DIALOG_DATA);
  observationControl = new FormControl("", [Validators.required]);
}
