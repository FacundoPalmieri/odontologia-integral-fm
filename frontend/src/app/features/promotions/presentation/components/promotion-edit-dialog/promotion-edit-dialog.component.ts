import { Component, inject, OnInit } from "@angular/core";
import { CommonModule } from "@angular/common";
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators, AbstractControl, ValidationErrors } from "@angular/forms";
import { DiscountTypeEnum } from "../../../data/enums/discount-type.enum";
import { PromotionInterface } from "../../../data/interfaces/promotion.interface";
import { ZardDialogRef } from "@/shared/components/dialog/dialog-ref";
import { DIALOG_DATA } from "@/shared/services/dialog.service";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { ZardDatePickerComponent } from "@/shared/components/date-picker/date-picker.component";
import { ZardFieldImports } from "@/shared/components/field/field.imports";
import { ZardInputComponent } from "@/shared/components/input/input.component";
import { ZardSelectImports } from "@/shared/components/select/select.imports";

@Component({
  selector: "app-promotion-edit-dialog",
  templateUrl: "./promotion-edit-dialog.component.html",
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    ...ZardSelectImports,
    ZardInputComponent,
    ZardDatePickerComponent,
    ...ZardFieldImports,
    ZardButtonComponent,
  ],
})
export class PromotionEditDialogComponent implements OnInit {
  private readonly dialogRef = inject(ZardDialogRef<PromotionEditDialogComponent>);
  private readonly data = inject(DIALOG_DATA) as { promotion: PromotionInterface };
  private readonly fb = inject(FormBuilder);

  readonly discountTypes = [
    { value: DiscountTypeEnum.PERCENTAGE, label: 'Porcentaje' },
    { value: DiscountTypeEnum.FIXED, label: 'Fijo' }
  ];

  form: FormGroup;

  constructor() {
    this.form = this.fb.group({
      label: ["", [Validators.required, Validators.minLength(3)]],
      discountType: [DiscountTypeEnum.PERCENTAGE, Validators.required],
      value: ["", [Validators.required, Validators.min(0)]],
      startDate: ["", Validators.required],
      endDate: ["", Validators.required],
    }, { validators: this.dateRangeValidator });
  }

  ngOnInit(): void {
    if (this.data.promotion) {
      this.form.patchValue({
        label: this.data.promotion.label,
        discountType: this.data.promotion.discountType,
        value: this.data.promotion.value,
        startDate: this.data.promotion.startDate,
        endDate: this.data.promotion.endDate,
      });
    }
  }

  dateRangeValidator(control: AbstractControl): ValidationErrors | null {
    const start = control.get('startDate')?.value;
    const end = control.get('endDate')?.value;
    if (start && end) {
      const startDate = new Date(start);
      const endDate = new Date(end);
      if (startDate > endDate) {
        return { dateRangeInvalid: true };
      }
    }
    return null;
  }

  onCancel(): void {
    this.dialogRef.close();
  }

  onSubmit(): void {
    if (this.form.valid) {
      this.dialogRef.close(this.form.value);
    }
  }
}
