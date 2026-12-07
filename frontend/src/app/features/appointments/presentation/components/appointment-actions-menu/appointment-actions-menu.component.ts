import { Component, ChangeDetectionStrategy, inject, input, output } from "@angular/core";
import { ConsultationService } from "../../../services/consultation.service";
import { AppointmentService } from "../../../services/appointment.service";
import { SnackbarService } from "../../../../../shared/services/snackbar.service";
import { SnackbarTypeEnum } from "../../../../../shared/utils/enums/snackbar-type.enum";
import { Router } from "@angular/router";
import { LocalStorageService } from "../../../../../shared/services/local-storage.service";
import { CreateAppointmentDialogComponent } from "../../../../calendar/presentation/components/create-appointment-dialog/create-appointment-dialog.component";
import { CancelAppointmentDialog } from "../../../../calendar/presentation/components/cancel-appointment-dialog/cancel-appointment-dialog.component";
import { AppointmentCancelDto } from "../../../data/dtos/appointment.dto";
import { RequestSourceEnum } from "../../../../../shared/utils/enums/request-source.enum";
import { ConfirmDialogComponent } from "../../../../../shared/components/confirm-dialog/confirm-dialog.component";
import { DialogService } from "@/shared/services/dialog.service";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { ZardDropdownImports } from "@/shared/components/dropdown/dropdown.imports";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { ZardSeparatorComponent } from "@/shared/components/separator/separator.component";
import { ZardTooltipImports } from "@/shared/components/tooltip/tooltip.imports";
import { lucideCalendarClock, lucideCalendarX, lucideChevronRight, lucideEllipsisVertical, lucideFileSearch, lucideRefreshCw, lucideStethoscope } from "@ng-icons/lucide";

@Component({
  viewProviders: [provideIcons({ lucideCalendarClock, lucideCalendarX, lucideChevronRight, lucideEllipsisVertical, lucideFileSearch, lucideRefreshCw, lucideStethoscope })],
  selector: "app-appointment-actions-menu",
  templateUrl: "./appointment-actions-menu.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    NgIcon,
    ...ZardTooltipImports,
    ...ZardDropdownImports,
    ZardSeparatorComponent,
    ZardButtonComponent,
  ],
})
export class AppointmentActionsMenuComponent {
  private readonly consultationService = inject(ConsultationService);
  private readonly appointmentService = inject(AppointmentService);
  private readonly snackbarService = inject(SnackbarService);
  private readonly router = inject(Router);
  private readonly dialog = inject(DialogService);
  private readonly myPersonId = inject(LocalStorageService).getUserData()?.person?.id;

  appointment = input.required<any>();
  actionPerformed = output<void>();

  /** Only the dentist assigned to the appointment can go to its consultation (unknown assignee: the backend decides). */
  isMine(): boolean {
    const dentistId = this.appointment().dentistId;
    return !dentistId || !this.myPersonId || dentistId === this.myPersonId;
  }

  viewMedicalHistory() {
    const patientId = this.appointment().patientId;
    if (patientId) {
      this.router.navigate(["/patients/edit", patientId]);
    } else {
      this.snackbarService.openSnackbar(
        "No se encontró el ID del paciente.",
        4000,
        "center",
        "bottom",
        SnackbarTypeEnum.Error
      );
    }
  }

  rescheduleAppointment() {
    const appointmentId = this.appointment().id;
    const patientId = this.appointment().patientId;

    if (!appointmentId || !patientId) {
      this.snackbarService.openSnackbar(
        "Faltan datos para reprogramar el turno.",
        4000,
        "center",
        "bottom",
        SnackbarTypeEnum.Error
      );
      return;
    }

    const dialogRef = this.dialog.open(CreateAppointmentDialogComponent, {
      width: "800px",
      maxWidth: "90vw",
      data: {
        appointmentId: appointmentId,
        idPatient: patientId,
      },
    });

    dialogRef.afterClosed().subscribe((result) => {
      if (result?.success && result?.isReschedule) {
        this.snackbarService.openSnackbar(
          "Turno reprogramado exitosamente",
          6000,
          "center",
          "bottom",
          SnackbarTypeEnum.Success
        );
        this.actionPerformed.emit();
      }
    });
  }

