import { Pipe, PipeTransform } from "@angular/core";
import { ICON_MAP } from "../utils/icon-map";

/** `<ng-icon [name]="'user' | lucideIcon">`: resolves a Tabler-style key to its registered Lucide icon; Lucide names pass through. */
@Pipe({ name: "lucideIcon" })
export class LucideIconPipe implements PipeTransform {
  transform(key: string | null | undefined): string {
    if (key?.startsWith("lucide")) return key;
    return (key && ICON_MAP[key]) || "lucideCircle";
  }
}
