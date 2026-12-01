import { ChangeDetectionStrategy, Component, computed, DestroyRef, inject, OnInit, signal } from "@angular/core";
import { takeUntilDestroyed } from "@angular/core/rxjs-interop";
import { Router } from "@angular/router";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { lucideChevronsUpDown, lucideCircleUser, lucideLockOpen, lucideLogOut } from "@ng-icons/lucide";
import { ZardAvatarComponent } from "@/shared/components/avatar/avatar.component";
import type { ZardDropdownSide } from "@/shared/components/dropdown/dropdown-positions";
import { ZardDropdownImports } from "@/shared/components/dropdown/dropdown.imports";
import { ZardSidebarImports } from "@/shared/components/sidebar/sidebar.imports";
import { ZardSidebarService } from "@/shared/components/sidebar/sidebar.service";
import { AuthService } from "../features/auth/services/auth.service";
import { LocalStorageService } from "../shared/services/local-storage.service";
import { PersonDataService } from "../shared/services/person-data.service";

/** Signed-in user at the foot of the sidebar, with profile, password and logout (Zard `sidebar-07` nav-user). */
@Component({
  selector: "app-nav-user",
  templateUrl: "./nav-user.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  viewProviders: [provideIcons({ lucideChevronsUpDown, lucideCircleUser, lucideLockOpen, lucideLogOut })],
  imports: [...ZardSidebarImports, ...ZardDropdownImports, ZardAvatarComponent, NgIcon],
})
export class NavUserComponent implements OnInit {
  private readonly router = inject(Router);
  private readonly auth = inject(AuthService);
  private readonly storage = inject(LocalStorageService);
  private readonly people = inject(PersonDataService);
  private readonly sidebar = inject(ZardSidebarService);
  private readonly destroyRef = inject(DestroyRef);

  readonly user = this.storage.getUserData();
  readonly avatar = signal("img/doctor-avatar.webp");
  readonly name = `${this.user?.person?.lastName ?? ""}, ${this.user?.person?.firstName ?? ""}`;
  readonly roles = (this.user?.roles ?? []).map((r) => r.label).join(", ");
  readonly isDeveloper = (this.user?.roles ?? []).some(
    (r) => r.name.toLowerCase().includes("developer") || r.label.toLowerCase().includes("desarrollador"),
  );
  /** Opens beside the sidebar on desktop and below the trigger on mobile (as the Zard block does). */
  readonly menuSide = computed<ZardDropdownSide>(() => (this.sidebar.isMobile() ? "bottom" : "right"));

  ngOnInit(): void {
    const id = this.user?.person?.id;
    if (id) this.people.getAvatar(id).pipe(takeUntilDestroyed(this.destroyRef)).subscribe((url) => this.avatar.set(url ?? "img/doctor-avatar.webp"));
  }

  goToProfile(): void {
    this.router.navigate(["/profile"]);
  }

  requestPasswordReset(): void {
    this.auth.requestPasswordReset(this.user?.person?.contactEmails);
  }

  logout(): void {
    const data = this.storage.getLogoutData();
    this.auth
      .logout(data!)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((response) => {
        if (response.success) {
          this.storage.doLogout();
          this.router.navigate(["/login"]);
        }
      });
  }
}
