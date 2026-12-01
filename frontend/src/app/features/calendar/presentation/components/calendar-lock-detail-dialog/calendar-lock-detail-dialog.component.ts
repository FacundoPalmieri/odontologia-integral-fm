import { Component, inject, Inject } from "@angular/core";

import { CalendarLockService } from "../../../services/calendar-lock.service";
import { SnackbarService } from "../../../../../shared/services/snackbar.service";
import { CalendarSlotInterface } from "../../../data/interfaces/calendar.interface";
import { SnackbarTypeEnum } from "../../../../../shared/utils/enums/snackbar-type.enum";
import { UnlockCalendarDialog } from "../unlock-calendar-dialog/unlock-calendar-dialog.component";
import { DIALOG_DATA, DialogService } from "@/shared/services/dialog.service";
import { ZardDialogRef } from "@/shared/components/dialog/dialog-ref";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { lucideCalendarDays, lucideCalendarX, lucideClock, lucideLockOpen, lucideMessageCircle, lucideRepeat } from "@ng-icons/lucide";

@Component({
  viewProviders: [provideIcons({ lucideCalendarDays, lucideCalendarX, lucideClock, lucideLockOpen, lucideMessageCircle, lucideRepeat })],
  selector: "app-calendar-lock-detail-dialog",
  standalone: true,
  imports: [
    NgIcon,
    ZardButtonComponent,
  ],
  templateUrl: "./calendar-lock-detail-dialog.component.html",
})
export class CalendarLockDetailDialogComponent {
  private readonly dialog = inject(DialogService);
  private readonly dialogRef = inject(
    ZardDialogRef<CalendarLockDetailDialogComponent>,
  );
  private readonly calendarLockService = inject(CalendarLockService);
  private readonly snackbarService = inject(SnackbarService);

  slot: CalendarSlotInterface;
  idDentist: number;

  constructor(
    @Inject(DIALOG_DATA)
    public data: { slot: CalendarSlotInterface; idDentist: number },
  ) {
    this.slot = data.slot;
    this.idDentist = data.idDentist;
  }

  formatTime(time: string): string {
    if (!time) return "";
    const [hours, minutes] = time.split(":");
    return `${hours}:${minutes}`;
  }

  formatDate(date: Date | string): string {
    const d = typeof date === "string" ? new Date(date) : date;
    const day = d.getDate().toString().padStart(2, "0");
    const month = (d.getMonth() + 1).toString().padStart(2, "0");
    const year = d.getFullYear();
    return `${day}/${month}/${year}`;
  }

  unlockCalendar(): void {
    if (!this.slot.calendarLock) {
      return;
    }

    const dialogRef = this.dialog.open(UnlockCalendarDialog, {
      data: {
        calendarLock: this.slot.calendarLock,
      },
    });

    dialogRef.afterClosed().subscribe((result) => {
      if (result?.confirmed && result?.observation) {
        this.calendarLockService
          .update(this.slot.calendarLock!, result.observation, this.idDentist)
          .subscribe({
            next: (response) => {
              this.snackbarService.openSnackbar(
                response.message || "Bloqueo eliminado exitosamente",
                6000,
                "center",
                "top",
                SnackbarTypeEnum.Success,
              );
              this.dialogRef.close({ unlocked: true });
            },
          });
      }
    });
  }

  close(): void {
    this.dialogRef.close();
  }
}
