import { FloatingActionComponent } from "@/shared/components/floating-action/floating-action.component";
import { ZardSkeletonComponent } from "@/shared/components/skeleton/skeleton.component";
import { Component, OnDestroy, OnInit, inject, signal } from "@angular/core";
import { Location } from "@angular/common";
import { FormArray, FormBuilder, FormGroup, ReactiveFormsModule, Validators, AbstractControl } from "@angular/forms";
import { Subject, merge, takeUntil } from "rxjs";
import { DayEnum } from "../../../../../shared/utils/enums/day.enum";
import { SnackbarTypeEnum } from "../../../../../shared/utils/enums/snackbar-type.enum";
import { ApiResponseInterface } from "../../../../../shared/interfaces/api-response.interface";
import { PageToolbarComponent } from "../../../../../shared/components/page-toolbar/page-toolbar.component";
import { ActivatedRoute } from "@angular/router";
import { CopyMode, DayScheduleComponent } from "../../components/day-schedule/day-schedule.component";
import { SnackbarService } from "../../../../../shared/services/snackbar.service";
import { RecurrenceEnum } from "../../../../../shared/utils/enums/recurrence.enum";
import { DentistAvailabilityService } from "../../../services/dentist-availability.service";
import { AppointmentsConflictDialogComponent } from "../../../../../shared/components/appointments-conflict-dialog/appointments-conflict-dialog.component";
import { DentistAvailabilitySaveResponseInterface, DentistDayAvailabilityInterface, TimeInterface } from "../../../data/interfaces/dentist-availability.interface";
import { AppointmentConflictInterface } from "../../../../appointments/data/interfaces/appointment.inteface";
import { DialogService } from "@/shared/services/dialog.service";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { EmptyStateComponent } from "../../../../../shared/components/empty-state/empty-state.component";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { ZardTabsImports } from "@/shared/components/tabs/tabs.imports";
import { lucideCalendarDays, lucideInfo, lucidePlus } from "@ng-icons/lucide";

