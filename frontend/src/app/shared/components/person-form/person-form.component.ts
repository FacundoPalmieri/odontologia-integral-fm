import { Component, inject, Input, OnInit, OnDestroy, signal, Output, EventEmitter } from "@angular/core";

import { FormControl, FormGroup, ReactiveFormsModule, Validators } from "@angular/forms";
import { CountryInterface, DniTypeInterface, GenderInterface, LocalityInterface, NationalityInterface, PhoneTypeInterface, ProvinceInterface } from "../../interfaces/person-data.interface";
import { PersonInterface } from "../../interfaces/person.interface";
import { PersonDataService } from "../../services/person-data.service";
import { Subject, takeUntil } from "rxjs";
import { ApiResponseInterface } from "../../interfaces/api-response.interface";
import { ZardDatePickerComponent } from "@/shared/components/date-picker/date-picker.component";
import { ZardFieldImports } from "@/shared/components/field/field.imports";
import { provideIcons } from "@ng-icons/core";
import { ZardInputComponent } from "@/shared/components/input/input.component";
import { ZardSelectImports } from "@/shared/components/select/select.imports";
import { lucideBuilding, lucideCircleUser, lucideIdCard, lucideMail, lucideMap, lucideMapPin, lucidePhone, lucideUserRound, lucideVenusAndMars } from "@ng-icons/lucide";

@Component({
  viewProviders: [provideIcons({ lucideBuilding, lucideCircleUser, lucideIdCard, lucideMail, lucideMap, lucideMapPin, lucidePhone, lucideUserRound, lucideVenusAndMars })],
  selector: "app-person-form",
  templateUrl: "./person-form.component.html",
  standalone: true,
  imports: [
    ReactiveFormsModule,
    ...ZardSelectImports,
    ZardInputComponent,
    ZardDatePickerComponent,
    ...ZardFieldImports,
  ],
})
export class PersonFormComponent implements OnInit, OnDestroy {
  private readonly _destroy$ = new Subject<void>();

  private _person!: PersonInterface;

  @Input({ required: true })
  set person(value: PersonInterface) {
    this._person = value;
    if (value) {
      this.personForm.patchValue(value);

      if (value.country) {
        this._getProvincesByCountryId(value.country.id);
      }

      if (value.province) {
        this._getLocalitiesByProvinceId(value.province.id);
      }
    }
  }

  @Output() formValid = new EventEmitter<boolean>();
  @Output() formValue = new EventEmitter<PersonInterface>();

  personDataService = inject(PersonDataService);

  personForm: FormGroup = new FormGroup({
    id: new FormControl<number>(0, [Validators.required]),
    firstName: new FormControl<string>("", [
      Validators.required,
      Validators.maxLength(30),
    ]),
    lastName: new FormControl<string>("", [
      Validators.required,
      Validators.maxLength(30),
    ]),
    dniType: new FormControl<DniTypeInterface | null>(null, [
      Validators.required,
    ]),
    dni: new FormControl<string | null>("", [
      Validators.required,
      Validators.maxLength(30),
    ]),
    birthDate: new FormControl<Date | null>(null, [Validators.required]),
    gender: new FormControl<GenderInterface | null>(null, [
      Validators.required,
    ]),
    nationality: new FormControl<NationalityInterface | null>(null, [
      Validators.required,
    ]),
    country: new FormControl<CountryInterface | null>(null, [
      Validators.required,
    ]),
    province: new FormControl<ProvinceInterface | null>(null, [
      Validators.required,
    ]),
    locality: new FormControl<LocalityInterface | null>(null, [
      Validators.required,
    ]),
    street: new FormControl<string | null>("", [
      Validators.required,
      Validators.maxLength(30),
    ]),
    number: new FormControl<number | null>(null, [Validators.required]),
    floor: new FormControl<number | null>(null, [
      Validators.min(0),
      Validators.max(99),
    ]),
    apartment: new FormControl<string | null>(null, [Validators.maxLength(2)]),
    contactEmails: new FormControl<string>("", [
      Validators.email,
      Validators.required,
      Validators.maxLength(50),
    ]),
    phoneType: new FormControl<PhoneTypeInterface | null>(null, [
      Validators.required,
    ]),
    phone: new FormControl<number | null>(null, [
      Validators.required,
      Validators.maxLength(20),
    ]),
  });
  maxDate = new Date();

  countries = signal<CountryInterface[]>([]);
  localities = signal<LocalityInterface[]>([]);
  provinces = signal<ProvinceInterface[]>([]);

  constructor() {}

  ngOnInit(): void {
    this.personForm.statusChanges
      .pipe(takeUntil(this._destroy$))
      .subscribe(() => {
        this.formValid.emit(this.personForm.valid);
      });

    this.personForm.valueChanges
      .pipe(takeUntil(this._destroy$))
      .subscribe(() => {
        if (this.personForm.valid) {
          this.formValue.emit(this.personForm.value as PersonInterface);
        }
      });

    this.personForm
      .get("country")
      ?.valueChanges.pipe(takeUntil(this._destroy$))
      .subscribe((country: CountryInterface) => {
        if (country) {
          this._getProvincesByCountryId(country.id);
        } else {
          this.provinces.set([]);
        }
      });

    this.personForm
      .get("province")
      ?.valueChanges.pipe(takeUntil(this._destroy$))
      .subscribe((province: ProvinceInterface) => {
        if (province) {
          this._getLocalitiesByProvinceId(province.id);
        } else {
          this.localities.set([]);
        }
      });
  }

  ngOnDestroy(): void {
    this._destroy$.next();
    this._destroy$.complete();
  }

  compare = (
    item1:
      | GenderInterface
      | LocalityInterface
      | NationalityInterface
      | ProvinceInterface
      | CountryInterface
      | DniTypeInterface
      | PhoneTypeInterface
      | null,
    item2:
      | GenderInterface
      | LocalityInterface
      | NationalityInterface
      | ProvinceInterface
      | CountryInterface
      | DniTypeInterface
      | PhoneTypeInterface
      | null,
  ): boolean => {
    return item1 && item2 ? item1.id === item2.id : item1 === item2;
  };

  get person(): PersonInterface {
    return this._person;
  }

  get formData(): PersonInterface {
    return this.personForm.value as PersonInterface;
  }

  get isFormValid(): boolean {
    return this.personForm.valid;
  }

  private _getProvincesByCountryId(id: number) {
    this.personDataService
      .getProvinceByCountryId(id)
      .pipe(takeUntil(this._destroy$))
      .subscribe((response: ApiResponseInterface<ProvinceInterface[]>) => {
        this.provinces.set(response.data);
      });
  }

  private _getLocalitiesByProvinceId(id: number) {
    this.personDataService
      .getLocalityByProvinceId(id)
      .pipe(takeUntil(this._destroy$))
      .subscribe((response: ApiResponseInterface<LocalityInterface[]>) => {
        this.localities.set(response.data);
      });
  }
}
