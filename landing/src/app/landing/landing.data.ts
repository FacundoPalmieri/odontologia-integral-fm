/** Everything the page says, in one place: replace these placeholders with the clinic's real data. */

/** Public booking page of the clinic app (no login). Change it for the production domain. */
export const BOOKING_URL = "http://localhost:4200/solicitar-turno";

export const CLINIC = {
  name: "Odontología Integral FM",
  phone: "+54 11 5555-0123",
  whatsapp: "5491155550123",
  email: "turnos@odontologiaintegralfm.com",
  address: "Las Heras 2443, Lomas del Mirador, Buenos Aires",
  hours: [
    { days: "Lunes a viernes", time: "9:00 a 19:00" },
    { days: "Sábados", time: "9:00 a 13:00" },
  ],
};

/** Google Maps embed of the clinic (iframe `src` copied from "Compartir > Incorporar un mapa") and the link to open it. */
export const MAP_EMBED_URL =
  "https://www.google.com/maps/embed?pb=!1m18!1m12!1m3!1d15096.202459397378!2d-58.54659363726691!3d-34.65906981865468!2m3!1f0!2f0!3f0!3m2!1i1024!2i768!4f13.1!3m3!1m2!1s0x95bcc8622f3e0a03%3A0xa4a2cc9389ac00a5!2sLas%20Heras%202443%2C%20B1752%20Lomas%20del%20Mirador%2C%20Provincia%20de%20Buenos%20Aires!5e0!3m2!1ses!2sar!4v1796619205888!5m2!1ses!2sar";
export const MAP_LINK = "https://www.google.com/maps/search/?api=1&query=Las+Heras+2443+Lomas+del+Mirador";

export const NAV = [
  { label: "Tratamientos", href: "#tratamientos" },
  { label: "Equipo", href: "#equipo" },
  { label: "Opiniones", href: "#opiniones" },
  { label: "Contacto", href: "#contacto" },
];

export const STATS = [
  { value: "+12", label: "años de experiencia" },
  { value: "+8.000", label: "pacientes atendidos" },
  { value: "4,9", label: "valoración promedio" },
  { value: "6", label: "especialidades" },
];

export const STEPS = [
  { icon: "lucideClipboardList", title: "Completá el formulario", text: "Dejanos tus datos y qué día y horario te quedan mejor. Te lleva un minuto." },
  { icon: "lucideMessageCircle", title: "Te confirmamos", text: "Nuestro equipo te escribe por WhatsApp para confirmar el turno." },
  { icon: "lucideSmile", title: "Venís a tu consulta", text: "Te esperamos sin demoras, con todo el plan de tratamiento claro." },
];

export const SERVICES = [
  { icon: "lucideStethoscope", title: "Odontología general", text: "Controles, limpiezas, arreglos y prevención para cuidar tu salud bucal todo el año." },
  { icon: "lucideSparkles", title: "Estética dental", text: "Blanqueamiento, carillas y diseño de sonrisa con resultados naturales." },
  { icon: "lucideSmilePlus", title: "Ortodoncia", text: "Brackets y alineadores invisibles para adultos, jóvenes y adolescentes." },
  { icon: "lucideShieldCheck", title: "Implantes y prótesis", text: "Recuperá tus piezas con soluciones fijas o removibles, duraderas y cómodas." },
  { icon: "lucideBaby", title: "Odontopediatría", text: "Atención amable y sin miedo para los más chicos de la casa." },
  { icon: "lucideHeartPulse", title: "Endodoncia", text: "Tratamientos de conducto con tecnología actual, sin dolor y en pocas sesiones." },
];

export const BENEFITS = [
  "Turnos online, sin llamadas ni esperas",
  "Plan de tratamiento claro, antes de empezar",
  "Profesionales especialistas en cada área",
  "Esterilización y bioseguridad certificadas",
  "Trabajamos con obras sociales y prepagas",
];

export const TEAM = [
  { name: "Dra. Florencia Mazzotta", role: "Odontología general y estética" },
  { name: "Dr. Martín Acosta", role: "Ortodoncia" },
  { name: "Dra. Lucía Benítez", role: "Odontopediatría" },
];

export const REVIEWS = [
  { name: "Carolina R.", text: "Saqué turno desde el celular en un minuto y me confirmaron enseguida. La atención fue impecable.", stars: 5 },
  { name: "Matías G.", text: "Me explicaron todo el tratamiento antes de empezar y no sentí nada. Súper recomendable.", stars: 5 },
  { name: "Valeria S.", text: "Llevé a mis hijos y salieron felices. Un trato muy cálido con los chicos.", stars: 5 },
];

export const FAQ = [
  { q: "¿Cómo saco un turno?", a: "Tocá “Sacar turno”, completá el formulario con tus datos y el horario que prefieras. Te confirmamos por WhatsApp." },
  { q: "¿Trabajan con obras sociales o prepagas?", a: "Sí. Indicá tu cobertura en el formulario y te confirmamos si está incluida y qué prestaciones cubre." },
  { q: "¿Qué pasa si necesito cancelar o reprogramar?", a: "Escribinos por WhatsApp con al menos 24 horas de anticipación y lo reprogramamos sin cargo." },
  { q: "¿Atienden urgencias?", a: "Sí. Si tenés dolor o un golpe, llamanos y te damos el primer horario disponible." },
  { q: "¿Es la primera vez? ¿Qué tengo que llevar?", a: "Solo tu DNI y el carnet de tu obra social si tenés. Si hay estudios previos, traelos." },
];
