import { PersonCreateDto, PersonDto } from "../dtos/person.dto";
import {
  DniTypeInterface,
  GenderInterface,
  NationalityInterface,
  PhoneTypeInterface,
} from "../interfaces/person-data.interface";
import { PersonInterface } from "../interfaces/person.interface";
import { PersonDataService } from "../services/person-data.service";
import { inject } from "@angular/core";

export class PersonSerializer {
  private readonly personDataService = inject(PersonDataService);

  toCreateDto(person: PersonInterface): PersonCreateDto {
    return {
      id: person.id,
      firstName: person.firstName,
      lastName: person.lastName,
      dniTypeId: person.dniType.id,
      dni: person.dni,
      birthDate: person.birthDate,
      genderId: person.gender.id,
      nationalityId: person.nationality.id,
      contactEmails: person.contactEmails ? [person.contactEmails] : [],
      contactPhones: [
        {
          phoneType: person.phoneType.id,
          phone: person.phone,
        },
      ],
      address: {
        localityId: person.locality?.id,
        street: person.street,
        number: person.number,
        floor: person.floor,
        apartment: person.apartment,
      },
    };
  }

  toView(person: PersonDto): PersonInterface {
    return {
      id: person.id,
      firstName: person.firstName,
      lastName: person.lastName,
      dniType: this._getDniType(person.dniType),
      dni: person.dni,
      birthDate: person.birthDate,
      gender: this._getGender(person.gender),
      nationality: this._getNationality(person.nationality),
      contactEmails: person.contactEmails[0],
      phoneType: this._getPhoneType(person.contactPhone[0].typePhone),
      phone: person.contactPhone[0].phone,
      country: {
        id: person.address.countryId,
        name: person.address.country,
      },
      province: {
        id: person.address.provinceId,
        name: person.address.province,
      },
      locality: {
        id: person.address.localityId,
        name: person.address.locality,
      },
      street: person.address.street,
      number: person.address.number,
      floor: person.address.floor,
      apartment: person.address.apartment,
    };
  }

  /**
   * Catalog reference built from the name the backend sends: showing it never needs the catalog, and its `id` is resolved
   * (fetching the catalog on first use) only when a form or a save reads it.
   */
  protected _ref<T extends { id: number }>(label: string, key: keyof T & string, list: () => T[]): T {
    return {
      [key]: label,
      get id() {
        return list().find((item) => item[key] == label)?.id;
      },
    } as unknown as T;
  }

  private _getDniType(dniType: string): DniTypeInterface {
    return this._ref<DniTypeInterface>(dniType, "dni", () => this.personDataService.dniTypes());
  }

  private _getGender(gender: string): GenderInterface {
    return this._ref<GenderInterface>(gender, "name", () => this.personDataService.genders());
  }

  private _getNationality(nationality: string): NationalityInterface {
    return this._ref<NationalityInterface>(nationality, "name", () => this.personDataService.nationalities());
  }

  private _getPhoneType(phoneType: string): PhoneTypeInterface {
    return this._ref<PhoneTypeInterface>(phoneType, "name", () => this.personDataService.phoneTypes());
  }
}
