import { useState } from 'react';
import { Link } from 'react-router-dom';
import { errorMessage } from '../api/client';
import { registrationsApi } from '../api/endpoints';
import { formatDateTime } from '../components/format';
import { StatusBadge } from '../components/StatusBadge';
import { Alert, Button, Card, EmptyState, Loading, PageHeader } from '../components/ui';
import { useAsync } from '../components/useAsync';

export function MyRegistrationsPage() {
  const { data: registrations, loading, error, reload } = useAsync(registrationsApi.listMine);
  const [canceling, setCanceling] = useState<number | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);

  async function cancel(id: number) {
    if (!confirm('Cancelar esta inscrição? A vaga volta para o lote.')) return;
    setCanceling(id);
    setActionError(null);
    try {
      await registrationsApi.cancel(id);
      await reload();
    } catch (e) {
      setActionError(errorMessage(e));
    } finally {
      setCanceling(null);
    }
  }

  return (
    <>
      <PageHeader title="Minhas inscrições" />
      {loading && <Loading />}
      {(error || actionError) && <Alert>{error ?? actionError}</Alert>}
      {registrations && registrations.length === 0 && (
        <EmptyState>
          Você ainda não tem inscrições. <Link to="/" className="text-indigo-700 underline">Ver eventos</Link>
        </EmptyState>
      )}
      <div className="space-y-3">
        {registrations?.map((registration) => (
          <Card key={registration.id} className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <Link to={`/events/${registration.eventId}`} className="font-medium hover:underline">
                {registration.eventTitle}
              </Link>
              <p className="text-sm text-slate-600">
                {formatDateTime(registration.eventStartDate)} · {registration.batchName}
              </p>
            </div>
            <div className="flex items-center gap-3">
              <StatusBadge status={registration.status} registration />
              {registration.status === 'CONFIRMED' && (
                <Button variant="danger" loading={canceling === registration.id} onClick={() => void cancel(registration.id)}>
                  Cancelar
                </Button>
              )}
            </div>
          </Card>
        ))}
      </div>
    </>
  );
}
