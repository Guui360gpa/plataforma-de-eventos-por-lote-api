import type { EventStatus, RegistrationStatus } from '../api/types';
import { Badge } from './ui';

const labels = {
  DRAFT: ['Rascunho', 'amber'],
  PUBLISHED: ['Publicado', 'green'],
  CANCELED: ['Cancelado', 'red'],
  CONFIRMED: ['Confirmada', 'green'],
} as const;

/** Status de evento ou de inscrição; `registration` ajusta o gênero ("Cancelada"). */
export function StatusBadge({ status, registration = false }: { status: EventStatus | RegistrationStatus; registration?: boolean }) {
  const [label, tone] = labels[status];
  return <Badge tone={tone}>{registration && status === 'CANCELED' ? 'Cancelada' : label}</Badge>;
}
