import { useState, type FormEvent } from 'react';
import { errorMessage } from '../../api/client';
import type { EventRequest, EventResponse } from '../../api/types';
import { toInputDateTime } from '../../components/format';
import { Alert, Button, Field, TextArea } from '../../components/ui';

interface Props {
  event?: EventResponse;
  onSubmit: (body: EventRequest) => Promise<void>;
}

export function EventForm({ event, onSubmit }: Props) {
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);
  const readOnly = event?.status === 'CANCELED';

  async function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const form = new FormData(e.currentTarget);
    setSaving(true);
    setError(null);
    try {
      await onSubmit({
        title: String(form.get('title')),
        description: String(form.get('description')),
        local: String(form.get('local')),
        dateStart: String(form.get('dateStart')),
        dateEnd: String(form.get('dateEnd')),
      });
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setSaving(false);
    }
  }

  return (
    <form onSubmit={submit} className="space-y-4">
      {error && <Alert>{error}</Alert>}
      <fieldset disabled={readOnly} className="space-y-4">
        <Field label="Título" name="title" required maxLength={150} defaultValue={event?.title} />
        <TextArea label="Descrição" name="description" required maxLength={255} defaultValue={event?.description} />
        <Field label="Local" name="local" required maxLength={150} defaultValue={event?.local} />
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Início" name="dateStart" type="datetime-local" required defaultValue={event && toInputDateTime(event.startDate)} />
          <Field label="Fim" name="dateEnd" type="datetime-local" required defaultValue={event && toInputDateTime(event.endDate)} />
        </div>
        {!readOnly && (
          <Button type="submit" loading={saving}>
            {event ? 'Salvar alterações' : 'Criar evento'}
          </Button>
        )}
      </fieldset>
    </form>
  );
}
