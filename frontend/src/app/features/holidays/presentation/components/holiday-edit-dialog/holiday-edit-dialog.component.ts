import { Component, inject, signal } from "@angular/core";
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from "@angular/forms";
import { HolidayTypeFactory } from "../../../../../features/holidays/utils/factories/holiday-type.factory";
import { HolidayInterface, HolidayTypeInterface } from "../../../data/interfaces/holiday.interface";
import { DIALOG_DATA } from "@/shared/services/dialog.service";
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
  selector: "app-holiday-edit-dialog",
  templateUrl: "./holiday-edit-dialog.component.html",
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
export class HolidayEditDialogComponent {
  private readonly dialogRef = inject(ZardDialogRef<HolidayEditDialogComponent>);

  holidayForm: FormGroup = new FormGroup({});
  data: { holiday: HolidayInterface };
  holidaysTypes = signal<HolidayTypeInterface[]>(
    HolidayTypeFactory.createHolidayTypes(),
  );

  constructor() {
    this.data = inject(DIALOG_DATA);
    this._loadForm();
  }

  private _loadForm() {
    const holidayDate =
      typeof this.data.holiday.date === "string"
        ? new Date(this.data.holiday.date + "T00:00:00")
        : this.data.holiday.date;

    this.holidayForm = new FormGroup({
      id: new FormControl<number>(this.data.holiday.id, [Validators.required]),
      date: new FormControl<Date>(holidayDate, [Validators.required]),
      type: new FormControl<HolidayTypeInterface>(this.data.holiday.type, [
        Validators.required,
      ]),
      name: new FormControl<string>({ value: this.data.holiday.name, disabled: true }),
    });
  }

  save() {
    const holiday: HolidayInterface = {
      id: this.holidayForm.value.id,
      name: this.holidayForm.getRawValue().name,
      date: this.holidayForm.value.date,
      type: this.holidayForm.value.type,
    };

    this.dialogRef.close(holiday);
  }

  compareHolidayTypes(
    type1: HolidayTypeInterface,
    type2: HolidayTypeInterface,
  ): boolean {
    return type1 && type2 ? type1.value === type2.value : type1 === type2;
  }
}
