import { HttpClient } from "@angular/common/http";
import { inject, Injectable } from "@angular/core";
import { Observable } from "rxjs";
import { environment } from "../../../environments/environment";
import { ApiResponseInterface } from "../../../shared/interfaces/api-response.interface";
import { CatalogTreeResponse } from "../data/interfaces/catalog-tree.interface";
import { ClinicalContextResponse, ProsthesisResponse } from "../data/interfaces/clinical-context.interface";
import { ConsultationInstanceRequest, ConsultationInstanceResponse } from "../data/interfaces/consultation-instance.interface";

/**
 * Service for managing consultation instances.
 *
 * This service handles operations related to consultation instances,
 * including creating new instances and retrieving their details.
 */
@Injectable({ providedIn: "root" })
export class ConsultationInstanceService {
  http = inject(HttpClient);
  apiUrl = environment.apiUrl;

  /**
   * Creates a new consultation instance.
   *
   * @param instance - The consultation instance data to create.
   * @returns Observable with the id of the created consultation instance.
   */
  createConsultationInstance(instance: ConsultationInstanceRequest): Observable<ApiResponseInterface<number>> {
    return this.http.post<ApiResponseInterface<number>>(
      `${this.apiUrl}/consultation-instance`,
      instance
    );
  }

  /**
   * Retrieves what the patient has open (treatments and in-progress prestations with their steps).
   *
   * @param patientId - The ID of the patient.
   * @returns Observable with the clinical context.
   */
  getClinicalContext(patientId: number): Observable<ApiResponseInterface<ClinicalContextResponse>> {
    return this.http.get<ApiResponseInterface<ClinicalContextResponse>>(
      `${this.apiUrl}/consultation-instance/patient/${patientId}`
    );
  }

  /**
   * Retrieves the details of a consultation instance by its ID.
   *
   * @param id - The ID of the consultation instance.
   * @returns Observable with the consultation instance details.
   */
  getConsultationInstance(id: number): Observable<ApiResponseInterface<ConsultationInstanceResponse>> {
    return this.http.get<ApiResponseInterface<ConsultationInstanceResponse>>(
      `${this.apiUrl}/consultation-instance/${id}`
    );
  }

  /**
   * Retrieves the dentist's clinical catalog as a tree (treatments with their prestations, steps and price).
   *
   * @param consultationInstanceId - Only when correcting an instance: uses its dentist and date. Omit for a new one.
   * @returns Observable with the catalog tree.
   */
  getCatalogTree(consultationInstanceId?: number): Observable<ApiResponseInterface<CatalogTreeResponse>> {
    return this.http.get<ApiResponseInterface<CatalogTreeResponse>>(
      `${this.apiUrl}/consultation-instance/catalog-tree`,
      { params: consultationInstanceId ? { consultationInstanceId } : {} }
    );
  }

  /**
   * Retrieves the patient's current prostheses, the ones a repair (Compostura, Agregado, Rebasado, Refuerzo) can act on.
   *
   * @param patientId - The ID of the patient.
   * @returns Observable with one item per prosthesis (empty when there is none).
   */
  getProstheses(patientId: number): Observable<ApiResponseInterface<ProsthesisResponse[]>> {
    return this.http.get<ApiResponseInterface<ProsthesisResponse[]>>(
      `${this.apiUrl}/consultation-instance/patient/${patientId}/prostheses`
    );
  }
}
