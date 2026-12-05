import { inject, Injectable, signal } from "@angular/core";
import { PersonDataService } from "./person-data.service";

/** Avatars of people (the patient id is the person id), fetched once and shared by every list that shows them. */
@Injectable({ providedIn: "root" })
export class AvatarService {
  private readonly personData = inject(PersonDataService);
  private readonly cache = signal<Record<number, string>>({});
  private readonly requested = new Set<number>();

  /** Image of a person, or "" while it loads or when there is none (read it in a template: it updates on load). */
  get(id?: number | null): string {
    return (id && this.cache()[id]) || "";
  }

  /** Fetches the avatars not requested yet. */
  load(ids: (number | null | undefined)[]): void {
    ids.forEach((id) => {
      if (!id || this.requested.has(id)) return;
      this.requested.add(id);
      this.personData.getAvatar(id).subscribe((avatar) => avatar && this.cache.update((all) => ({ ...all, [id]: avatar })));
    });
  }
}
