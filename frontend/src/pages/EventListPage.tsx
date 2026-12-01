import { Link } from 'react-router-dom';
import { eventsApi } from '../api/endpoints';
import { formatDateTime } from '../components/format';
import { Alert, Card, EmptyState, Loading, PageHeader } from '../components/ui';
import { useAsync } from '../components/useAsync';

export function EventListPage() {
  const { data: events, loading, error } = useAsync(eventsApi.listPublished);

  return (
    <>
      <PageHeader title="Eventos" />
      {loading && <Loading />}
      {error && <Alert>{error}</Alert>}
      {events && events.length === 0 && <EmptyState>Nenhum evento publicado no momento.</EmptyState>}
      <div className="grid gap-4 sm:grid-cols-2">
        {events?.map((event) => (
          <Link key={event.id} to={`/events/${event.id}`} className="block">
            <Card className="h-full transition hover:border-indigo-300 hover:shadow">
              <h2 className="font-semibold">{event.title}</h2>
              <p className="mt-1 text-sm text-slate-600">{formatDateTime(event.startDate)} · {event.local}</p>
              <p className="mt-2 line-clamp-2 text-sm text-slate-700">{event.description}</p>
            </Card>
          </Link>
        ))}
      </div>
    </>
  );
}
