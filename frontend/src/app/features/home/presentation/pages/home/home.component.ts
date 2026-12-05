import { ChangeDetectionStrategy, Component, computed, inject, OnDestroy, OnInit, signal } from "@angular/core";

import { Router } from "@angular/router";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { lucideCalendar } from "@ng-icons/lucide";
import { UserDataInterface } from "../../../../auth/data/interfaces/auth.interface";
import { LocalStorageService } from "../../../../../shared/services/local-storage.service";

/** Landing page: just the welcome message (no calendar queries). */
@Component({
  viewProviders: [provideIcons({ lucideCalendar })],
  selector: "app-home",
  templateUrl: "./home.component.html",
  standalone: true,
  imports: [NgIcon, ZardButtonComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class HomeComponent implements OnInit, OnDestroy {
  private readonly localStorageService = inject(LocalStorageService);
  private readonly router = inject(Router);
  private timer?: ReturnType<typeof setInterval>;

  readonly userData = signal<UserDataInterface | null>(null);
  readonly currentTime = signal("");
  readonly currentDate = signal("");

  readonly greeting = computed(() => {
    const hour = new Date().getHours();
    if (hour < 12) return "Buenos días";
    if (hour < 20) return "Buenas tardes";
    return "Buenas noches";
  });

  ngOnInit(): void {
    this.userData.set(this.localStorageService.getUserData());
    this.updateTime();
    this.timer = setInterval(() => this.updateTime(), 60000);
  }

  ngOnDestroy(): void {
    clearInterval(this.timer);
  }

  goToCalendar(): void {
    this.router.navigate(["/calendar"]);
  }

  private updateTime(): void {
    const now = new Date();
    this.currentTime.set(now.toLocaleTimeString("es-AR", { hour: "2-digit", minute: "2-digit" }));
    this.currentDate.set(now.toLocaleDateString("es-AR", { weekday: "long", day: "numeric", month: "long", year: "numeric" }));
  }
}