@Component({
  viewProviders: [provideIcons({ lucideCalendarDays, lucideInfo, lucidePlus })],
  selector: "app-dentist-availability",
  templateUrl: "./dentist-availability.component.html",
  standalone: true,
  imports: [
    FloatingActionComponent,
    ZardSkeletonComponent,
    PageToolbarComponent,
    DayScheduleComponent,
    EmptyStateComponent,
    NgIcon,
    ...ZardTabsImports,
    ZardButtonComponent,
  ],
})
export class DentistAvailabilityComponent implements OnDestroy, OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly location = inject(Location);
  private readonly dentistAvailabilityService = inject(
    DentistAvailabilityService,
  );
  private readonly snackbarService = inject(SnackbarService);
  private readonly fb = inject(FormBuilder);
  private readonly dialog = inject(DialogService);
  private readonly _destroy$ = new Subject<void>();

  dentistId: number | null = null;

  weeklyAvailabilityForm = new FormGroup({ availability: new FormArray([]) });
  specificDaysForm = new FormGroup({ specificDays: new FormArray([]) });

  isLoading = signal(false);
  selectedTabIndex = signal(0);
  isFormValid = signal(false);

  // Weekly schedule and specific days are mutually exclusive
  hasWeeklyConfiguration = signal(false);
  hasSpecificDaysConfiguration = signal(false);

  // Specific days can only be set from tomorrow on
  readonly minDate = new Date(new Date().setDate(new Date().getDate() + 1));

  private readonly weekDays = [
    DayEnum.MONDAY,
    DayEnum.TUESDAY,
    DayEnum.WEDNESDAY,
    DayEnum.THURSDAY,
    DayEnum.FRIDAY,
    DayEnum.SATURDAY,
    DayEnum.SUNDAY,
  ];

  private readonly dayLabels: Record<DayEnum, string> = {
    [DayEnum.MONDAY]: "Lunes",
    [DayEnum.TUESDAY]: "Martes",
    [DayEnum.WEDNESDAY]: "Miércoles",
    [DayEnum.THURSDAY]: "Jueves",
    [DayEnum.FRIDAY]: "Viernes",
    [DayEnum.SATURDAY]: "Sábado",
    [DayEnum.SUNDAY]: "Domingo",
  };

  constructor() {
    merge(
      this.weeklyAvailabilityForm.valueChanges,
      this.weeklyAvailabilityForm.statusChanges,
      this.specificDaysForm.valueChanges,
      this.specificDaysForm.statusChanges,
    )
      .pipe(takeUntil(this._destroy$))
      .subscribe(() => this._updateFormValidity());
  }

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get("id");
    if (id) {
      this.dentistId = +id;
      this._loadAvailability();
    }
  }

  ngOnDestroy(): void {
    this._destroy$.next();
    this._destroy$.complete();
  }

  get weeklyAvailability(): FormArray {
    return this.weeklyAvailabilityForm.get("availability") as FormArray;
  }

  get specificDays(): FormArray {
    return this.specificDaysForm.get("specificDays") as FormArray;
  }

  getDayLabel(day: DayEnum): string {
    return this.dayLabels[day] || day;
  }

  goBack(): void {
    this.location.back();
  }

  addSpecificDay(): void {
    const day = this._dayGroup(undefined, { specificDate: [null, Validators.required] });
    this.specificDays.push(day);
  }

  removeSpecificDay(index: number): void {
    this.specificDays.removeAt(index);
  }

  /** Copies the schedule of `source` to other weekly days; `weekdays` and `all` also turn those days on. */
  copyTo(source: AbstractControl, mode: CopyMode): void {
    const { startTime, endTime, hasBreak, breakStartTime, breakEndTime, appointmentDuration } = source.getRawValue();
    const workdays = this.weekDays.slice(0, 5);
    this.weeklyAvailability.controls
      .filter((day) => {
        if (day === source) return false;
        if (mode === "active") return day.get("isWorking")?.value;
        return mode === "all" || workdays.includes(day.get("dayName")?.value);
      })
      .forEach((day) => {
        if (mode !== "active") day.get("isWorking")?.setValue(true);
        day.patchValue({ startTime, endTime, hasBreak, breakStartTime, breakEndTime, appointmentDuration });
      });
    this.snackbarService.openSnackbar("Horario copiado", 3000, "center", "bottom", SnackbarTypeEnum.Success);
  }

  private _loadAvailability(): void {
    if (!this.dentistId) return;
    this.isLoading.set(true);
    this.dentistAvailabilityService
      .get(this.dentistId)
      .pipe(takeUntil(this._destroy$))
      .subscribe({
        next: (response) => this._buildForms(response.data?.days),
        error: () => this._buildForms(),
      });
  }

  private _buildForms(days: DentistDayAvailabilityInterface[] = []): void {
    this.weeklyAvailability.clear({ emitEvent: false });
    this.specificDays.clear({ emitEvent: false });

    this.weekDays.forEach((dayName) => {
      const data = days.find((d) => d.recurrence === RecurrenceEnum.WEEKLY && d.dayName === dayName);
      this.weeklyAvailability.push(this._dayGroup(data, { dayName: [dayName], isWorking: [!!data] }), { emitEvent: false });
    });

    days
      .filter((d) => !d.recurrence || d.recurrence === RecurrenceEnum.NONE)
      .forEach((d) =>
        this.specificDays.push(
          this._dayGroup(d, { specificDate: [this._parseLocalDate(d.specificDate), Validators.required] }),
          { emitEvent: false },
        ),
      );

    this._updateFormValidity();
    this.isLoading.set(false);
  }

  /** Builds the form group of one day (weekly or specific, depending on `extra`). */
  private _dayGroup(
    day?: DentistDayAvailabilityInterface,
    extra: Record<string, unknown> = {},
  ): FormGroup {
    const hasBreak = !!day && !this._isZero(day.breakStartTime) && !this._isZero(day.breakEndTime);
    const time = (t: TimeInterface | undefined, fallback: TimeInterface) => [this._toDate(t ?? fallback), Validators.required];

    const group = this.fb.group({
      ...extra,
      startTime: time(day?.startTime, { hour: 9, minute: 0 }),
      endTime: time(day?.endTime, { hour: 17, minute: 0 }),
      hasBreak: [hasBreak],
      breakStartTime: time(hasBreak ? day?.breakStartTime : undefined, { hour: 13, minute: 0 }),
      breakEndTime: time(hasBreak ? day?.breakEndTime : undefined, { hour: 14, minute: 0 }),
      appointmentDuration: [day?.appointmentDuration ?? 30, [Validators.required, Validators.min(5), Validators.max(120)]],
    });

    // Fields are enabled only when they apply (day is active, break is on)
    const sync = () => {
      const working = group.get("isWorking")?.value ?? true;
      const withBreak = group.get("hasBreak")?.value;
      const toggle = (names: string[], enabled: boolean) =>
        names.forEach((n) => (enabled ? group.get(n)?.enable({ emitEvent: false }) : group.get(n)?.disable({ emitEvent: false })));
      toggle(["startTime", "endTime", "hasBreak", "appointmentDuration"], working);
      toggle(["breakStartTime", "breakEndTime"], !!(working && withBreak));
    };
    merge(group.get("hasBreak")!.valueChanges, group.get("isWorking")?.valueChanges ?? [])
      .pipe(takeUntil(this._destroy$))
      .subscribe(sync);
    sync();

    return group;
  }

  private _updateFormValidity(): void {
    const hasWeekly = this.weeklyAvailability.controls.some((c) => c.get("isWorking")?.value === true);
    const hasSpecific = this.specificDays.length > 0;
    this.hasWeeklyConfiguration.set(hasWeekly);
    this.hasSpecificDaysConfiguration.set(hasSpecific);
    // Valid if at least one of the two has valid data
    this.isFormValid.set(
      (hasWeekly && this.weeklyAvailabilityForm.valid) || (hasSpecific && this.specificDaysForm.valid),
    );
  }

  private _isZero(t: TimeInterface): boolean {
    return t.hour === 0 && t.minute === 0;
  }

  private _toDate(t: TimeInterface): Date {
    const date = new Date();
    date.setHours(t.hour, t.minute, 0, 0);
    return date;
  }

  private _toTime(date: Date): TimeInterface {
    return { hour: date.getHours(), minute: date.getMinutes() };
  }

  private _parseLocalDate(dateString: string | Date | null): Date | null {
    // Si es null, retornar null
    if (dateString === null) {
      return null;
    }

    // Si ya es un objeto Date, retornarlo
    if (dateString instanceof Date) {
      return dateString;
    }

    // Parsear la fecha en formato YYYY-MM-DD como fecha local
    // Esto evita problemas de zona horaria
    const [year, month, day] = dateString.split("-").map(Number);
    return new Date(year, month - 1, day);
  }

  saveAvailability(): void {
    const dentistId = this.dentistId;
    if (!dentistId || !this.isFormValid()) return;

    // Preparar los datos de disponibilidad
    const allDays = this._prepareAvailabilityData();

    // Primero, consultar el endpoint de preview para verificar conflictos
    this.dentistAvailabilityService
      .previewConflicts(dentistId, allDays)
      .pipe(takeUntil(this._destroy$))
      .subscribe({
        next: (response) => {
          const conflicts = response.data?.appointmentConflict || [];

          if (conflicts.length === 0) {
            // No hay conflictos, guardar directamente sin diálogo
            this._performSave(dentistId, allDays);
          } else {
            // Hay conflictos, mostrar el diálogo con opciones
            this._showConflictDialogWithSaveOption(
              dentistId,
              allDays,
              conflicts,
            );
          }
        },
      });
  }

  private _prepareAvailabilityData(): DentistDayAvailabilityInterface[] {
    const toDto = (
      control: AbstractControl,
      extra: Partial<DentistDayAvailabilityInterface>,
    ): DentistDayAvailabilityInterface => {
      const v = control.getRawValue();
      const noBreak = { hour: 0, minute: 0 };
      return {
        dayName: null,
        recurrence: null,
        specificDate: null,
        startTime: this._toTime(v.startTime),
        endTime: this._toTime(v.endTime),
        breakStartTime: v.hasBreak ? this._toTime(v.breakStartTime) : noBreak,
        breakEndTime: v.hasBreak ? this._toTime(v.breakEndTime) : noBreak,
        appointmentDuration: v.appointmentDuration,
        ...extra,
      };
    };

    const weekly = this.weeklyAvailability.controls
      .filter((c) => c.get("isWorking")?.value === true)
      .map((c) => toDto(c, { dayName: c.get("dayName")?.value, recurrence: RecurrenceEnum.WEEKLY }));

    const specific = this.specificDays.controls.map((c) => {
      const date: Date | string = c.get("specificDate")?.value;
      const iso = date instanceof Date ? `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}` : date;
      return toDto(c, { specificDate: iso });
    });

    return [...weekly, ...specific];
  }

  private _performSave(
    dentistId: number,
    allDays: DentistDayAvailabilityInterface[],
  ): void {
    this.dentistAvailabilityService
      .update(dentistId, allDays)
      .pipe(takeUntil(this._destroy$))
      .subscribe({
        next: (
          response: ApiResponseInterface<DentistAvailabilitySaveResponseInterface>,
        ) => {
          this.snackbarService.openSnackbar(
            response.message,
            6000,
            "center",
            "top",
            SnackbarTypeEnum.Success,
          );
          // Recargar la disponibilidad para reflejar los cambios
          this._loadAvailability();
        },
        error: (error) => {
          console.error("Error al guardar disponibilidad:", error);
          this.snackbarService.openSnackbar(
            "Error al guardar la disponibilidad. Por favor, intente nuevamente.",
            6000,
            "center",
            "top",
            SnackbarTypeEnum.Error,
          );
        },
      });
  }

  private _showConflictDialogWithSaveOption(
    dentistId: number,
    allDays: DentistDayAvailabilityInterface[],
    conflicts: AppointmentConflictInterface[],
  ): void {
    const dialogRef = this.dialog.open(AppointmentsConflictDialogComponent, {
      data: {
        conflicts: conflicts,
        showSaveOption: true,
        allowReschedule: false,
      },
      width: "800px",
      maxWidth: "90vw",
      disableClose: true,
    });

    dialogRef.afterClosed().subscribe((result) => {
      if (result?.saveAnyway) {
        this._performSave(dentistId, allDays);
      }
    });
  }
}
