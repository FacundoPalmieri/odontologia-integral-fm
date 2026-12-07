import { Component, inject, signal, effect, computed, ChangeDetectionStrategy } from "@angular/core";
import { takeUntilDestroyed, toSignal } from "@angular/core/rxjs-interop";
import { WebsocketService } from "../../../../../core/services/websocket.service";

import { ReactiveFormsModule, FormControl } from "@angular/forms";
import { PageToolbarComponent, ToolbarSelectOption } from "../../../../../shared/components/page-toolbar/page-toolbar.component";
import { RoleEnum } from "../../../../../shared/utils/enums/role.enum";
import { CreateAppointmentDialogComponent } from "../../../../calendar/presentation/components/create-appointment-dialog/create-appointment-dialog.component";
import { LocalStorageService } from "../../../../../shared/services/local-storage.service";
import { SnackbarService } from "../../../../../shared/services/snackbar.service";
import { SnackbarTypeEnum } from "../../../../../shared/utils/enums/snackbar-type.enum";
import { DentistService } from "../../../../calendar/services/dentist.service";
import { DentistDto } from "../../../../calendar/data/dtos/dentist.dto";
import { AppointmentsTableComponent } from "../../components/appointments-table/appointments-table.component";
import { AppointmentsCardsComponent } from "../../components/appointments-cards/appointments-cards.component";
import { CalendarService } from "../../../../calendar/services/calendar.service";
import { ConsultationService } from "../../../services/consultation.service";
import { forkJoin, Observable } from "rxjs";
import { DialogService } from "@/shared/services/dialog.service";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { ZardTabsImports } from "@/shared/components/tabs/tabs.imports";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { lucideX } from "@ng-icons/lucide";

@Component({
  viewProviders: [provideIcons({ lucideX })],
  selector: "app-appointments",
  templateUrl: "./appointments.component.html",
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    ReactiveFormsModule,
    PageToolbarComponent,
    AppointmentsTableComponent,
    AppointmentsCardsComponent,
    ...ZardTabsImports,
    ZardButtonComponent,
    NgIcon,
  ],
})
export class AppointmentsComponent {
  private readonly dialog = inject(DialogService);
  private readonly localStorageService = inject(LocalStorageService);
  private readonly snackbarService = inject(SnackbarService);
  private readonly dentistService = inject(DentistService);
  private readonly websocketService = inject(WebsocketService);
  private readonly consultationService = inject(ConsultationService);
  private readonly calendarService = inject(CalendarService);

  // Filter card
  patientSearchControl = new FormControl<string>("", { nonNullable: true });
  professionalsControl = new FormControl<number[]>([], { nonNullable: true });

  readonly patientSearch = toSignal(
    this.patientSearchControl.valueChanges,
    { initialValue: "" }
  );
  readonly selectedProfessionals = toSignal(
    this.professionalsControl.valueChanges,
    { initialValue: [] as number[] }
  );

  allTodayAppointments = signal<any[]>([]);
  canCreate = true;
  activeFilter = signal<string | null>(null);

  /** Status tabs: `status` is the value of `appointment.status` (null = all). */
  readonly statusTabs = [
    { label: "Todos", status: null, dot: null },
    { label: "Agendados", status: "Agendado", dot: "status-scheduled bg-(--status)" },
    { label: "En espera", status: "En espera", dot: "status-waiting bg-(--status)" },
    { label: "En consulta", status: "En consulta", dot: "status-in-consultation bg-(--status)" },
    { label: "Pendientes de pago", status: "Pendiente de pago", dot: "status-payment-pending bg-(--status)" },
    { label: "Finalizados", status: "Finalizada", dot: "status-finished bg-(--status)" },
    { label: "Cancelados", status: "Cancelada", dot: "status-canceled bg-(--status)" },
  ];

  /** Appointments after the search and professional filters, before the status tab (so the tabs can count them). */
  private readonly baseList = computed(() => {
    let list = this.allTodayAppointments();

    const search = this.patientSearch().toLowerCase().trim();
    if (search) {
      list = list.filter((a) => `${a.firstName || ""} ${a.lastName || ""}`.toLowerCase().includes(search));
    }

    const selectedDentists = this.selectedProfessionals();
    if (selectedDentists && selectedDentists.length > 0) {
      list = list.filter((a) => a.dentistId && selectedDentists.includes(a.dentistId));
    }
    return list;
  });

  readonly appointments = computed(() => {
    const status = this.activeFilter();
    return status ? this.baseList().filter((a) => a.status === status) : this.baseList();
  });

  /** Tab labels with the number of appointments each one would show, e.g. `Agendados (3)`. */
  readonly tabLabels = computed(() =>
    this.statusTabs.map(({ label, status }) => {
      const count = status ? this.baseList().filter((a) => a.status === status).length : this.baseList().length;
      return `${label} (${count})`;
    }),
  );
  readonly tabIndex = computed(() => this.statusTabs.findIndex((tab) => tab.status === this.activeFilter()));
  readonly hasFilters = computed(() => !!this.activeFilter() || !!this.patientSearch().trim() || this.selectedProfessionals().length > 0);

