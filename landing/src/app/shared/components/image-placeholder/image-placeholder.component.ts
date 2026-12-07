import { ChangeDetectionStrategy, Component, computed, input } from "@angular/core";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { lucideImage } from "@ng-icons/lucide";
import type { ClassValue } from "clsx";
import { mergeClasses } from "@/shared/utils/merge-classes";

/** Stand-in for a photo until real images exist: a soft framed box with an icon and a caption. Size it with `class`. */
@Component({
  selector: "app-image-placeholder",
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [NgIcon],
  viewProviders: [provideIcons({ lucideImage })],
  host: { "[class]": "classes()", role: "img", "[attr.aria-label]": "'Imagen: ' + label()" },
  template: `
    <ng-icon name="lucideImage" class="text-primary/60 text-3xl" />
    <span class="text-muted-foreground text-xs font-medium">Imagen · {{ label() }}</span>
  `,
})
export class ImagePlaceholderComponent {
  readonly label = input("Foto");
  readonly class = input<ClassValue>("");
  protected readonly classes = computed(() =>
    mergeClasses("from-secondary to-accent border-border flex flex-col items-center justify-center gap-2 rounded-2xl border border-dashed bg-linear-to-br", this.class()),
  );
}
