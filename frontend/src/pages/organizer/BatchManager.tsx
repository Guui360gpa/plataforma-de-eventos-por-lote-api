import { useState, type FormEvent } from 'react';
import { errorMessage } from '../../api/client';
import { batchesApi } from '../../api/endpoints';
import type { BatchResponse } from '../../api/types';
import { formatDateTime, formatMoney, toInputDateTime } from '../../components/format';
import { Alert, Button, Card, EmptyState, Field, Loading } from '../../components/ui';
import { useAsync } from '../../components/useAsync';

/** Lista os lotes do evento e permite criar, editar e remover. */
export function BatchManager({ eventId, editable }: { eventId: number; editable: boolean }) {
  const { data: batches, loading, error, reload } = useAsync(() => batchesApi.list(eventId), [eventId]);
  const [editing, setEditing] = useState<BatchResponse | 'new' | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);

  async function remove(batch: BatchResponse) {
    if (!confirm(`Remover o ${batch.name}?`)) return;
    setActionError(null);
    try {
      await batchesApi.remove(eventId, batch.id);
      await reload();
    } catch (e) {
      setActionError(errorMessage(e));
    }
  }

  return (
    <section className="space-y-3">
      <div className="flex items-center justify-between">
        <h2 className="text-lg font-semibold">Lotes</h2>
        {editable && editing === null && (
          <Button variant="secondary" onClick={() => setEditing('new')}>
            Novo lote
          </Button>
        )}
      </div>
      {loading && <Loading />}
      {(error || actionError) && <Alert>{error ?? actionError}</Alert>}
      {editing !== null && (
        <BatchForm
          eventId={eventId}
          batch={editing === 'new' ? undefined : editing}
          nextOrder={(batches?.length ?? 0) + 1}
          onDone={async () => {
            setEditing(null);
            await reload();
          }}
          onCancel={() => setEditing(null)}
        />
      )}
      {batches && batches.length === 0 && editing === null && <EmptyState>Nenhum lote cadastrado.</EmptyState>}
      {batches?.map((batch) => (
        <Card key={batch.id} className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <p className="font-medium">
              {batch.batchOrder}º · {batch.name} · {formatMoney(batch.price)}
            </p>
            <p className="text-sm text-slate-600">
              {batch.totAvailable} de {batch.totQuantity} vagas · venda de {formatDateTime(batch.saleStart)} a{' '}
              {formatDateTime(batch.saleEnd)}
            </p>
          </div>
          {editable && (
            <div className="flex gap-2">
              <Button variant="secondary" onClick={() => setEditing(batch)}>
                Editar
              </Button>
              <Button variant="danger" onClick={() => void remove(batch)}>
                Remover
              </Button>
            </div>
          )}
        </Card>
      ))}
    </section>
  );
}

interface FormProps {
  eventId: number;
  batch?: BatchResponse;
  nextOrder: number;
  onDone: () => Promise<void>;
  onCancel: () => void;
}

function BatchForm({ eventId, batch, nextOrder, onDone, onCancel }: FormProps) {
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  async function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const form = new FormData(e.currentTarget);
    const body = {
      name: String(form.get('name')),
      price: Number(form.get('price')),
      totQuantity: Number(form.get('totQuantity')),
      batchOrder: Number(form.get('batchOrder')),
      saleStart: String(form.get('saleStart')),
      saleEnd: String(form.get('saleEnd')),
    };
    setSaving(true);
    setError(null);
    try {
      if (batch) await batchesApi.update(eventId, batch.id, body);
      else await batchesApi.create(eventId, body);
      await onDone();
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setSaving(false);
    }
  }

  return (
    <Card>
      <form onSubmit={submit} className="space-y-4">
        <h3 className="font-medium">{batch ? `Editar ${batch.name}` : 'Novo lote'}</h3>
        {error && <Alert>{error}</Alert>}
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Nome" name="name" required maxLength={100} defaultValue={batch?.name} />
          <Field label="Ordem" name="batchOrder" type="number" min={1} required defaultValue={batch?.batchOrder ?? nextOrder} />
          <Field label="Preço (R$)" name="price" type="number" min={0} step="0.01" required defaultValue={batch?.price} />
          <Field label="Quantidade" name="totQuantity" type="number" min={1} required defaultValue={batch?.totQuantity} />
          <Field label="Início da venda" name="saleStart" type="datetime-local" required defaultValue={batch && toInputDateTime(batch.saleStart)} />
          <Field label="Fim da venda" name="saleEnd" type="datetime-local" required defaultValue={batch && toInputDateTime(batch.saleEnd)} />
        </div>
        <div className="flex gap-2">
          <Button type="submit" loading={saving}>
            Salvar lote
          </Button>
          <Button type="button" variant="secondary" onClick={onCancel}>
            Cancelar
          </Button>
        </div>
      </form>
    </Card>
  );
}
