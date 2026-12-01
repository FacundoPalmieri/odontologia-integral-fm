import { ChangeDetectionStrategy, Component, computed, inject, input } from "@angular/core";
import { toSignal } from "@angular/core/rxjs-interop";
import { NavigationEnd, Router, RouterLink, RouterLinkActive } from "@angular/router";
import { filter, map, startWith } from "rxjs";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { lucideCalendar, lucideMaximize, lucideMinimize } from "@ng-icons/lucide";
import { ZardBreadcrumbImports } from "@/shared/components/breadcrumb/breadcrumb.imports";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { ZardSeparatorComponent } from "@/shared/components/separator/separator.component";
import { ZardSidebarImports } from "@/shared/components/sidebar/sidebar.imports";
import { FullscreenService } from "../core/services/fullscreen.service";
import { MenuItemInterface } from "../shared/interfaces/menu-item.interface";
import { PatientDto } from "../features/patients/data/dtos/patient.dto";
import { PatientSearchComponent } from "@/shared/components/patient-search/patient-search.component";
import { ToolbarThemeToggleComponent } from "./components/toolbar-theme-toggle/toolbar-theme-toggle.component";

/** Page header (Zard `sidebar-07` + `dashboard-01`): trigger, breadcrumb from the menu and the global actions. */
@Component({
  selector: "app-site-header",
  templateUrl: "./site-header.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  viewProviders: [provideIcons({ lucideCalendar, lucideMaximize, lucideMinimize })],
  imports: [
    RouterLink,
    RouterLinkActive,
    NgIcon,
    ...ZardSidebarImports,
    ...ZardBreadcrumbImports,
    ZardButtonComponent,
    ZardSeparatorComponent,
    PatientSearchComponent,
    ToolbarThemeToggleComponent,
  ],
})
export class SiteHeaderComponent {
  readonly items = input.required<readonly MenuItemInterface[]>();
  readonly fullscreen = inject(FullscreenService);

  private readonly router = inject(Router);

  openPatient(patient: PatientDto | null) {
    if (patient) this.router.navigate(["/patients/edit", patient.person.id], { state: { patient } });
  }
  private readonly url = toSignal(
    this.router.events.pipe(filter((e) => e instanceof NavigationEnd), map(() => this.router.url), startWith(this.router.url)),
    { initialValue: this.router.url },
  );

  /** Section › page for the current URL, taken from the same menu the sidebar renders. */
  readonly crumbs = computed<string[]>(() => {
    const url = this.url();
    for (const item of this.items()) {
      const child = item.children?.find((c) => url.startsWith(c.route));
      if (child) return [item.label, child.label];
      if (url.startsWith(item.route)) return [item.label];
    }
    return [];
  });
}
