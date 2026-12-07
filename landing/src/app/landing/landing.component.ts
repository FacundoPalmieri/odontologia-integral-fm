import { ChangeDetectionStrategy, Component, inject, signal } from "@angular/core";
import { DomSanitizer } from "@angular/platform-browser";
import { NgIcon, provideIcons } from "@ng-icons/core";
import {
  lucideArrowRight, lucideBaby, lucideCalendarCheck, lucideCircleCheck, lucideClipboardList, lucideClock, lucideHeartPulse,
  lucideMapPin, lucideMessageCircle, lucideMoon, lucidePhone, lucideShieldCheck, lucideSmile, lucideSmilePlus, lucideSparkles,
  lucideStar, lucideStethoscope, lucideSun,
} from "@ng-icons/lucide";
import { ZardAccordionImports } from "@/shared/components/accordion/accordion.imports";
import { ZardBadgeComponent } from "@/shared/components/badge/badge.component";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { ZardCardImports } from "@/shared/components/card/card.imports";
import { ImagePlaceholderComponent } from "@/shared/components/image-placeholder/image-placeholder.component";
import { BENEFITS, BOOKING_URL, CLINIC, FAQ, MAP_EMBED_URL, MAP_LINK, NAV, REVIEWS, SERVICES, STATS, STEPS, TEAM } from "./landing.data";

@Component({
  selector: "app-root",
  templateUrl: "./landing.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: { "(window:scroll)": "onScroll()" },
  viewProviders: [
    provideIcons({
      lucideArrowRight, lucideBaby, lucideCalendarCheck, lucideCircleCheck, lucideClipboardList, lucideClock, lucideHeartPulse,
      lucideMapPin, lucideMessageCircle, lucideMoon, lucidePhone, lucideShieldCheck, lucideSmile, lucideSmilePlus, lucideSparkles,
      lucideStar, lucideStethoscope, lucideSun,
    }),
  ],
  imports: [NgIcon, ImagePlaceholderComponent, ZardBadgeComponent, ZardButtonComponent, ...ZardAccordionImports, ...ZardCardImports],
})
export class LandingComponent {
  protected readonly bookingUrl = BOOKING_URL;
  protected readonly mapLink = MAP_LINK;
  /** Our own constant (not user input), so it is safe to trust as an iframe source. */
  protected readonly mapUrl = inject(DomSanitizer).bypassSecurityTrustResourceUrl(MAP_EMBED_URL);
  protected readonly clinic = CLINIC;
  protected readonly nav = NAV;
  protected readonly stats = STATS;
  protected readonly steps = STEPS;
  protected readonly services = SERVICES;
  protected readonly benefits = BENEFITS;
  protected readonly team = TEAM;
  protected readonly reviews = REVIEWS;
  protected readonly faq = FAQ;
  protected readonly stars = [1, 2, 3, 4, 5];
  protected readonly whatsappUrl = `https://wa.me/${CLINIC.whatsapp}?text=${encodeURIComponent("Hola! Quisiera consultar por un turno.")}`;

  /** Past the hero: the mobile bottom bar with the booking button appears. */
  protected readonly scrolled = signal(false);
  protected readonly dark = signal(document.documentElement.classList.contains("dark"));

  protected onScroll() {
    this.scrolled.set(window.scrollY > 480);
  }

  protected toggleTheme() {
    const dark = !this.dark();
    this.dark.set(dark);
    document.documentElement.classList.toggle("dark", dark);
    localStorage.setItem("theme", dark ? "dark" : "light");
  }
}
