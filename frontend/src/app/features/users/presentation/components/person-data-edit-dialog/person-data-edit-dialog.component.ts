import { Component, inject } from "@angular/core";
import { ReactiveFormsModule } from "@angular/forms";
import { PersonFormComponent } from "../../../../../shared/components/person-form/person-form.component";
import { PersonInterface } from "../../../../../shared/interfaces/person.interface";
import { DIALOG_DATA } from "@/shared/services/dialog.service";
import { ZardDialogRef } from "@/shared/components/dialog/dialog-ref";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { DialogCloseDirective } from "@/shared/directives/dialog-close.directive";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { lucideIdCard } from "@ng-icons/lucide";

@Component({
  viewProviders: [provideIcons({ lucideIdCard })],
  selector: "app-person-data-edit-dialog",
  templateUrl: "./person-data-edit-dialog.component.html",
  standalone: true,
  imports: [
    ReactiveFormsModule,
    PersonFormComponent,
    DialogCloseDirective,
    NgIcon,
    ZardButtonComponent,
  ],
})
export class PersonDataEditDialogComponent {
  dialogRef = inject(ZardDialogRef<PersonDataEditDialogComponent>);
  data: { personData: PersonInterface };

  personData!: PersonInterface;
  isFormValid = false;
  formData!: PersonInterface;

  constructor() {
    this.data = inject(DIALOG_DATA);
    this.personData = this.data.personData;
  }

  onFormValidChange(isValid: boolean): void {
    this.isFormValid = isValid;
  }

  onFormValueChange(formValue: PersonInterface): void {
    this.formData = formValue;
  }

  save(): void {
    if (this.isFormValid && this.formData) {
      this.dialogRef.close(this.formData);
    }
  }
}
