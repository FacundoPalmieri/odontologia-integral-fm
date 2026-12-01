import { ChangeDetectionStrategy, Component, inject } from "@angular/core";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { lucideCheck, lucideMonitor, lucideMoon, lucideSun } from "@ng-icons/lucide";
import { ZardButtonComponent } from "@/shared/components/button";
import { ZardDropdownImports } from "@/shared/components/dropdown/dropdown.imports";
import { EDarkModes, ZardDarkMode } from "@/shared/services/dark-mode";

/** Light / dark / system through Zard's dark-mode service (the `dark` class on <html>). */
@Component({
  selector: "app-toolbar-theme-toggle",
  templateUrl: "./toolbar-theme-toggle.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  viewProviders: [provideIcons({ lucideCheck, lucideMonitor, lucideMoon, lucideSun })],
  imports: [...ZardDropdownImports, ZardButtonComponent, NgIcon],
})
export class ToolbarThemeToggleComponent {
  readonly darkMode = inject(ZardDarkMode);

  readonly options = [
    { mode: EDarkModes.LIGHT, label: "Claro", icon: "lucideSun" },
    { mode: EDarkModes.DARK, label: "Oscuro", icon: "lucideMoon" },
    { mode: EDarkModes.SYSTEM, label: "Sistema", icon: "lucideMonitor" },
  ];

}
