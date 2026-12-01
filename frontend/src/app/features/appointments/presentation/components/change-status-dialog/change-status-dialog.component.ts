import { Component, ChangeDetectionStrategy, inject, Inject } from "@angular/core";
import { CommonModule } from "@angular/common";
import { ReactiveFormsModule, FormGroup, FormControl, Validators } from "@angular/forms";
import { DIALOG_DATA } from "@/shared/services/dialog.service";
import { ZardDialogRef } from "@/shared/components/dialog/dialog-ref";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { ZardFieldImports } from "@/shared/components/field/field.imports";
import { ZardSelectImports } from "@/shared/components/select/select.imports";

@Component({
  selector: "app-change-status-dialog",
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    ...ZardSelectImports,
    ...ZardFieldImports,
    ZardButtonComponent,
  ],
  template: `
    <h2  class="text-lg font-semibold !m-0 text-xl font-bold">Cambiar Estado de la Consulta</h2>
    <div class="!pt-4 flex-1 overflow-y-auto py-4">
      <form [formGroup]="form" class="flex flex-col gap-4 min-w-[280px]">
        <z-field class="w-full">
          <label z-field-label>Nuevo Estado</label>
          <z-select formControlName="status">
            @for (option of statusOptions; track option.value) {
              <z-select-item [zValue]="option.value">{{ option.label }}</z-select-item>
            }
          </z-select>
          @if (form.get('status')?.invalid && form.get('status')?.touched) {
            <z-field-error>El estado es requerido</z-field-error>
          }
        </z-field>
      </form>
    </div>
    <div class="flex justify-end gap-2 pt-2">
      <button z-button zType="ghost" (click)="onCancel()">Cancelar</button>
      <button
        z-button
        [disabled]="form.invalid"
        (click)="onSave()"
      >
        Guardar
      </button>
    </div>
  `,
  styles: [
    `
      :host {
        display: block;
      }
    `,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ChangeStatusDialogComponent {
  private readonly dialogRef = inject(ZardDialogRef<ChangeStatusDialogComponent>);

  readonly form = new FormGroup({
    status: new FormControl<string>("", {
      nonNullable: true,
      validators: [Validators.required],
    }),
  });

  readonly statusOptions = [
    { value: "PATIENT_RECEIVED", label: "En espera" },
    { value: "ATTENTION_STARTED", label: "En consulta" },
    { value: "ATTENTION_FINISHED", label: "Finalizada" },
  ];

  constructor(
    @Inject(DIALOG_DATA) public data: { currentStatus: string }
  ) {
    // Attempt to map current local status to its websocket enum value for initial state
    const currentMapped = this.mapLocalStatusToSocketEnum(data.currentStatus);
    if (currentMapped) {
      this.form.patchValue({ status: currentMapped });
    }
  }

  private mapLocalStatusToSocketEnum(localStatus: string): string | null {
    const map: { [key: string]: string } = {
      "En espera": "PATIENT_RECEIVED",
      "En consulta": "ATTENTION_STARTED",
      "Finalizada": "ATTENTION_FINISHED",
    };
    return map[localStatus] || null;
  }

  onCancel(): void {
    this.dialogRef.close();
  }

  onSave(): void {
    if (this.form.valid) {
      this.dialogRef.close(this.form.value.status);
    }
  }
}
