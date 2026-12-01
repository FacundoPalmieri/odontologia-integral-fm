import { Component, inject } from "@angular/core";
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from "@angular/forms";
import { SystemParameterInterface } from "../../../data/interfaces/system-parameter.interface";
import { SystemParameterUpdateDto } from "../../../data/dtos/system-parameter.dto";
import { DIALOG_DATA } from "@/shared/services/dialog.service";
import { ZardDialogRef } from "@/shared/components/dialog/dialog-ref";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { DialogCloseDirective } from "@/shared/directives/dialog-close.directive";
import { ZardFieldImports } from "@/shared/components/field/field.imports";
import { ZardInputComponent } from "@/shared/components/input/input.component";

@Component({
  selector: "app-parameter-edit-dialog",
  templateUrl: "./parameter-edit-dialog.component.html",
  imports: [
    ReactiveFormsModule,
    ZardInputComponent,
    DialogCloseDirective,
    ...ZardFieldImports,
    ZardButtonComponent,
  ],
})
export class ParametersEditDialogComponent {
  systemParameterForm: FormGroup;
  data: { systemParameter: SystemParameterInterface };
  dialogRef = inject(ZardDialogRef<ParametersEditDialogComponent>);

  constructor() {
    this.data = inject(DIALOG_DATA);
    this.systemParameterForm = new FormGroup({
      id: new FormControl<number>(this.data.systemParameter.id, [
        Validators.required,
      ]),
      description: new FormControl<string>(
        this.data.systemParameter.description,
        [Validators.required],
      ),
      value: new FormControl<string>(this.data.systemParameter.value, [
        Validators.required,
      ]),
    });
  }

  systemParameterData(): SystemParameterUpdateDto {
    const systemParameterData: SystemParameterUpdateDto = {
      id: this.systemParameterForm.value.id,
      value: this.systemParameterForm.value.value,
    };

    return systemParameterData;
  }
}
