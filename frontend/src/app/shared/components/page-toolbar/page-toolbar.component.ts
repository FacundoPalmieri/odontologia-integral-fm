import { LucideIconPipe } from "@/shared/pipes/lucide-icon.pipe";
import { ZardToggleGroupComponent, type ZardToggleGroupItem } from "@/shared/components/toggle-group/toggle-group.component";
import { Component, ChangeDetectionStrategy, input, output } from "@angular/core";

import { FormsModule } from "@angular/forms";
import { BackButtonComponent } from "../back-button/back-button.component";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { ZardBadgeComponent } from "@/shared/components/badge/badge.component";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { ZardInputComponent } from "@/shared/components/input/input.component";
import { ZardSelectImports } from "@/shared/components/select/select.imports";
import { ZardTooltipImports } from "@/shared/components/tooltip/tooltip.imports";
import { lucideLayoutGrid, lucideList, lucideSearch } from "@ng-icons/lucide";

export interface ToolbarSelectOption {
  id: number | string;
  label: string;
}

@Component({
  viewProviders: [provideIcons({ lucideLayoutGrid, lucideList, lucideSearch })],
  selector: "app-page-toolbar",
  templateUrl: "./page-toolbar.component.html",
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    LucideIconPipe,
    ZardToggleGroupComponent,
    FormsModule,
    BackButtonComponent,
    ZardBadgeComponent,
    ...ZardSelectImports,
    NgIcon,
    ...ZardTooltipImports,
    ZardInputComponent,
    ZardButtonComponent,
  ],
})
export class PageToolbarComponent {
  readonly title = input<string>("");
  /** One line under the title. */
  readonly description = input<string>("");
  readonly showBackButton = input<boolean>(false);

  readonly showActionButton = input<boolean>(false);
  readonly actionButtonText = input<string>("Guardar");
  readonly actionButtonIcon = input<string>("device-floppy");
  readonly actionButtonDisabled = input<boolean>(false);

  readonly totalCount = input<number | null>(null);

  readonly showSearch = input<boolean>(false);
  readonly searchPlaceholder = input<string>("Buscar...");
  readonly searchValue = input<string>("");

  readonly showSelectFilter = input<boolean>(false);
  readonly selectFilterPlaceholder = input<string>("Filtrar...");
  readonly selectFilterIcon = input<string>("filter");
  readonly selectFilterOptions = input<ToolbarSelectOption[]>([]);
  readonly selectFilterValue = input<(number | string)[]>([]);

  readonly showViewMode = input<boolean>(false);
  readonly viewItems: ZardToggleGroupItem[] = [
    { value: "table", icon: "lucideList", ariaLabel: "Vista de tabla" },
    { value: "cards", icon: "lucideLayoutGrid", ariaLabel: "Vista de tarjetas" },
  ];
  readonly viewMode = input<"table" | "cards">("table");

  readonly back = output<void>();
  readonly action = output<void>();
  readonly searchChange = output<string>();
  readonly selectFilterChange = output<(number | string)[]>();
  readonly viewModeChange = output<"table" | "cards">();

  onSearchChange(value: string) {
    this.searchChange.emit(value);
  }

  onSelectFilterChange(value: (number | string)[]) {
    this.selectFilterChange.emit(value);
  }

  onViewModeChange(value: "table" | "cards") {
    this.viewModeChange.emit(value);
  }
}
