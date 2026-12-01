import { Component, inject, OnInit } from "@angular/core";
import { FormArray, FormBuilder, FormControl, FormGroup, ReactiveFormsModule, Validators } from "@angular/forms";
import { PersonDataService } from "../../../../../../shared/services/person-data.service";
import { Subject, takeUntil } from "rxjs";
import { SnackbarTypeEnum } from "../../../../../../shared/utils/enums/snackbar-type.enum";
import { SnackbarService } from "../../../../../../shared/services/snackbar.service";
import { PatientService } from "../../../../services/patient.service";
import { MedicalHistoryRiskInterface } from "../../../../data/interfaces/medical-history.interface";
import { DIALOG_DATA } from "@/shared/services/dialog.service";
import { ZardDialogRef } from "@/shared/components/dialog/dialog-ref";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { DialogCloseDirective } from "@/shared/directives/dialog-close.directive";
import { ZardFieldImports } from "@/shared/components/field/field.imports";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { ZardSelectImports } from "@/shared/components/select/select.imports";
import { ZardTextareaComponent } from "@/shared/components/textarea/textarea.component";
import { lucidePlus, lucideStethoscope, lucideTrash2 } from "@ng-icons/lucide";

@Component({
  viewProviders: [provideIcons({ lucidePlus, lucideStethoscope, lucideTrash2 })],
  selector: "app-add-medical-risk-dialog",
  templateUrl: "./add-medical-risk-dialog.component.html",
  standalone: true,
  imports: [
    ReactiveFormsModule,
    DialogCloseDirective,
    ...ZardSelectImports,
    NgIcon,
    ZardTextareaComponent,
    ...ZardFieldImports,
    ZardButtonComponent,
  ],
})
export class AddMedicalRiskDialogComponent implements OnInit {
  private readonly _destroy$ = new Subject<void>();
  private readonly snackbarService = inject(SnackbarService);
  private readonly patientService = inject(PatientService);

  dialogRef = inject(ZardDialogRef<AddMedicalRiskDialogComponent>);
  data = inject(DIALOG_DATA);
  personDataService = inject(PersonDataService);
  medicalRisksForm: FormGroup;

  constructor() {
    this.medicalRisksForm = new FormGroup({
      medicalRisks: new FormArray([]),
    });
  }

  ngOnInit(): void {
    if (this.data.medicalRisks && this.data.medicalRisks.length > 0) {
      this.data.medicalRisks.forEach((risk: MedicalHistoryRiskInterface) => {
        this.medicalRisks.push(
          new FormGroup({
            selectedRisk: new FormControl<MedicalHistoryRiskInterface | null>(
              { id: risk.id, name: risk.name },
              [Validators.required],
            ),
            observation: new FormControl<string>(risk.observation || "", [
              Validators.maxLength(500),
            ]),
          }),
        );
      });
    } else if (this.data.medicalRisks.length === 0) {
      this.addMedicalRisk();
    }
  }

  ngOnDestroy(): void {
    this._destroy$.next();
    this._destroy$.complete();
  }

  addMedicalRisk() {
    this.medicalRisks.push(
      new FormGroup({
        selectedRisk: new FormControl<MedicalHistoryRiskInterface | null>(
          null,
          [Validators.required],
        ),
        observation: new FormControl<string>("", [Validators.maxLength(500)]),
      }),
    );
  }

  removeMedicalRisk(index: number) {
    this.medicalRisks.removeAt(index);
  }

  submit() {
    if (this.medicalRisksForm.valid) {
      const medicalRisks = this.medicalRisksForm.value.medicalRisks.map(
        (medicalRisk: any) => {
          return {
            medicalRiskId: medicalRisk.selectedRisk.id,
            observation: medicalRisk.observation,
          };
        },
      );

      this.patientService
        .updateMedicalRisks(this.data.patientId, medicalRisks)
        .pipe(takeUntil(this._destroy$))
        .subscribe({
          next: () => {
            this.snackbarService.openSnackbar(
              "Antecentes clínicos actualizados.",
              6000,
              "center",
              "top",
              SnackbarTypeEnum.Success,
            );
            this.dialogRef.close(this.medicalRisksForm.value.medicalRisks);
          },
          error: () => {
            this.snackbarService.openSnackbar(
              "Error al actualizar los antecedentes clínicos.",
              6000,
              "center",
              "top",
              SnackbarTypeEnum.Error,
            );
          },
        });
    }
  }

  get medicalRisks(): FormArray {
    return this.medicalRisksForm.get("medicalRisks") as FormArray;
  }

  close() {
    this.dialogRef.close();
  }

  compare = (a: MedicalHistoryRiskInterface, b: MedicalHistoryRiskInterface) =>
    a && b && a.id === b.id;
}
