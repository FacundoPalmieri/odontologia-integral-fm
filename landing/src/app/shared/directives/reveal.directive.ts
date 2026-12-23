import { afterNextRender, Directive, ElementRef, inject, input, numberAttribute } from "@angular/core";

/** Fades the element in (a soft blur that clears) the first time it scrolls into view. `appReveal` = optional delay in ms. */
@Directive({
  selector: "[appReveal]",
  host: { class: "reveal", "[style.--reveal-delay.ms]": "delay()" },
})
export class RevealDirective {
  private readonly el = inject<ElementRef<HTMLElement>>(ElementRef).nativeElement;
  readonly delay = input(0, { alias: "appReveal", transform: numberAttribute });

  constructor() {
    afterNextRender(() => {
      const observer = new IntersectionObserver(
        ([entry]) => {
          if (!entry.isIntersecting) return;
          this.el.classList.add("is-visible");
          observer.disconnect();
        },
        { threshold: 0.12, rootMargin: "0px 0px -8% 0px" },
      );
      observer.observe(this.el);
    });
  }
}
