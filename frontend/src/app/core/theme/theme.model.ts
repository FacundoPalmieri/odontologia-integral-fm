/** Color tokens a theme may set; each one maps to the CSS variable of the same name (`--primary`, `--muted-foreground`, ...). */
export const THEME_TOKENS = [
  "background", "foreground", "card", "card-foreground", "popover", "popover-foreground",
  "primary", "primary-foreground", "secondary", "secondary-foreground", "muted", "muted-foreground",
  "accent", "accent-foreground", "destructive", "destructive-foreground", "success", "warning", "info",
  "border", "input", "ring", "chart-1", "chart-2", "chart-3", "chart-4", "chart-5",
  "sidebar", "sidebar-foreground", "sidebar-primary", "sidebar-primary-foreground",
  "sidebar-accent", "sidebar-accent-foreground", "sidebar-border", "sidebar-ring",
] as const;

export type ThemeToken = (typeof THEME_TOKENS)[number];

/**
 * Colors of one color scheme. Every token is optional (missing ones keep the defaults of `styles.css`); the minimum
 * for a brand is `primary` and `ring`: `primary-foreground` (readable text), the sidebar and chart equivalents are derived.
 */
export type ThemeColors = Partial<Record<ThemeToken, string>>;

/** Contract of a theme file (`public/theme.json`, `public/themes/*.json`) and, later, of the backend theme endpoint. */
export interface ThemeConfig {
  /** CSS length, e.g. `0.5rem`. */
  radius?: string;
  light: ThemeColors;
  dark: ThemeColors;
}
