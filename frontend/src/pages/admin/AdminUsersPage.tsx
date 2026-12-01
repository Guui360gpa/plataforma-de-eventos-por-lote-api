import { useState } from 'react';
import { errorMessage } from '../../api/client';
import { adminApi } from '../../api/endpoints';
import type { AdminUserResponse, Role } from '../../api/types';
import { Alert, Badge, Button, EmptyState, Loading, PageHeader } from '../../components/ui';
import { useAsync } from '../../components/useAsync';

const roleLabels: Record<Role, string> = { ADMIN: 'Admin', ORGANIZER: 'Organizador', PARTICIPANT: 'Participante' };

export function AdminUsersPage() {
  const { data: users, loading, error, reload } = useAsync(adminApi.listUsers);
  const [banning, setBanning] = useState<number | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);

  async function ban(user: AdminUserResponse) {
    if (!confirm(`Banir ${user.email}? A pessoa perde o acesso na hora.`)) return;
    setBanning(user.id);
    setActionError(null);
    try {
      await adminApi.ban(user.id);
      await reload();
    } catch (e) {
      setActionError(errorMessage(e));
    } finally {
      setBanning(null);
    }
  }

  return (
    <>
      <PageHeader title="Usuários" />
      {loading && <Loading />}
      {(error || actionError) && <Alert>{error ?? actionError}</Alert>}
      {users && users.length === 0 && <EmptyState>Nenhum usuário cadastrado.</EmptyState>}
      {users && users.length > 0 && (
        <div className="overflow-x-auto rounded-lg border border-slate-200 bg-white">
          <table className="w-full text-left text-sm">
            <thead className="bg-slate-50 text-slate-600">
              <tr>
                <th className="px-4 py-3 font-medium">Nome</th>
                <th className="px-4 py-3 font-medium">E-mail</th>
                <th className="px-4 py-3 font-medium">Papel</th>
                <th className="px-4 py-3 font-medium">Situação</th>
                <th className="px-4 py-3" />
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {users.map((user) => (
                <tr key={user.id}>
                  <td className="px-4 py-3">{user.name}</td>
                  <td className="px-4 py-3">{user.email}</td>
                  <td className="px-4 py-3">{roleLabels[user.role]}</td>
                  <td className="px-4 py-3">
                    {user.banned ? <Badge tone="red">Banido</Badge> : <Badge tone="green">Ativo</Badge>}
                  </td>
                  <td className="px-4 py-3 text-right">
                    {!user.banned && user.role !== 'ADMIN' && (
                      <Button variant="danger" loading={banning === user.id} onClick={() => void ban(user)}>
                        Banir
                      </Button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </>
  );
}
