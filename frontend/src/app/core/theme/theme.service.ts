import { Injectable } from "@angular/core";
import { environment } from "../../environments/environment";
import { THEME_TOKENS, ThemeColors, ThemeConfig, ThemeToken } from "./theme.model";

const STORAGE_KEY = "themeConfig";
const STYLE_ID = "app-theme";
const FETCH_TIMEOUT_MS = 2000;

/** Colors the app accepts from outside: hex or rgb/hsl/oklch. Anything else is ignored (the value ends up inside a style sheet). */
const COLOR = /^(#[0-9a-f]{3,8}|(?:rgb|hsl|oklch)a?\([0-9a-z .,%/-]+\))$/i;
const LENGTH = /^\d+(\.\d+)?(rem|px)$/;

/**
 * Brand theme loaded at startup from `environment.themeUrl` (static `theme.json` today, an API endpoint later: only
 * the URL changes) and applied as CSS variables. The last good copy is cached so the next load paints with the right
 * colors immediately; if the request fails or is slow, the cache (or the defaults of `styles.css`) is used.
 */
@Injectable({ providedIn: "root" })
export class ThemeService {
  /** Applies the cached theme right away, then refreshes it from the source (used as app initializer). */
  async init(): Promise<void> {
    const cached = this.readCache();
    if (cached) this.apply(cached);

    try {
      const response = await fetch(environment.themeUrl, { signal: AbortSignal.timeout(FETCH_TIMEOUT_MS), cache: "no-cache" });
      if (!response.ok) return;
      const config = (await response.json()) as ThemeConfig;
      this.apply(config);
      localStorage.setItem(STORAGE_KEY, JSON.stringify(config));
    } catch {
      // keep the cached or default theme
    }
  }

  private readCache(): ThemeConfig | null {
    try {
      return JSON.parse(localStorage.getItem(STORAGE_KEY) ?? "null");
    } catch {
      return null;
    }
  }

  /** Writes the validated variables of both schemes into a style element (`:root` for light, `.dark` for dark). */
  private apply(config: ThemeConfig): void {
    const radius = config.radius && LENGTH.test(config.radius) ? `--radius: ${config.radius};` : "";
    const css = `:root { ${radius} ${this.variables(config.light)} }\n.dark { ${this.variables(config.dark)} }`;

    let style = document.getElementById(STYLE_ID);
    if (!style) {
      style = document.createElement("style");
      style.id = STYLE_ID;
      document.head.appendChild(style);
    }
    style.textContent = css;
  }

  private variables(colors?: ThemeColors): string {
    if (!colors) return "";
    const valid = (token: ThemeToken) => (colors[token] && COLOR.test(colors[token]!) ? colors[token] : undefined);
    const own = Object.fromEntries(THEME_TOKENS.map((token) => [token, valid(token)]).filter(([, value]) => value)) as ThemeColors;

    // Derived from the brand colors unless the theme sets them explicitly.
    const { primary, ring } = own;
    const foreground = own["primary-foreground"] ?? (primary ? this.readableOn(primary) : undefined);
    const derived: ThemeColors = {
      "primary-foreground": foreground,
      "sidebar-primary": primary,
      "sidebar-primary-foreground": foreground,
      "chart-1": primary,
      "sidebar-ring": ring,
      "chart-2": ring,
      "accent-foreground": own.accent ? primary : undefined,
    };

    return Object.entries({ ...derived, ...own })
      .filter(([, value]) => value)
      .map(([token, value]) => `--${token}: ${value};`)
      .join(" ");
  }

  /** White or near-black, whichever reads better on `background` (hex only; other formats keep the default). */
  private readableOn(background: string): string | undefined {
    const hex = background.match(/^#([0-9a-f]{3}|[0-9a-f]{6})$/i)?.[1];
    if (!hex) return undefined;
    const full = hex.length === 3 ? [...hex].map((c) => c + c).join("") : hex;
    const [r, g, b] = [0, 2, 4].map((i) => parseInt(full.slice(i, i + 2), 16) / 255);
    const lin = (c: number) => (c <= 0.03928 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4);
    const luminance = 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b);
    return luminance > 0.4 ? "#1a1014" : "#ffffff";
  }
}
