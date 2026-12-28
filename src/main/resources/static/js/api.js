// Cliente de API. El servidor es la autoridad: aquí solo se arma la petición y se normaliza el error.
const CLAVE = 'physiocare.sesion';

export const sesion = {
  get() {
    try { return JSON.parse(sessionStorage.getItem(CLAVE)); } catch { return null; }
  },
  set(datos) { sessionStorage.setItem(CLAVE, JSON.stringify(datos)); },
  clear() { sessionStorage.removeItem(CLAVE); },
};

// Forma del error del backend: {timestamp, status, error, mensaje, errores}
export class ApiError extends Error {
  constructor(status, cuerpo) {
    super(cuerpo?.mensaje || 'Ocurrió un error inesperado.');
    this.status = status;
    this.errores = cuerpo?.errores || {};
  }
}

export async function api(ruta, { method = 'GET', body, params, auth = true } = {}) {
  const url = new URL(ruta, location.origin);
  if (params) {
    for (const [k, v] of Object.entries(params)) {
      if (v !== undefined && v !== null && v !== '') url.searchParams.set(k, v);
    }
  }

  const headers = {};
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  const s = sesion.get();
  if (auth && s?.token) headers.Authorization = `Bearer ${s.token}`;

  let res;
  try {
    res = await fetch(url, {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });
  } catch {
    throw new ApiError(0, { mensaje: 'No hay conexión con el servidor.' });
  }

  if (res.status === 204) return null;
  const datos = await res.json().catch(() => null);

  if (!res.ok) {
    // Sesión vencida en una ruta protegida: volver al login.
    if (res.status === 401 && auth) {
      sesion.clear();
      location.hash = '#/login';
    }
    throw new ApiError(res.status, datos);
  }
  return datos;
}
