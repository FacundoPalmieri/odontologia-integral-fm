export interface EnvironmentInterface {
  apiUrl: string;
  wsUrl: string;
  /** Where the brand theme is read from at startup: a static file today, an API endpoint later. */
  themeUrl: string;
  /** Public landing page of the clinic (linked from the public booking page). */
  landingUrl: string;
}