  selectTab(index: number) {
    this.activeFilter.set(this.statusTabs[index].status);
  }

  clearFilters() {
    this.activeFilter.set(null);
    this.patientSearchControl.setValue("");
    this.professionalsControl.setValue([]);
  }

  viewMode = signal<"table" | "cards">(
    (localStorage.getItem("appointmentsViewMode") as "table" | "cards") ||
      "table",
  );
  dentists = signal<DentistDto[]>([]);

  readonly dentistsOptions = computed<ToolbarSelectOption[]>(() => {
    return this.dentists().map((d) => ({
      id: d.person.id,
      label: `${d.person.firstName} ${d.person.lastName}`,
    }));
  });

  constructor() {
    this._loadData();

    effect(() => {
      localStorage.setItem("appointmentsViewMode", this.viewMode());
    });

    this.websocketService.consultationUpdates$
      .pipe(takeUntilDestroyed())
      .subscribe((payload) => {
        const type = payload?.type;
        const consultations = payload?.data;

        // If the socket payload contains the full array of active consultations
        if (Array.isArray(consultations)) {
          const consultationsMapped = consultations.map((c: any) => {
            const dentistName = c.dentistName || "";
            const match = this.dentists().find((d) => 
              `${d.person.firstName} ${d.person.lastName}`.toLowerCase().trim() === dentistName.toLowerCase().trim()
            );
            return {
              id: c.id,
              patientId: c.patientId,
              firstName: c.patientName,
              lastName: "",
              appointmentDateTime: c.dateTime,
              duration: null,
              professional: c.dentistName,
              dentistId: c.dentistId ?? match?.person.id ?? null,
              status: this.mapSocketStatusToLocalStatus(c.consultationStatus),
              appointmentId: c.appointmentId || c.appappointmentId
            };
          });

          // Filter out the old consultations, keeping only calendar appointments that don't have active consultations
          const activeAppointmentIds = new Set(consultations.map((c: any) => c.appointmentId || c.appappointmentId));
          const calendarAppointments = this.allTodayAppointments().filter(
            a => a.status === 'Agendado' && !activeAppointmentIds.has(a.id)
          );

          // Combine calendar appointments with new consultations
          const combined = [...calendarAppointments, ...consultationsMapped];
          const localStatus = type ? this.mapSocketStatusToLocalStatus(type) : null;
          this.applyConsultationsData(combined, localStatus);
        } else {
          // Fallback if data is not an array (fetch via HTTP)
          const localStatus = type ? this.mapSocketStatusToLocalStatus(type) : undefined;
          this._loadData(localStatus);
        }
      });
  }

  private mapSocketStatusToLocalStatus(socketStatusOrType: string): string {
    const statusMap: { [key: string]: string } = {
      // Map by type (event)
      "PATIENT_RECEIVED": "En espera",
      "ATTENTION_STARTED": "En consulta",
      "PAYMENT_REGISTERED": "Pendiente de pago",
      "ATTENTION_FINISHED": "Finalizada",
      // Map by status string
      "Sala de Espera": "En espera",
      "En Atención": "En consulta",
      "Pendiente de Pago": "Pendiente de pago",
      "Finalizada": "Finalizada",
    };
    return statusMap[socketStatusOrType] || socketStatusOrType;
  }

  toggleFilter(status: string) {
    if (this.activeFilter() === status) {
      this.activeFilter.set(null);
    } else {
      this.activeFilter.set(status);
    }
  }

  private applyConsultationsData(mapped: any[], targetFilter?: string | null) {
    this.allTodayAppointments.set(mapped);
    
    const filter = targetFilter !== undefined ? targetFilter : this.activeFilter();
    this.activeFilter.set(filter);
  }

