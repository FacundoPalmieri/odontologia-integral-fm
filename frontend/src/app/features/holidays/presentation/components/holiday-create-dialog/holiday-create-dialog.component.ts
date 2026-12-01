import { Component, inject, signal } from "@angular/core";
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from "@angular/forms";
import { HolidayTypeFactory } from "../../../../../features/holidays/utils/factories/holiday-type.factory";
import { HolidayInterface, HolidayTypeInterface } from "../../../data/interfaces/holiday.interface";
import { ZardDialogRef } from "@/shared/components/dialog/dialog-ref";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { ZardDatePickerComponent } from "@/shared/components/date-picker/date-picker.component";
import { DialogCloseDirective } from "@/shared/directives/dialog-close.directive";
import { ZardFieldImports } from "@/shared/components/field/field.imports";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { ZardInputComponent } from "@/shared/components/input/input.component";
import { ZardSelectImports } from "@/shared/components/select/select.imports";
import { lucideCalendarX } from "@ng-icons/lucide";

@Component({
  viewProviders: [provideIcons({ lucideCalendarX })],
  selector: "app-holiday-create-dialog",
  templateUrl: "./holiday-create-dialog.component.html",
  standalone: true,
  imports: [
    ReactiveFormsModule,
    DialogCloseDirective,
    ...ZardSelectImports,
    NgIcon,
    ZardInputComponent,
    ZardDatePickerComponent,
    ...ZardFieldImports,
    ZardButtonComponent,
  ],
})
export class HolidayCreateDialogComponent {
  private readonly dialogRef = inject(
    ZardDialogRef<HolidayCreateDialogComponent>,
  );

  holidayForm: FormGroup = new FormGroup({});
  holidaysTypes = signal<HolidayTypeInterface[]>(
    HolidayTypeFactory.createHolidayTypes(),
  );

  constructor() {
    this._loadForm();
  }

  private _loadForm() {
    this.holidayForm = new FormGroup({
      date: new FormControl<Date | null>(null, [Validators.required]),
      type: new FormControl<HolidayTypeInterface | null>(null, [
        Validators.required,
      ]),
      name: new FormControl<string>("", [Validators.required]),
    });
  }

  save() {
    if (this.holidayForm.valid) {
      const holiday: Omit<HolidayInterface, "id"> = {
        name: this.holidayForm.value.name,
        date: this.holidayForm.value.date,
        type: this.holidayForm.value.type,
      };

      this.dialogRef.close(holiday);
    }
  }

  cancel() {
    this.dialogRef.close();
  }

  compareHolidayTypes(
    type1: HolidayTypeInterface,
    type2: HolidayTypeInterface,
  ): boolean {
    return type1 && type2 ? type1.value === type2.value : type1 === type2;
  }
}
