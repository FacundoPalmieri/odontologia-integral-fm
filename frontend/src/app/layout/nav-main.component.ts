import { ChangeDetectionStrategy, Component, computed, inject, input } from "@angular/core";
import { toSignal } from "@angular/core/rxjs-interop";
import { NavigationEnd, Router, RouterLink, RouterLinkActive } from "@angular/router";
import { filter, map, startWith } from "rxjs";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { lucideChevronRight } from "@ng-icons/lucide";
import { ZardDropdownImports } from "@/shared/components/dropdown/dropdown.imports";
import { ZardSidebarService } from "@/shared/components/sidebar/sidebar.service";
import { ZardCollapsibleImports } from "@/shared/components/collapsible/collapsible.imports";
import { ZardSidebarImports } from "@/shared/components/sidebar/sidebar.imports";
import { MenuItemInterface } from "../shared/interfaces/menu-item.interface";
import { MENU_ICON, MENU_ICON_SET } from "./menu-icons";

/** Sidebar navigation: a link per entry, a collapsible group when it has children (Zard `sidebar-07` nav-main). */
@Component({
  selector: "app-nav-main",
  templateUrl: "./nav-main.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  viewProviders: [provideIcons({ ...MENU_ICON_SET, lucideChevronRight })],
  imports: [RouterLink, RouterLinkActive, NgIcon, ...ZardSidebarImports, ...ZardCollapsibleImports, ...ZardDropdownImports],
  host: { class: "contents" },
})
export class NavMainComponent {
  readonly items = input.required<readonly MenuItemInterface[]>();

  private readonly router = inject(Router);
  private readonly sidebar = inject(ZardSidebarService);
  /** With the sidebar collapsed to icons the sub-items are hidden, so a group opens a floating menu instead. */
  readonly collapsed = computed(() => this.sidebar.state() === "collapsed" && !this.sidebar.isMobile());
  private readonly url = toSignal(
    this.router.events.pipe(filter((e) => e instanceof NavigationEnd), map(() => this.router.url), startWith(this.router.url)),
    { initialValue: this.router.url },
  );

  icon = (key: string) => MENU_ICON[key] ?? "lucideCircle";
  /** A group starts open when the current page is one of its children. */
  isOpen = (item: MenuItemInterface) => !!item.children?.some((c) => this.url().startsWith(c.route));
}
