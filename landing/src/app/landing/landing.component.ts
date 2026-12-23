import { ChangeDetectionStrategy, Component, signal } from "@angular/core";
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
import { ParallaxDirective } from "../shared/directives/parallax.directive";
import { RevealDirective } from "../shared/directives/reveal.directive";
import { ClinicMapComponent } from "@/shared/components/clinic-map/clinic-map.component";
import { ImagePlaceholderComponent } from "@/shared/components/image-placeholder/image-placeholder.component";
import { BENEFITS, BOOKING_URL, CLINIC, FAQ, MAP_CENTER, MAP_LINK, NAV, REVIEWS, SERVICES, STATS, STEPS, TEAM } from "./landing.data";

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
  imports: [NgIcon, ClinicMapComponent, ParallaxDirective, RevealDirective, ImagePlaceholderComponent, ZardBadgeComponent, ZardButtonComponent, ...ZardAccordionImports, ...ZardCardImports],
})
export class LandingComponent {
  protected readonly bookingUrl = BOOKING_URL;
  protected readonly mapLink = MAP_LINK;
  protected readonly mapCenter = MAP_CENTER;
  protected readonly clinic = CLINIC;
  protected readonly nav = NAV;
  protected readonly stats = STATS;
  protected readonly steps = STEPS;
  protected readonly services = SERVICES;
  protected readonly benefits = BENEFITS;
  protected readonly team = TEAM;
  protected readonly reviews = REVIEWS;
  protected readonly faq = FAQ;
  /** Hero title split into words so each one animates in. */
  protected readonly titleWords = [..."Tu sonrisa, en manos de".split(" "), "especialistas."].map((text, i, all) => ({ text, accent: i === all.length - 1 }));
  /** Service panel currently expanded. */
  protected readonly active = signal(0);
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
