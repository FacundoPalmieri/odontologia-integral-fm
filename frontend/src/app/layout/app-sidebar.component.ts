import { ChangeDetectionStrategy, Component, input } from "@angular/core";
import { RouterLink } from "@angular/router";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { lucideStethoscope } from "@ng-icons/lucide";
import { ZardSidebarImports } from "@/shared/components/sidebar/sidebar.imports";
import { MenuItemInterface } from "../shared/interfaces/menu-item.interface";
import { NavMainComponent } from "./nav-main.component";
import { NavUserComponent } from "./nav-user.component";

@Component({
  selector: "app-sidebar",
  templateUrl: "./app-sidebar.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  viewProviders: [provideIcons({ lucideStethoscope })],
  imports: [...ZardSidebarImports, RouterLink, NgIcon, NavMainComponent, NavUserComponent],
  host: { class: "contents" },
})
export class AppSidebarComponent {
  readonly items = input.required<readonly MenuItemInterface[]>();
}
