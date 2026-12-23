import { afterNextRender, ChangeDetectionStrategy, Component, DestroyRef, ElementRef, inject, input, viewChild } from "@angular/core";
import type { Map as MapLibreMap } from "maplibre-gl";

/** OpenFreeMap vector style used as the base; every layer is recolored with the site's theme tokens. */
const STYLE_URL = "https://tiles.openfreemap.org/styles/positron";

const raw = (name: string) => getComputedStyle(document.documentElement).getPropertyValue(name).trim();

/** A theme token as opaque `#rrggbb`: translucent tokens (the dark `--border`) are flattened over `--background`. */
function token(name: string): string {
  const ctx = document.createElement("canvas").getContext("2d", { willReadFrequently: true })!;
  ctx.fillStyle = raw("--background");
  ctx.fillRect(0, 0, 1, 1);
  ctx.fillStyle = raw(name);
  ctx.fillRect(0, 0, 1, 1);
  const [r, g, b] = ctx.getImageData(0, 0, 1, 1).data;
  return `#${[r, g, b].map((v) => v.toString(16).padStart(2, "0")).join("")}`;
}

/** Blends two hex colors (`t` = share of `b`), so water, parks and roads derive from the brand tokens instead of new hex values. */
const mix = (a: string, b: string, t: number) => {
  const channels = (hex: string) => [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16));
  const [x, y] = [channels(a), channels(b)];
  return `rgb(${x.map((v, i) => Math.round(v + (y[i] - v) * t)).join(",")})`;
};

/** Paints the whole basemap with the current theme (light or dark). */
function applyTheme(map: MapLibreMap) {
  const bg = token("--background");
  const card = token("--card");
  const border = token("--border");
  const primary = token("--primary");
  const muted = token("--muted-foreground");
  // roads read as light strips on the light theme and as softly lit ones on the dark theme
  const road = document.documentElement.classList.contains("dark") ? border : card;
  const set = (id: string, prop: string, value: string) => map.getLayer(id) && map.setPaintProperty(id, prop as never, value as never);

  for (const layer of map.getStyle().layers) {
    const { id, type } = layer;
    if (type === "background") set(id, "background-color", bg);
    else if (type === "symbol") {
      set(id, "text-color", muted);
      set(id, "text-halo-color", bg);
    } else if (id.startsWith("water")) set(id, type === "line" ? "line-color" : "fill-color", mix(bg, primary, 0.16));
    else if (id === "park" || id.startsWith("landcover")) set(id, "fill-color", mix(bg, token("--accent"), 0.7));
    else if (id === "building") {
      set(id, "fill-color", mix(bg, border, 0.6));
      set(id, "fill-outline-color", mix(bg, border, 0.9));
    }
    else if (id.startsWith("landuse")) set(id, "fill-color", mix(bg, border, 0.25));
    else if (type === "line" && id.startsWith("boundary")) set(id, "line-color", border);
    else if (type === "line" && /casing/.test(id)) set(id, "line-color", border);
    else if (type === "line" && /railway|path|pier/.test(id)) set(id, "line-color", border);
    else if (type === "line") set(id, "line-color", road);
  }
}

/** The clinic on a MapLibre map (OpenFreeMap tiles) dressed in the site's colors; follows the light/dark switch. */
@Component({
  selector: "app-clinic-map",
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: { class: "bg-muted relative block overflow-hidden rounded-2xl border" },
  template: `<div #container style="position: absolute; inset: 0" role="region" [attr.aria-label]="label()"></div>`,
})
export class ClinicMapComponent {
  /** `[longitude, latitude]`. */
  readonly center = input.required<[number, number]>();
  readonly zoom = input(16);
  readonly label = input("Mapa de ubicación");
  private readonly container = viewChild.required<ElementRef<HTMLElement>>("container");
  private readonly destroyRef = inject(DestroyRef);

  constructor() {
    afterNextRender(async () => {
      const { Map, Marker, NavigationControl, setWorkerUrl } = await import("maplibre-gl");
      // the worker is served as a static asset (see angular.json): the dev server cannot resolve it from the bundle
      setWorkerUrl(new URL("maplibre/maplibre-gl-worker.mjs", document.baseURI).href);
      const map = new Map({
        container: this.container().nativeElement,
        style: STYLE_URL,
        center: this.center(),
        zoom: this.zoom(),
        attributionControl: { compact: true },
        // keeps page scrolling usable on phones: one finger scrolls the page, two move the map
        cooperativeGestures: true,
        locale: {
          "CooperativeGesturesHandler.WindowsHelpText": "Usá Ctrl + scroll para acercar el mapa",
          "CooperativeGesturesHandler.MacHelpText": "Usá ⌘ + scroll para acercar el mapa",
          "CooperativeGesturesHandler.MobileHelpText": "Usá dos dedos para mover el mapa",
        },
      });
      map.addControl(new NavigationControl({ showCompass: false }), "top-right");

      const pin = document.createElement("div");
      pin.className = "text-primary drop-shadow-md";
      pin.innerHTML = `<svg width="36" height="46" viewBox="0 0 24 30" fill="currentColor" aria-hidden="true"><path d="M12 0C5.4 0 0 5.2 0 11.7 0 20.5 12 30 12 30s12-9.5 12-18.3C24 5.2 18.6 0 12 0z"/><circle cx="12" cy="11.5" r="4.5" fill="var(--primary-foreground)"/></svg>`;
      new Marker({ element: pin, anchor: "bottom" }).setLngLat(this.center()).addTo(map);

      // `isStyleLoaded()` is false while tiles load, so track the style itself
      let styleReady = false;
      map.on("style.load", () => {
        styleReady = true;
        applyTheme(map);
      });
      const observer = new MutationObserver(() => styleReady && applyTheme(map));
      observer.observe(document.documentElement, { attributes: true, attributeFilter: ["class"] });

      this.destroyRef.onDestroy(() => {
        observer.disconnect();
        map.remove();
      });
    });
  }
}