  protected _loadData(targetFilter?: string | null) {
    const userRole = this.localStorageService.getUserRole();
    const personId = this.localStorageService.getUserData()?.person?.id || 0;
    const today = new Date();

    const dentists$: Observable<DentistDto[]> = this.dentists().length > 0
      ? new Observable<DentistDto[]>(sub => { sub.next(this.dentists()); sub.complete(); })
      : new Observable<DentistDto[]>(sub => {
          this.dentistService.getAll().subscribe({
            next: (response) => {
              const list = response.data || [];
              this.dentists.set(list);
              sub.next(list);
              sub.complete();
            },
            error: (err) => sub.error(err)
          });
        });

    dentists$.subscribe({
      next: (dentistsList) => {
        let calendarObs$: Observable<any>;
        if (userRole === RoleEnum.DENTIST) {
          calendarObs$ = new Observable<any>(sub => {
            this.calendarService.getDay(personId, today).subscribe({
              next: (response) => {
                const slots = response.data?.slots || [];
                slots.forEach((s: any) => {
                  s.dentistId = personId;
                });
                sub.next({ data: { slots } });
                sub.complete();
              },
              error: (err) => sub.error(err)
            });
          });
        } else {
          if (dentistsList.length === 0) {
            calendarObs$ = new Observable<any>(sub => { sub.next({ data: { slots: [] } }); sub.complete(); });
          } else {
            const requests = dentistsList.map((d) =>
              this.calendarService.getDay(d.person.id, today)
            );
            calendarObs$ = new Observable<any>(sub => {
              forkJoin(requests).subscribe({
                next: (responses) => {
                  const allSlots = responses.flatMap((res, index) => {
                    const dentistId = dentistsList[index].person.id;
                    const slots = res.data?.slots || [];
                    slots.forEach((s: any) => {
                      s.dentistId = dentistId;
                    });
                    return slots;
                  });
                  sub.next({ data: { slots: allSlots } });
                  sub.complete();
                },
                error: (err) => sub.error(err)
              });
            });
          }
        }

        forkJoin({
          consultations: this.consultationService.getConsultations(),
          calendar: calendarObs$
        }).subscribe({
          next: (result) => {            
            // Map calendar slots
            const slots = result.calendar?.data?.slots || [];
            const calendarMapped = this._mapSlotsToAppointments(slots);

            // Map active consultations
            const consultations = result.consultations?.data || [];
            const consultationsMapped = consultations.map((c: any) => {
              const dentistName = c.dentistName || "";
              const match = dentistsList.find((d) => 
                `${d.person.firstName} ${d.person.lastName}`.toLowerCase().trim() === dentistName.toLowerCase().trim()
              );
              return {
                id: c.id,
                patientId: c.patientId,
                firstName: c.patientName,
                lastName: "",
                appointmentDateTime: c.dateTime,
                duration: null,
                professional: c.dentistName,
                dentistId: c.dentistId ?? match?.person.id ?? null,
                status: this.mapSocketStatusToLocalStatus(c.consultationStatus),
                appointmentId: c.appointmentId || c.appappointmentId
              };
            });

            // Filter out calendar appointments that already have an active consultation
            const activeAppointmentIds = new Set(consultations.map((c: any) => c.appointmentId || c.appappointmentId));
            const filteredCalendar = calendarMapped.filter(a => !activeAppointmentIds.has(a.id));

            // Combine both lists (union)
            const combined = [...filteredCalendar, ...consultationsMapped];
            this.applyConsultationsData(combined, targetFilter);
          },
          error: (err) => {
            console.error("[AppointmentsComponent] Error loading today's data:", err);
            this.allTodayAppointments.set([]);
          }
        });
      },
      error: (err) => {
        console.error("[AppointmentsComponent] Error fetching dentists:", err);
      }
    });
  }

  private _mapSlotsToAppointments(slots: any[]): any[] {
    return slots
      .filter((slot) => slot.status === "RESERVED" && slot.appointment)
      .map((slot) => {
        const appointment = slot.appointment;
        const [startH, startM] = slot.startTime.split(":").map(Number);
        const [endH, endM] = slot.endTime.split(":").map(Number);
        const duration = endH * 60 + endM - (startH * 60 + startM);

        const nameParts = appointment.patientName
          ? appointment.patientName.split(",").map((s: string) => s.trim())
          : [];
        const lastName = nameParts[0] || appointment.patientName || "N/A";
        const firstName = nameParts[1] || "";

        const startTime = slot.startTime.split(":").slice(0, 2).join(":");

        return {
          id: appointment.id,
          patientId: appointment.idPatient,
          firstName,
          lastName,
          appointmentDateTime: appointment.appointmentDateTime,
          startTime,
          duration,
          professional: appointment.dentistName,
          dentistId: slot.dentistId,
          status: "Agendado",
        };
      })
      .sort((a, b) => {
        return (
          new Date(a.appointmentDateTime).getTime() -
          new Date(b.appointmentDateTime).getTime()
        );
      });
  }

  createAppointment() {
    const userRole = this.localStorageService.getUserRole();
    const personId = this.localStorageService.getUserData()?.person?.id || 0;

    const dialogRef = this.dialog.open(CreateAppointmentDialogComponent, {
      width: "800px",
      maxWidth: "90vw",
      data: {
        idDentist: userRole === RoleEnum.DENTIST ? personId : undefined,
      },
    });

    dialogRef.afterClosed().subscribe((result) => {
      if (result && result.success) {
        this.snackbarService.openSnackbar(
          "Turno creado exitosamente",
          6000,
          "center",
          "top",
          SnackbarTypeEnum.Success,
        );
        this._loadData();
      }
    });
  }
}
