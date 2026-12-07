import { ChangeDetectionStrategy, Component, computed, signal } from "@angular/core";
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from "@angular/forms";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { lucideArrowLeft, lucideCalendarCheck, lucideCircleCheck, lucideShieldCheck } from "@ng-icons/lucide";
import { environment } from "../../../../../environments/environment";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { ZardDatePickerComponent } from "@/shared/components/date-picker/date-picker.component";
import { ZardFieldImports } from "@/shared/components/field/field.imports";
import { ZardInputComponent } from "@/shared/components/input/input.component";
import { ZardSelectImports } from "@/shared/components/select/select.imports";
import { ZardTextareaComponent } from "@/shared/components/textarea/textarea.component";

const REASONS = ["Control o consulta general", "Limpieza dental", "Dolor o urgencia", "Ortodoncia", "Estética dental", "Implantes o prótesis", "Odontopediatría", "Otro"];
const TIME_SLOTS = ["Mañana (9:00 a 13:00)", "Tarde (14:00 a 19:00)"];
const required = Validators.required;

/**
 * Public page (no login) where a patient asks for an appointment. Mockup for now: the request is not sent anywhere yet,
 * so `submit()` only shows the confirmation. Connect it to the backend when the public endpoint exists.
 */
@Component({
  selector: "app-appointment-request",
  templateUrl: "./appointment-request.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  viewProviders: [provideIcons({ lucideArrowLeft, lucideCalendarCheck, lucideCircleCheck, lucideShieldCheck })],
  imports: [ReactiveFormsModule, NgIcon, ZardButtonComponent, ZardDatePickerComponent, ZardInputComponent, ZardTextareaComponent, ...ZardFieldImports, ...ZardSelectImports],
})
export class AppointmentRequestComponent {
  readonly landingUrl = environment.landingUrl;
  readonly reasons = REASONS;
  readonly timeSlots = TIME_SLOTS;
  readonly minDate = new Date(new Date().setDate(new Date().getDate() + 1));

  readonly form = new FormGroup({
    firstName: new FormControl("", [required]),
    lastName: new FormControl("", [required]),
    dni: new FormControl("", [required, Validators.pattern(/^\d{7,9}$/)]),
    phone: new FormControl("", [required, Validators.minLength(8)]),
    email: new FormControl("", [Validators.email]),
    coverage: new FormControl(""),
    reason: new FormControl<string | null>(null, [required]),
    date: new FormControl<Date | null>(null, [required]),
    timeSlot: new FormControl<string | null>(null, [required]),
    notes: new FormControl(""),
  });

  readonly sent = signal(false);
  readonly firstName = computed(() => this.form.controls.firstName.value);

  submit() {
    if (this.form.invalid) return this.form.markAllAsTouched();
    this.sent.set(true);
  }

  reset() {
    this.form.reset();
    this.sent.set(false);
  }
}
