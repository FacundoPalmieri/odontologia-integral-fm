# Landing — Odontología Integral FM

Public, mobile-first landing page of the clinic. Angular 21 + Zard UI + Lucide icons + Tailwind 4, with the same tokens as the app (Florencia Mazzotta theme) so both read as one product.

- `npm install --legacy-peer-deps`, then `npm start` (http://localhost:4300). `npm run build` for production.
- All the text and contact data live in `src/app/landing/landing.data.ts` (placeholders to replace).
- The "Sacar turno" buttons go to `BOOKING_URL` (same file): the public page `/solicitar-turno` of the clinic app (`frontend/`). Change it for the production domain; the app's `environment.landingUrl` points back here.
- Images are placeholders (`app-image-placeholder`): swap each one for an `<img>` when real photos exist.
- Zard components in `src/app/shared/components` are copies of the ones in `frontend/` (same alias `@/shared/...`).
