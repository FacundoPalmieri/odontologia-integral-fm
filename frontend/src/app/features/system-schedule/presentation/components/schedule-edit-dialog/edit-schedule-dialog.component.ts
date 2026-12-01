import { Component, inject } from "@angular/core";
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from "@angular/forms";
import { SystemScheduleInterface } from "../../../data/interfaces/system-schedule.interface";
import { SystemScheduleUpdateDto } from "../../../data/dtos/system-schedule.dto";
import { DIALOG_DATA } from "@/shared/services/dialog.service";
import { ZardDialogRef } from "@/shared/components/dialog/dialog-ref";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { DialogCloseDirective } from "@/shared/directives/dialog-close.directive";
import { ZardFieldImports } from "@/shared/components/field/field.imports";
import { ZardInputComponent } from "@/shared/components/input/input.component";
import { ZardTextareaComponent } from "@/shared/components/textarea/textarea.component";

@Component({
  selector: "app-edit-schedule-dialog",
  templateUrl: "./edit-schedule-dialog.component.html",
  imports: [
    ReactiveFormsModule,
    DialogCloseDirective,
    ZardTextareaComponent,
    ZardInputComponent,
    ...ZardFieldImports,
    ZardButtonComponent,
  ],
})
export class ScheduleEditDialogComponent {
  scheduleForm: FormGroup;
  data: { schedule: SystemScheduleInterface };
  dialogRef = inject(ZardDialogRef<ScheduleEditDialogComponent>);

  constructor() {
    this.data = inject(DIALOG_DATA);
    this.scheduleForm = new FormGroup({
      id: new FormControl<number>(this.data.schedule.id, [Validators.required]),
      label: new FormControl<string>(this.data.schedule.label, [
        Validators.required,
      ]),
      cron: new FormControl<string>(this.data.schedule.cron, [
        Validators.required,
      ]),
    });
  }

  scheduleData(): SystemScheduleUpdateDto {
    const scheduleData: SystemScheduleUpdateDto = {
      id: this.scheduleForm.value.id,
      cronExpression: this.scheduleForm.value.cron,
    };

    return scheduleData;
  }
}
