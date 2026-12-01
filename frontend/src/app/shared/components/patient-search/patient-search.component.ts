import { ChangeDetectionStrategy, Component, computed, effect, inject, input, output, signal } from "@angular/core";
import { FormsModule } from "@angular/forms";
import { ZardAvatarComponent } from "@/shared/components/avatar";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { ZardInputComponent } from "@/shared/components/input";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { lucideCircleX, lucideSearch } from "@ng-icons/lucide";
import { PatientListStore } from "../../../features/patients/data/store/patient-list.store";
import { PatientDto } from "../../../features/patients/data/dtos/patient.dto";
import { normalizeString } from "../../../core/utils/string.utils";

/** Patient autocomplete (min. 3 chars, name or DNI). With `keepSelection` the chosen patient stays in the input with a clear button. */
@Component({
  selector: "app-patient-search",
  templateUrl: "./patient-search.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  viewProviders: [provideIcons({ lucideSearch, lucideCircleX })],
  imports: [FormsModule, ZardAvatarComponent, ZardButtonComponent, ZardInputComponent, NgIcon],
  host: { class: "relative block" },
})
export class PatientSearchComponent {
  private readonly store = inject(PatientListStore);

  readonly keepSelection = input(false);
  readonly placeholder = input("Buscar paciente");
  /** Classes for the `<input>` (e.g. width). */
  readonly inputClass = input("");
  /** `null` when the selection is cleared. */
  readonly patientSelected = output<PatientDto | null>();

  readonly query = signal("");
  readonly selected = signal<PatientDto | null>(null);

  readonly filtered = computed<PatientDto[]>(() => {
    const query = normalizeString(this.query());
    if (query.length < 3) return [];
    return this.store
      .patients()
      .filter((p) => [p.person?.firstName, p.person?.lastName, p.person?.dni].some((v) => normalizeString(v ?? "").includes(query)))
      .slice(0, 15);
  });

  constructor() {
    effect(() => {
      if (this.query().length >= 3 && !this.store.hasPatients()) {
        this.store.loadPatients({ page: 0, size: 500, sortBy: "person.lastName", direction: "asc" });
      }
    });
  }

  fullName = (p: PatientDto) => `${p.person?.firstName ?? ""} ${p.person?.lastName ?? ""}`.trim();

  select(patient: PatientDto) {
    this.selected.set(this.keepSelection() ? patient : null);
    this.query.set(this.keepSelection() ? `${this.fullName(patient)} - DNI: ${patient.person.dni}` : "");
    this.patientSelected.emit(patient);
  }

  clear() {
    this.selected.set(null);
    this.query.set("");
    this.patientSelected.emit(null);
  }
}
