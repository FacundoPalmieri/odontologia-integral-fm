/** Global `.status-*` class (styles/_components.scss) of each appointment status. */
export const APPOINTMENT_STATUS_CLASS: Record<string, string> = {
  Agendado: "status-scheduled",
  "En espera": "status-waiting",
  "En consulta": "status-in-consultation",
  "Pendiente de pago": "status-payment-pending",
  Finalizada: "status-finished",
  Cancelada: "status-canceled",
};
