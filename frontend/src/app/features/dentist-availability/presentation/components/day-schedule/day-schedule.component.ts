import { Component, input, linkedSignal, output } from "@angular/core";
import { DatePipe, DecimalPipe } from "@angular/common";
import { FormGroup, ReactiveFormsModule } from "@angular/forms";
import { MatButtonModule } from "@angular/material/button";
import { MatChipsModule } from "@angular/material/chips";
import { MatDatepickerModule } from "@angular/material/datepicker";
import { MatExpansionModule } from "@angular/material/expansion";
import { MatFormFieldModule } from "@angular/material/form-field";
import { MatInputModule } from "@angular/material/input";
import { MatSlideToggleModule } from "@angular/material/slide-toggle";
import { MatSelectModule } from "@angular/material/select";
import { MatTooltipModule } from "@angular/material/tooltip";
import { IconsModule } from "../../../../../core/modules/tabler-icons.module";

/**
 * One availability day as a Material expansion panel: a one-line summary in the header and
 * the editable fields in the body. Used for weekly days (has an `isWorking` control and a title)
 * and for specific days (has a `specificDate` control).
 */
@Component({
  selector: "app-day-schedule",
  templateUrl: "./day-schedule.component.html",
  imports: [
    DatePipe,
    DecimalPipe,
    ReactiveFormsModule,
    MatButtonModule,
    MatChipsModule,
    MatDatepickerModule,
    MatExpansionModule,
    MatFormFieldModule,
    MatInputModule,
    MatSlideToggleModule,
    MatSelectModule,
    MatTooltipModule,
    IconsModule,
  ],
})
export class DayScheduleComponent {
  group = input.required<FormGroup>();
  title = input<string>();
  minDate = input<Date>();
  /** Whether the host wants this panel open; the panel also opens/closes by itself and reports it via `toggled`. */
  expanded = input(false);
  open = linkedSignal(() => this.expanded());
  showCopy = input(false);
  removable = input(false);
  toggled = output<boolean>();
  remove = output<void>();
  copyToAll = output<void>();

  readonly durations = [15, 30, 45, 60];
  readonly hours = Array.from({ length: 18 }, (_, i) => i + 6);
  readonly minutes = [0, 15, 30, 45];
  readonly timeFields = [
    { control: "startTime", label: "Inicio", isBreak: false },
    { control: "endTime", label: "Fin", isBreak: false },
    { control: "breakStartTime", label: "Inicio del descanso", isBreak: true },
    { control: "breakEndTime", label: "Fin del descanso", isBreak: true },
  ];

  /** Updates the hour or minute of a time control (stored as a Date). */
  setTime(controlName: string, part: "hour" | "minute", value: number): void {
    const control = this.group().get(controlName)!;
    const date = new Date(control.value);
    if (part === "hour") date.setHours(value);
    else date.setMinutes(value);
    control.setValue(date);
    control.markAsDirty();
  }
}