  rollbackStatus(targetStatus: string) {
    const consultationId = this.appointment().id;
    if (!consultationId) return;

    if (targetStatus === 'WAITING_ROOM') {
      const dialogRef = this.dialog.open(ConfirmDialogComponent, {
        width: "400px",
        data: {
          message: "¿Estás seguro de que deseas volver al estado En espera?",
          confirmText: "Confirmar",
          cancelText: "Cancelar",
        },
      });

      dialogRef.afterClosed().subscribe((confirmed) => {
        if (confirmed) {
          this.executeRollbackStatus(consultationId, targetStatus);
        }
      });
    } else {
      this.executeRollbackStatus(consultationId, targetStatus);
    }
  }

  private executeRollbackStatus(consultationId: number, targetStatus: string) {
    this.consultationService.updateConsultationStatus(consultationId, targetStatus).subscribe({
      next: () => {
        this.snackbarService.openSnackbar(
          "Estado de la consulta actualizado.",
          4000,
          "center",
          "bottom",
          SnackbarTypeEnum.Success
        );
        this.actionPerformed.emit();
      },
      error: () => {
        this.snackbarService.openSnackbar(
          "Error al cambiar el estado de la consulta.",
          4000,
          "center",
          "bottom",
          SnackbarTypeEnum.Error
        );
      }
    });
  }

  startConsultation() {
    this.consultationService.createAppointment(this.appointment().id).subscribe({
      next: () => {
        this.snackbarService.openSnackbar(
          "Paciente pasado a sala de espera.",
          4000,
          "center",
          "bottom",
          SnackbarTypeEnum.Success
        );
        this.actionPerformed.emit();
      },
      error: () => {
        this.snackbarService.openSnackbar(
          "Error al pasar el paciente a sala de espera",
          4000,
          "center",
          "bottom",
          SnackbarTypeEnum.Error
        );
      }
    });
  }

  callPatient() {
    this.consultationService.callPatient(this.appointment().id).subscribe({
      next: () => {
        this.snackbarService.openSnackbar(
          "Paciente llamado a consulta.",
          4000,
          "center",
          "bottom",
          SnackbarTypeEnum.Success
        );
        this.actionPerformed.emit();
        this.goToConsultation();
      },
      error: () => {
        this.snackbarService.openSnackbar(
          "Error al llamar al paciente a consulta",
          4000,
          "center",
          "bottom",
          SnackbarTypeEnum.Error
        );
      }
    });
  }

  cancelConsultation() {
    const consultationId = this.appointment().id;
    if (!consultationId) return;

    this.consultationService.disableConsultation(consultationId).subscribe({
      next: () => {
        this.snackbarService.openSnackbar(
          "Consulta cancelada exitosamente.",
          4000,
          "center",
          "bottom",
          SnackbarTypeEnum.Success
        );
        this.actionPerformed.emit();
      },
      error: () => {
      }
    });
  }

  cancelAppointment() {
    const appointmentId = this.appointment().id;
    if (!appointmentId) return;

    const dialogRef = this.dialog.open(CancelAppointmentDialog, {
      width: "400px",
      data: {
        appointmentId: appointmentId,
      },
    });

    dialogRef.afterClosed().subscribe((result) => {
      if (result?.confirmed && result?.observation) {
        const cancelDto: AppointmentCancelDto = {
          requestSource: RequestSourceEnum.DENTIST,
          observation: result.observation,
        };

        this.appointmentService.cancel(appointmentId, cancelDto).subscribe({
          next: (response) => {
            this.snackbarService.openSnackbar(
              response.message || "Turno cancelado exitosamente.",
              6000,
              "center",
              "bottom",
              SnackbarTypeEnum.Success
            );
            this.actionPerformed.emit();
          },
          error: () => {
            this.snackbarService.openSnackbar(
              "Error al cancelar el turno.",
              6000,
              "center",
              "bottom",
              SnackbarTypeEnum.Error
            );
          }
        });
      }
    });
  }

  goToConsultation() {
    const { patientId, id: consultationId } = this.appointment();
    if (patientId && consultationId) {
      this.router.navigate([`/patients/${patientId}/consultation/${consultationId}`]);
    } else {
      this.snackbarService.openSnackbar(
        "No se encontró el ID del paciente.",
        4000,
        "center",
        "bottom",
        SnackbarTypeEnum.Error
      );
    }
  }
}
