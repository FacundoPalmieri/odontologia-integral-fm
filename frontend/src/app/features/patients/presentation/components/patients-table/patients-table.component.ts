import { CdkTableModule } from "@angular/cdk/table";
import { ChangeDetectionStrategy, Component, effect, input, output, ViewChild } from "@angular/core";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { lucideEllipsis, lucideFileSearch, lucideMail, lucidePhone, lucidePlus, lucideStethoscope } from "@ng-icons/lucide";
import { AppPaginator, AppSort, AppSortHeader, AppTableDataSource } from "@/shared/components/app-table";
import { APP_TABLE_STYLE } from "@/shared/components/app-table/app-table-style";
import { ZardAvatarComponent } from "@/shared/components/avatar/avatar.component";
import { ZardBadgeComponent } from "@/shared/components/badge/badge.component";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { ZardDropdownImports } from "@/shared/components/dropdown/dropdown.imports";
import { EmptyStateComponent } from "../../../../../shared/components/empty-state/empty-state.component";
import { PatientDto } from "../../../data/dtos/patient.dto";

/** Patients as a data table: identity (avatar, name, age), insurance, contact and a row menu. Rows open the record. */
import { AppTableSkeletonComponent } from "@/shared/components/app-table/app-table-skeleton.component";

@Component({
  selector: "app-patients-table",
  templateUrl: "./patients-table.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  viewProviders: [provideIcons({ lucideEllipsis, lucideFileSearch, lucideMail, lucidePhone, lucidePlus, lucideStethoscope })],
  imports: [
    AppTableSkeletonComponent,
    CdkTableModule,
    NgIcon,
    AppPaginator,
    AppSort,
    AppSortHeader,
    EmptyStateComponent,
    ZardAvatarComponent,
    ZardBadgeComponent,
    ZardButtonComponent,
    ...ZardDropdownImports,
    ...APP_TABLE_STYLE,
  ],
})
export class PatientsTableComponent {
  readonly patients = input.required<PatientDto[]>();
  readonly isLoading = input(false);
  readonly viewProfile = output<PatientDto>();
  readonly clinicalState = output<PatientDto>();

  @ViewChild(AppPaginator) set paginator(value: AppPaginator) {
    this.dataSource.paginator = value;
  }
  @ViewChild(AppSort) set sort(value: AppSort) {
    this.dataSource.sort = value;
  }

  readonly columns = ["patient", "dni", "coverage", "contact", "actions"];
  readonly dataSource = new AppTableDataSource<PatientDto>();

  constructor() {
    this.dataSource.sortingDataAccessor = (p, column) =>
      ({ patient: `${p.person?.lastName} ${p.person?.firstName}`.toLowerCase(), dni: p.person?.dni ?? "", coverage: (p.healthPlans ?? "").toLowerCase() })[column] ?? "";
    effect(() => (this.dataSource.data = this.patients()));
  }

  initials(p: PatientDto): string {
    return `${p.person?.firstName?.[0] ?? ""}${p.person?.lastName?.[0] ?? ""}`.toUpperCase();
  }
}
