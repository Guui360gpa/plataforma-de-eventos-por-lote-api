import { useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { errorMessage } from '../../api/client';
import { eventsApi } from '../../api/endpoints';
import { StatusBadge } from '../../components/StatusBadge';
import { Alert, Button, Card, Loading, PageHeader } from '../../components/ui';
import { useAsync } from '../../components/useAsync';
import { BatchManager } from './BatchManager';
import { EventForm } from './EventForm';

export function NewEventPage() {
  const navigate = useNavigate();
  return (
    <>
      <PageHeader title="Novo evento" />
      <Card>
        <EventForm
          onSubmit={async (body) => {
            const created = await eventsApi.create(body);
            navigate(`/organizer/events/${created.id}`, { replace: true });
          }}
        />
      </Card>
    </>
  );
}

export function EditEventPage() {
  const eventId = Number(useParams().id);
  const { data: event, loading, error, reload } = useAsync(() => eventsApi.get(eventId), [eventId]);
  const [actionError, setActionError] = useState<string | null>(null);
  const [saved, setSaved] = useState(false);
  const [busy, setBusy] = useState(false);

  if (loading && !event) return <Loading />;
  if (error || !event) return <Alert>{error}</Alert>;

  async function run(action: () => Promise<unknown>) {
    setBusy(true);
    setActionError(null);
    setSaved(false);
    try {
      await action();
      await reload();
    } catch (e) {
      setActionError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="space-y-6">
      <PageHeader
        title={event.title}
        action={
          <div className="flex flex-wrap items-center gap-2">
            <StatusBadge status={event.status} />
            {event.status === 'DRAFT' && (
              <Button loading={busy} onClick={() => void run(() => eventsApi.publish(eventId))}>
                Publicar
              </Button>
            )}
            {event.status !== 'CANCELED' && (
              <Button
                variant="danger"
                loading={busy}
                onClick={() => {
                  if (confirm('Cancelar o evento? Todas as inscrições confirmadas serão canceladas.')) {
                    void run(() => eventsApi.cancel(eventId));
                  }
                }}
              >
                Cancelar evento
              </Button>
            )}
          </div>
        }
      />
      {actionError && <Alert>{actionError}</Alert>}
      {saved && <Alert tone="success">Alterações salvas.</Alert>}
      <Card>
        <EventForm
          key={`${event.id}-${event.status}`}
          event={event}
          onSubmit={async (body) => {
            await eventsApi.update(eventId, body);
            await reload();
            setSaved(true);
          }}
        />
      </Card>
      <BatchManager eventId={eventId} editable={event.status !== 'CANCELED'} />
    </div>
  );
}
