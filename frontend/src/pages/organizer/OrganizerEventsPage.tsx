import { Link } from 'react-router-dom';
import { eventsApi } from '../../api/endpoints';
import { formatDateTime } from '../../components/format';
import { StatusBadge } from '../../components/StatusBadge';
import { Alert, Card, EmptyState, Loading, PageHeader } from '../../components/ui';
import { useAsync } from '../../components/useAsync';

export function OrganizerEventsPage() {
  const { data: events, loading, error } = useAsync(eventsApi.listMine);

  return (
    <>
      <PageHeader
        title="Meus eventos"
        action={
          <Link to="/organizer/events/new" className="inline-flex min-h-11 items-center rounded-md bg-indigo-600 px-4 text-sm font-medium text-white hover:bg-indigo-700">
            Novo evento
          </Link>
        }
      />
      {loading && <Loading />}
      {error && <Alert>{error}</Alert>}
      {events && events.length === 0 && <EmptyState>Você ainda não criou eventos.</EmptyState>}
      <div className="space-y-3">
        {events?.map((event) => (
          <Link key={event.id} to={`/organizer/events/${event.id}`} className="block">
            <Card className="flex flex-wrap items-center justify-between gap-2 hover:border-indigo-300">
              <div>
                <p className="font-medium">{event.title}</p>
                <p className="text-sm text-slate-600">{formatDateTime(event.startDate)} · {event.local}</p>
              </div>
              <StatusBadge status={event.status} />
            </Card>
          </Link>
        ))}
      </div>
    </>
  );
}
