import { afterNextRender, DestroyRef, Directive, ElementRef, inject, input, numberAttribute } from "@angular/core";

/** Moves the element slower (or faster, negative) than the scroll: `appParallax` = speed, e.g. 0.08. Off with reduced motion. */
@Directive({ selector: "[appParallax]", host: { class: "will-change-transform" } })
export class ParallaxDirective {
  private readonly el = inject<ElementRef<HTMLElement>>(ElementRef).nativeElement;
  private readonly destroyRef = inject(DestroyRef);
  readonly speed = input(0.08, { alias: "appParallax", transform: numberAttribute });

  constructor() {
    afterNextRender(() => {
      if (matchMedia("(prefers-reduced-motion: reduce)").matches) return;
      let frame = 0;
      const update = () => {
        frame = 0;
        const rect = this.el.getBoundingClientRect();
        // distance of the element's center from the viewport's center
        const offset = rect.top - parseFloat(this.el.style.getPropertyValue("--py") || "0") + rect.height / 2 - innerHeight / 2;
        const shift = Math.max(-40, Math.min(40, -offset * this.speed())); // capped so it never leaves its container
        this.el.style.setProperty("--py", `${shift.toFixed(1)}px`);
        this.el.style.transform = "translate3d(0, var(--py), 0)";
      };
      const onScroll = () => (frame ||= requestAnimationFrame(update));
      update();
      addEventListener("scroll", onScroll, { passive: true });
      this.destroyRef.onDestroy(() => {
        removeEventListener("scroll", onScroll);
        cancelAnimationFrame(frame);
      });
    });
  }
}
