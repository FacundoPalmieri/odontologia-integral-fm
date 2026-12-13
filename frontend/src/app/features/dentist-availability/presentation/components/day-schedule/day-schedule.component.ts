import { Component, input, output } from "@angular/core";
import { NgTemplateOutlet } from "@angular/common";
import { FormGroup, ReactiveFormsModule } from "@angular/forms";
import { ZardDatePickerComponent } from "@/shared/components/date-picker/date-picker.component";
import { ZardDropdownImports } from "@/shared/components/dropdown/dropdown.imports";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { ZardSelectImports } from "@/shared/components/select/select.imports";
import { ZardSwitchComponent } from "@/shared/components/switch/switch.component";
import { ZardTooltipImports } from "@/shared/components/tooltip/tooltip.imports";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { lucideCalendarDays, lucideCalendarRange, lucideClock, lucideCopy, lucideEllipsis, lucideHourglass, lucideTrash2 } from "@ng-icons/lucide";

export type CopyMode = "active" | "weekdays" | "all";

/**
 * One availability day as a single compact row: on/off switch (or date for a specific day), start–end time,
 * optional break, appointment length and a "more" menu (copy this schedule to other days / remove).
 * Used for weekly days (has an `isWorking` control and a title) and for specific days (has a `specificDate` control).
 */
@Component({
  viewProviders: [provideIcons({ lucideCalendarDays, lucideCalendarRange, lucideClock, lucideCopy, lucideEllipsis, lucideHourglass, lucideTrash2 })],
  selector: "app-day-schedule",
  templateUrl: "./day-schedule.component.html",
  imports: [
    ...ZardTooltipImports,
    NgTemplateOutlet,
    ReactiveFormsModule,
    NgIcon,
    ...ZardSelectImports,
    ...ZardDropdownImports,
    ZardSwitchComponent,
    ZardButtonComponent,
    ZardDatePickerComponent,
  ],
})
export class DayScheduleComponent {
  group = input.required<FormGroup>();
  title = input<string>();
  minDate = input<Date>();
  removable = input(false);
  remove = output<void>();
  copyTo = output<CopyMode>();

  readonly durations = [15, 30, 45, 60];
  /** Every 15 minutes from 06:00 to 23:45; the value is minutes since midnight. */
  readonly timeOptions = Array.from({ length: 72 }, (_, i) => {
    const value = 360 + i * 15;
    const pad = (n: number) => String(n).padStart(2, "0");
    return { value, label: `${pad(Math.floor(value / 60))}:${pad(value % 60)}` };
  });

  minutesOf(date: Date | null): number | null {
    return date ? new Date(date).getHours() * 60 + new Date(date).getMinutes() : null;
  }

  /** Sets a time control (stored as a Date) from minutes since midnight. */
  setTime(controlName: string, minutes: number): void {
    const control = this.group().get(controlName)!;
    const date = new Date(control.value);
    date.setHours(Math.floor(minutes / 60), minutes % 60);
    control.setValue(date);
    control.markAsDirty();
  }
}
