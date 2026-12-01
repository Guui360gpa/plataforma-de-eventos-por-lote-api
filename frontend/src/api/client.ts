import axios, { AxiosError, type InternalAxiosRequestConfig } from 'axios';
import { tokens } from './tokens';
import type { ApiError, TokenResponse } from './types';

const baseURL = import.meta.env.VITE_API_URL ?? 'http://localhost:8080';

export const api = axios.create({ baseURL });

/** Chamado quando a sessão não pode ser renovada (o AuthContext desloga o usuário). */
let onSessionExpired: () => void = () => {};
export function setSessionExpiredHandler(handler: () => void) {
  onSessionExpired = handler;
}

api.interceptors.request.use((config) => {
  const access = tokens.access();
  if (access) config.headers.Authorization = `Bearer ${access}`;
  return config;
});

// Uma única renovação em andamento por vez: requisições que recebem 401 juntas esperam a mesma.
let refreshing: Promise<string> | null = null;

function refreshAccessToken(): Promise<string> {
  const refreshToken = tokens.refresh();
  if (!refreshToken) return Promise.reject(new Error('sem refresh token'));
  refreshing ??= axios
    .post<TokenResponse>(`${baseURL}/auth/refresh`, { refreshToken })
    .then(({ data }) => {
      tokens.save(data);
      return data.accessToken;
    })
    .finally(() => {
      refreshing = null;
    });
  return refreshing;
}

type RetriableConfig = InternalAxiosRequestConfig & { _retry?: boolean };

api.interceptors.response.use(
  (response) => response,
  async (error: AxiosError) => {
    const original = error.config as RetriableConfig | undefined;
    const isAuthCall = original?.url?.startsWith('/auth/');
    if (error.response?.status !== 401 || !original || original._retry || isAuthCall) {
      throw error;
    }
    original._retry = true;
    try {
      const access = await refreshAccessToken();
      original.headers.Authorization = `Bearer ${access}`;
      return api(original);
    } catch {
      tokens.clear();
      onSessionExpired();
      throw error;
    }
  },
);

/** Mensagem para o usuário a partir do ApiError do backend. */
export function errorMessage(error: unknown): string {
  if (axios.isAxiosError<ApiError>(error)) {
    if (!error.response) return 'Não foi possível conectar ao servidor.';
    return error.response.data?.message || `Erro ${error.response.status}.`;
  }
  return 'Erro inesperado.';
}
