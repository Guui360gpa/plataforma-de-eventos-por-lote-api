import { Route, Routes } from 'react-router-dom';
import { Layout } from './components/Layout';
import { ProtectedRoute } from './components/ProtectedRoute';
import { EmptyState } from './components/ui';
import { AdminUsersPage } from './pages/admin/AdminUsersPage';
import { EventDetailPage } from './pages/EventDetailPage';
import { EventListPage } from './pages/EventListPage';
import { LoginPage } from './pages/LoginPage';
import { MyRegistrationsPage } from './pages/MyRegistrationsPage';
import { EditEventPage, NewEventPage } from './pages/organizer/EventEditorPage';
import { OrganizerEventsPage } from './pages/organizer/OrganizerEventsPage';
import { RegisterPage } from './pages/RegisterPage';

export default function App() {
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route index element={<EventListPage />} />
        <Route path="login" element={<LoginPage />} />
        <Route path="register" element={<RegisterPage />} />
        <Route path="events/:id" element={<EventDetailPage />} />

        <Route element={<ProtectedRoute roles={['PARTICIPANT']} />}>
          <Route path="me/registrations" element={<MyRegistrationsPage />} />
        </Route>
        <Route element={<ProtectedRoute roles={['ORGANIZER']} />}>
          <Route path="organizer" element={<OrganizerEventsPage />} />
          <Route path="organizer/events/new" element={<NewEventPage />} />
          <Route path="organizer/events/:id" element={<EditEventPage />} />
        </Route>
        <Route element={<ProtectedRoute roles={['ADMIN']} />}>
          <Route path="admin" element={<AdminUsersPage />} />
        </Route>

        <Route path="*" element={<EmptyState>Página não encontrada.</EmptyState>} />
      </Route>
    </Routes>
  );
}
