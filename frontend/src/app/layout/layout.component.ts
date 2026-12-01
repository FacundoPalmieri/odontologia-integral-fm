import { ChangeDetectionStrategy, Component, inject, OnDestroy, OnInit, signal } from "@angular/core";
import { RouterOutlet } from "@angular/router";
import { ZardSidebarImports } from "@/shared/components/sidebar/sidebar.imports";
import { AccessControlService } from "../core/services/access-control.service";
import { WebsocketService } from "../core/services/websocket.service";
import { PermissionInterface } from "../features/roles/data/interfaces/permission.interface";
import { MenuItemInterface } from "../shared/interfaces/menu-item.interface";
import { LocalStorageService } from "../shared/services/local-storage.service";
import { PermissionsEnum } from "../shared/utils/enums/permissions.enum";
import { PermissionFactory } from "../shared/utils/factories/permission.factory";
import { AppSidebarComponent } from "./app-sidebar.component";
import { SiteHeaderComponent } from "./site-header.component";

const HOME: MenuItemInterface = { permissionEnum: PermissionsEnum.HOME, route: "/home", icon: "home", label: "Inicio" };

/** App shell (Zard `sidebar-07` + `dashboard-01` layout): collapsible sidebar, site header and the routed page. */
@Component({
  selector: "app-layout",
  templateUrl: "./layout.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterOutlet, ...ZardSidebarImports, AppSidebarComponent, SiteHeaderComponent],
})
export class LayoutComponent implements OnInit, OnDestroy {
  private readonly accessControl = inject(AccessControlService);
  private readonly localStorage = inject(LocalStorageService);
  private readonly websocket = inject(WebsocketService);

  readonly isOpen = signal(localStorage.getItem("sidenav_opened") !== "false");
  readonly menu = signal<MenuItemInterface[]>([HOME]);

  constructor() {
    if (this.localStorage.isLoggedIn()) this.accessControl.initializePermissions();
  }

  ngOnInit(): void {
    this.websocket.connect();
    const roles = this.localStorage.getUserData()?.roles ?? [];
    const allowed = new Set(roles.flatMap((r) => r.permissionsList ?? []).map((p: PermissionInterface) => p.name));
    const visible = PermissionFactory.createPermissions()
      .filter((item) => allowed.has(item.permissionEnum))
      .map((item) => ({ ...item, children: item.children?.filter((c) => allowed.has(c.permissionEnum)) }));
    this.menu.set([HOME, ...visible]);
  }

  ngOnDestroy(): void {
    this.websocket.disconnect();
  }

  setOpen(open: boolean): void {
    this.isOpen.set(open);
    localStorage.setItem("sidenav_opened", String(open));
  }
}
