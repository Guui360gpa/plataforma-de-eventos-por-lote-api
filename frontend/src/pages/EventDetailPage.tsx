import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { errorMessage } from '../api/client';
import { batchesApi, eventsApi, registrationsApi } from '../api/endpoints';
import type { BatchResponse } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { formatDateTime, formatMoney } from '../components/format';
import { StatusBadge } from '../components/StatusBadge';
import { Alert, Badge, Button, Card, EmptyState, Loading } from '../components/ui';
import { useAsync } from '../components/useAsync';

function batchSituation(batch: BatchResponse) {
  if (batch.onSale) return <Badge tone="green">À venda</Badge>;
  if (batch.totAvailable === 0) return <Badge tone="red">Esgotado</Badge>;
  return <Badge>Fora do período de venda</Badge>;
}

export function EventDetailPage() {
  const eventId = Number(useParams().id);
  const { user } = useAuth();
  const isParticipant = user?.role === 'PARTICIPANT';

  const details = useAsync(
    () => Promise.all([eventsApi.get(eventId), batchesApi.list(eventId)]),
    [eventId],
  );
  const mine = useAsync(
    () => (isParticipant ? registrationsApi.listMine() : Promise.resolve([])),
    [isParticipant],
  );
  const [registering, setRegistering] = useState(false);
  const [feedback, setFeedback] = useState<{ tone: 'error' | 'success'; text: string } | null>(null);

  if (details.loading) return <Loading />;
  if (details.error || !details.data) return <Alert>{details.error}</Alert>;
  const [event, batches] = details.data;

  const registered = mine.data?.some((r) => r.eventId === eventId && r.status === 'CONFIRMED');
  const canRegister = event.status === 'PUBLISHED' && batches.some((b) => b.onSale);

  async function register() {
    setRegistering(true);
    setFeedback(null);
    try {
      const registration = await registrationsApi.register(eventId);
      setFeedback({ tone: 'success', text: `Inscrição confirmada no ${registration.batchName}.` });
      await Promise.all([details.reload(), mine.reload()]);
    } catch (e) {
      setFeedback({ tone: 'error', text: errorMessage(e) });
    } finally {
      setRegistering(false);
    }
  }

  return (
    <div className="space-y-6">
      <div>
        <div className="flex flex-wrap items-center gap-2">
          <h1 className="text-2xl font-semibold">{event.title}</h1>
          <StatusBadge status={event.status} />
        </div>
        <p className="mt-1 text-sm text-slate-600">
          {formatDateTime(event.startDate)} até {formatDateTime(event.endDate)} · {event.local} · por {event.organizerName}
        </p>
        <p className="mt-4 whitespace-pre-line text-slate-800">{event.description}</p>
      </div>

      <section className="space-y-3">
        <h2 className="text-lg font-semibold">Lotes</h2>
        {batches.length === 0 && <EmptyState>Este evento ainda não tem lotes.</EmptyState>}
        {batches.map((batch) => (
          <Card key={batch.id} className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <p className="font-medium">{batch.name}</p>
              <p className="text-sm text-slate-600">
                Venda de {formatDateTime(batch.saleStart)} a {formatDateTime(batch.saleEnd)}
              </p>
            </div>
            <div className="sm:text-right">
              <p className="font-semibold">{formatMoney(batch.price)}</p>
              <p className="text-sm text-slate-600">
                {batch.totAvailable} de {batch.totQuantity} vagas
              </p>
              {batchSituation(batch)}
            </div>
          </Card>
        ))}
      </section>

      {feedback && <Alert tone={feedback.tone}>{feedback.text}</Alert>}

      {!user && event.status === 'PUBLISHED' && (
        <p className="text-sm text-slate-600">
          <Link to="/login" className="font-medium text-indigo-700 hover:underline">Entre</Link> como participante para se inscrever.
        </p>
      )}
      {isParticipant &&
        (registered ? (
          <Alert tone="success">
            Você está inscrito neste evento. Veja em <Link to="/me/registrations" className="underline">Minhas inscrições</Link>.
          </Alert>
        ) : (
          <Button onClick={() => void register()} loading={registering} disabled={!canRegister}>
            {canRegister ? 'Inscrever-se' : 'Inscrições indisponíveis'}
          </Button>
        ))}
    </div>
  );
}
