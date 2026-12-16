import { FormEvent, useEffect, useMemo, useState } from 'react';

type CurrentUser = { authenticated: boolean; username?: string; roles?: string[] };
type CsrfData = { headerName: string; token: string };
type Equipment = { id: string; name: string; type: string; description: string; active: boolean; operationalStatus: 'ACTIVE' | 'OUT_OF_SERVICE' };
type Reservation = { id: string; unitId: string; requesterId: string; start: string; end: string; reason: string;
  status: 'PENDING' | 'APPROVED' | 'REJECTED' | 'CANCELLED' | 'DELIVERED' | 'RETURNED';
  approvedAt?: string; rejectedAt?: string; cancelledAt?: string; deliveredAt?: string; returnedAt?: string };
type HistoryEntry = { event: string; occurredAt: string; actorId?: string };
type UnitDraft = { id?: string; name: string; type: string; description: string; operationalStatus: 'ACTIVE' | 'OUT_OF_SERVICE' };

async function getCsrf(): Promise<CsrfData> {
  const response = await fetch('/api/csrf', { credentials: 'include' });
  if (!response.ok) throw new Error('No fue posible obtener el token de seguridad.');
  return response.json();
}

export default function App() {
  const [user, setUser] = useState<CurrentUser | null>(null);
  const [equipment, setEquipment] = useState<Equipment[]>([]);
  const [reservations, setReservations] = useState<Reservation[]>([]);
  const [username, setUsername] = useState('solicitante.demo');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);
  const [page, setPage] = useState<'catalog' | 'requests'>('catalog');
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [unitFilter, setUnitFilter] = useState('');
  const [requesterFilter, setRequesterFilter] = useState('');
  const [fromFilter, setFromFilter] = useState('');
  const [toFilter, setToFilter] = useState('');
  const [selected, setSelected] = useState<Equipment | null>(null);
  const [start, setStart] = useState('');
  const [end, setEnd] = useState('');
  const [reason, setReason] = useState('');
  const [availability, setAvailability] = useState<boolean | null>(null);
  const [busy, setBusy] = useState(false);
  const [history, setHistory] = useState<{ id: string; entries: HistoryEntry[] } | null>(null);
  const [unitDraft, setUnitDraft] = useState<UnitDraft | null>(null);

  const isLab = user?.roles?.includes('ROLE_LABORATORISTA') ?? false;
  const activeUnits = equipment.filter((item) => item.active && item.operationalStatus === 'ACTIVE');
  const visibleReservations = useMemo(() => reservations.filter((request) => {
    const unit = equipment.find((item) => item.id === request.unitId);
    const query = search.trim().toLowerCase();
    return (!query || `${unit?.name ?? ''} ${unit?.type ?? ''} ${request.unitId} ${request.id}`.toLowerCase().includes(query))
      && (!statusFilter || request.status === statusFilter);
  }), [equipment, reservations, search, statusFilter]);

  async function refreshCatalog() {
    const response = await fetch('/api/equipment', { credentials: 'include' });
    if (!response.ok) throw new Error('No se pudo cargar el catálogo.');
    setEquipment(await response.json());
  }
  async function refreshReservations() {
    const params = new URLSearchParams();
    if (statusFilter) params.set('status', statusFilter);
    if (unitFilter) params.set('unitId', unitFilter);
    if (isLab && requesterFilter) params.set('requesterId', requesterFilter);
    if (fromFilter) params.set('from', new Date(fromFilter).toISOString());
    if (toFilter) params.set('to', new Date(toFilter).toISOString());
    const query = params.size ? `?${params}` : '';
    const response = await fetch(`/api/reservations${query}`, { credentials: 'include' });
    if (!response.ok) throw new Error(response.status === 403 ? 'Tu perfil no puede consultar estas solicitudes.' : 'No se pudieron cargar las solicitudes.');
    setReservations(await response.json());
  }
  async function refreshUser() {
    const response = await fetch('/api/me', { credentials: 'include' });
    const current = (await response.json()) as CurrentUser;
    setUser(current);
    if (current.authenticated) {
      const catalogResponse = await fetch('/api/equipment', { credentials: 'include' });
      if (catalogResponse.ok) setEquipment(await catalogResponse.json());
      const requestResponse = await fetch('/api/reservations', { credentials: 'include' });
      if (requestResponse.ok) setReservations(await requestResponse.json());
    }
  }

  useEffect(() => {
    refreshUser().catch(() => setError('No se pudo conectar con el servidor. Verifica que el backend y PostgreSQL estén activos.'))
      .finally(() => setLoading(false));
  }, []);

  async function login(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); setError('');
    try {
      const csrf = await getCsrf();
      const response = await fetch('/login', { method: 'POST', credentials: 'include',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded', [csrf.headerName]: csrf.token },
        body: new URLSearchParams({ username, password }) });
      if (!response.ok) throw new Error('Usuario o contraseña incorrectos.');
      setPassword(''); await getCsrf(); await refreshUser();
    } catch (cause) { setError(cause instanceof Error ? cause.message : 'No fue posible iniciar sesión.'); }
  }
  async function logout() {
    setError('');
    try {
      const csrf = await getCsrf();
      const response = await fetch('/logout', { method: 'POST', credentials: 'include', headers: { [csrf.headerName]: csrf.token } });
      if (!response.ok) throw new Error('No fue posible cerrar la sesión.');
      await getCsrf(); setUser({ authenticated: false }); setEquipment([]); setReservations([]);
    } catch (cause) { setError(cause instanceof Error ? cause.message : 'No fue posible cerrar la sesión.'); }
  }
  function openRequest(item: Equipment) {
    setSelected(item); setAvailability(null); setError(''); setReason(''); setStart(''); setEnd('');
  }
  async function checkAvailability() {
    if (!selected || !start || !end) return;
    setBusy(true); setError(''); setAvailability(null);
    try {
      const params = new URLSearchParams({ start: new Date(start).toISOString(), end: new Date(end).toISOString() });
      const response = await fetch(`/api/equipment/${selected.id}/availability?${params}`, { credentials: 'include' });
      if (!response.ok) throw new Error('No se pudo consultar la disponibilidad.');
      setAvailability((await response.json()).available);
    } catch (cause) { setError(cause instanceof Error ? cause.message : 'No se pudo revisar el periodo.'); }
    finally { setBusy(false); }
  }
  async function submitReservation(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); if (!selected || !start || !end) return;
    setBusy(true); setError('');
    try {
      const csrf = await getCsrf();
      const response = await fetch('/api/reservations', { method: 'POST', credentials: 'include',
        headers: { 'Content-Type': 'application/json', [csrf.headerName]: csrf.token },
        body: JSON.stringify({ unitId: selected.id, start: new Date(start).toISOString(), end: new Date(end).toISOString(), reason }) });
      if (!response.ok) throw new Error(await responseError(response));
      setSelected(null); await refreshReservations(); setPage('requests');
    } catch (cause) { setError(cause instanceof Error ? cause.message : 'No se pudo crear la solicitud.'); }
    finally { setBusy(false); }
  }
  async function actOnReservation(id: string, action: string) {
    setBusy(true); setError('');
    try {
      const csrf = await getCsrf();
      const response = await fetch(`/api/reservations/${id}/${action}`, { method: 'POST', credentials: 'include', headers: { [csrf.headerName]: csrf.token } });
      if (!response.ok) throw new Error(await responseError(response));
      await getCsrf(); await refreshReservations();
    } catch (cause) { setError(cause instanceof Error ? cause.message : 'No se pudo actualizar la solicitud.'); }
    finally { setBusy(false); }
  }
  async function viewHistory(id: string) {
    setError('');
    try {
      const response = await fetch(`/api/reservations/${id}/history`, { credentials: 'include' });
      if (!response.ok) throw new Error(await responseError(response));
      setHistory({ id, entries: await response.json() });
    } catch (cause) { setError(cause instanceof Error ? cause.message : 'No se pudo cargar el historial.'); }
  }
  function editUnit(item?: Equipment) {
    setError('');
    setUnitDraft(item ? { id: item.id, name: item.name, type: item.type, description: item.description,
      operationalStatus: item.operationalStatus } : { name: '', type: '', description: '', operationalStatus: 'ACTIVE' });
  }
  async function saveUnit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); if (!unitDraft) return;
    setBusy(true); setError('');
    try {
      const csrf = await getCsrf();
      const isEdit = Boolean(unitDraft.id);
      const response = await fetch(isEdit ? `/api/equipment/${unitDraft.id}` : '/api/equipment', {
        method: isEdit ? 'PUT' : 'POST', credentials: 'include',
        headers: { 'Content-Type': 'application/json', [csrf.headerName]: csrf.token },
        body: JSON.stringify({ name: unitDraft.name, type: unitDraft.type, description: unitDraft.description,
          operationalStatus: unitDraft.operationalStatus }),
      });
      if (!response.ok) throw new Error(await responseError(response));
      setUnitDraft(null); await refreshCatalog();
    } catch (cause) { setError(cause instanceof Error ? cause.message : 'No se pudo guardar la unidad.'); }
    finally { setBusy(false); }
  }
  async function deactivateUnit(id: string) {
    if (!window.confirm('¿Desactivar esta unidad? Se conservará en el catálogo y en su historial.')) return;
    setBusy(true); setError('');
    try {
      const csrf = await getCsrf();
      const response = await fetch(`/api/equipment/${id}`, { method: 'DELETE', credentials: 'include', headers: { [csrf.headerName]: csrf.token } });
      if (!response.ok) throw new Error(await responseError(response));
      await getCsrf(); await refreshCatalog();
    } catch (cause) { setError(cause instanceof Error ? cause.message : 'No se pudo desactivar la unidad.'); }
    finally { setBusy(false); }
  }

  if (loading) return <div className="loading-screen">Preparando el espacio de laboratorio…</div>;
  if (!user?.authenticated) return <LoginPage username={username} setUsername={setUsername} password={password}
    setPassword={setPassword} onSubmit={login} error={error} />;

  return <div className="app-shell">
    <aside className="sidebar">
      <div className="brand"><span className="brand-mark">U</span><span>Lab<span className="brand-light">Share</span></span></div>
      <div className="workspace-label">ESPACIO DE TRABAJO</div>
      <nav aria-label="Navegación principal">
        <button className={`nav-item ${page === 'catalog' ? 'selected' : ''}`} onClick={() => setPage('catalog')}><span>▦</span> Catálogo</button>
        <button className={`nav-item ${page === 'requests' ? 'selected' : ''}`} onClick={() => { setPage('requests'); refreshReservations().catch((e) => setError(e.message)); }}><span>◷</span> {isLab ? 'Solicitudes' : 'Mis solicitudes'}</button>
      </nav>
      <div className="sidebar-bottom"><span className="avatar">{isLab ? 'LB' : 'SD'}</span><span><strong>{user.username}</strong><small>{isLab ? 'Laboratorista' : 'Solicitante'}</small></span></div>
    </aside>

    <main className="main-content">
      <header className="topbar"><span>Laboratorio universitario <span className="crumb">/</span> {page === 'catalog' ? 'Catálogo' : isLab ? 'Solicitudes' : 'Mis solicitudes'}</span>
        <button className="help-button" type="button" onClick={logout}>Cerrar sesión</button></header>
      {error && <div className="inline-error global-error" role="alert">{error}<button onClick={() => setError('')} aria-label="Cerrar aviso">×</button></div>}

      {page === 'catalog' ? <>
        <section className="welcome"><div><div className="eyebrow">CATÁLOGO UNIVERSITARIO</div><h1>Encuentra tu próximo equipo.</h1><p>Consulta las unidades del laboratorio y organiza tus prácticas.</p></div>
          <div className="welcome-art" aria-hidden="true"><div className="art-circle"><span>⌁</span></div><div className="art-base" /></div></section>
        <section className="stats" aria-label="Resumen del catálogo">
          <article className="stat-card"><span className="stat-icon blue">▦</span><div><strong>{equipment.length}</strong><span>Unidades en catálogo</span></div></article>
          <article className="stat-card"><span className="stat-icon green">✓</span><div><strong>{activeUnits.length}</strong><span>Activas y operativas</span></div></article>
          <article className="stat-card"><span className="stat-icon violet">◷</span><div><strong>{reservations.filter((r) => r.status === 'PENDING').length}</strong><span>{isLab ? 'Pendientes de revisión' : 'Mis pendientes'}</span></div></article>
        </section>
        <section className="catalog-section">
          <div className="section-heading"><div><h2>Catálogo de equipos</h2><p>Las unidades y su estado operativo actual.</p></div>{isLab && <button className="primary-small" type="button" onClick={() => editUnit()}>+ Agregar unidad</button>}</div>
          <div className="filters"><label className="search-box"><span>⌕</span><input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Buscar equipo por nombre o tipo…" /></label>
            <button className="outline-button" type="button" onClick={() => { setPage('requests'); refreshReservations(); }}>Ver solicitudes <span>→</span></button></div>
          <div className="equipment-grid">{equipment.filter((item) => `${item.name} ${item.type}`.toLowerCase().includes(search.toLowerCase())).map((item, index) => <article className="equipment-card" key={item.id}>
            <div className={`equipment-art card-color-${index % 3}`}><span>{['▣', '▱', '◉'][index % 3]}</span><small>{item.id.slice(0, 8)}</small></div>
            <div className="equipment-info"><div className="equipment-type">{item.type}</div><h3>{item.name}</h3><div className="equipment-footer"><span className={`status ${item.active && item.operationalStatus === 'ACTIVE' ? 'available' : 'borrowed'}`}><i />{item.active && item.operationalStatus === 'ACTIVE' ? 'Operativa' : 'Fuera de servicio'}</span>
              {isLab ? <div className="lab-unit-actions"><button type="button" onClick={() => editUnit(item)}>Editar</button><button type="button" disabled={!item.active || busy} onClick={() => deactivateUnit(item.id)}>Desactivar</button></div>
                : <button type="button" disabled={!item.active || item.operationalStatus !== 'ACTIVE'} onClick={() => openRequest(item)}>Solicitar <span>→</span></button>}</div></div>
          </article>)}</div>
          {equipment.length === 0 && <div className="empty-state">No hay unidades registradas todavía.</div>}
        </section>
      </> : <section className="requests-section">
        <div className="section-heading"><div><div className="eyebrow">SEGUIMIENTO</div><h2>{isLab ? 'Solicitudes del laboratorio' : 'Mis solicitudes'}</h2><p>{isLab ? 'Revisa, filtra y registra movimientos de los préstamos.' : 'Consulta el estado y el periodo de tus solicitudes.'}</p></div>
          <button className="outline-button" type="button" onClick={() => refreshReservations().catch((e) => setError(e.message))}>Actualizar <span>↻</span></button></div>
        <div className="request-filters">
          <label>Buscar<input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Unidad o código de solicitud" /></label>
          <label>Estado<select value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)}><option value="">Todos</option>{['PENDING','APPROVED','REJECTED','CANCELLED','DELIVERED','RETURNED'].map((state) => <option key={state} value={state}>{statusLabel(state)}</option>)}</select></label>
          <label>Unidad<select value={unitFilter} onChange={(event) => setUnitFilter(event.target.value)}><option value="">Todas las unidades</option>{equipment.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}</select></label>
          {isLab && <label>Solicitante (UUID)<input value={requesterFilter} onChange={(event) => setRequesterFilter(event.target.value)} placeholder="UUID sintético" /></label>}
          <label>Desde<input type="datetime-local" value={fromFilter} onChange={(event) => setFromFilter(event.target.value)} /></label>
          <label>Hasta<input type="datetime-local" value={toFilter} onChange={(event) => setToFilter(event.target.value)} /></label>
          <button className="filter-apply" type="button" onClick={() => refreshReservations().catch((e) => setError(e.message))}>Aplicar filtros</button>
        </div>
        <div className="request-list">{visibleReservations.map((request) => {
          const unit = equipment.find((item) => item.id === request.unitId);
          return <article className="request-card" key={request.id}><div className="request-main"><div className="request-tag">{unit?.type ?? request.unitId.slice(0, 8)}</div><h3>{unit?.name ?? 'Unidad de equipo'}</h3>
            <div className="request-period">{formatDate(request.start)} — {formatDate(request.end)}</div><div className="request-id">Solicitud {request.id.slice(0, 8)}{isLab && <span> · Solicitante {request.requesterId.slice(0, 8)}</span>}</div></div>
            <div className="request-controls"><span className={`pill pill-${request.status.toLowerCase()}`}>{statusLabel(request.status)}</span>
              <div className="action-row">{isLab && request.status === 'PENDING' && <><button disabled={busy} onClick={() => actOnReservation(request.id, 'approve')}>Aprobar</button><button className="quiet" disabled={busy} onClick={() => actOnReservation(request.id, 'reject')}>Rechazar</button></>}
                {isLab && request.status === 'APPROVED' && <button disabled={busy} onClick={() => actOnReservation(request.id, 'deliver')}>Registrar entrega</button>}
                {isLab && request.status === 'DELIVERED' && <button disabled={busy} onClick={() => actOnReservation(request.id, 'return')}>Registrar devolución</button>}
                {!isLab && ['PENDING','APPROVED'].includes(request.status) && <button className="quiet" disabled={busy} onClick={() => actOnReservation(request.id, 'cancel')}>Cancelar</button>}
                <button className="history-button" onClick={() => viewHistory(request.id)}>Historial</button></div>
            </div></article>;
        })}</div>
        {visibleReservations.length === 0 && <div className="empty-state">No hay solicitudes para mostrar con estos filtros.</div>}
      </section>}
    </main>

    {selected && <div className="modal-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget) setSelected(null); }}><section className="modal-card" role="dialog" aria-modal="true" aria-labelledby="reservation-title">
      <button className="modal-close" aria-label="Cerrar" onClick={() => setSelected(null)}>×</button><div className="eyebrow">NUEVA SOLICITUD</div><h2 id="reservation-title">{selected.name}</h2><p>Selecciona el periodo para comprobar disponibilidad y enviar tu solicitud.</p>
      <form onSubmit={submitReservation}><label>Inicio<input type="datetime-local" required value={start} onChange={(event) => { setStart(event.target.value); setAvailability(null); }} /></label>
        <label>Fin<input type="datetime-local" required value={end} min={start || undefined} onChange={(event) => { setEnd(event.target.value); setAvailability(null); }} /></label>
        <label>Motivo <span className="optional">(opcional)</span><textarea maxLength={2000} rows={3} value={reason} onChange={(event) => setReason(event.target.value)} placeholder="¿Para qué práctica necesitas el equipo?" /></label>
        {availability !== null && <div className={availability ? 'availability-ok' : 'availability-no'}>{availability ? '✓ Disponible para ese periodo.' : 'Ese periodo ya no está disponible.'}</div>}
        {error && <div className="inline-error" role="alert">{error}</div>}
        <button className="outline-button modal-check" type="button" disabled={busy || !start || !end} onClick={checkAvailability}>Consultar disponibilidad</button>
        <button className="primary-button" type="submit" disabled={busy}>{busy ? 'Enviando…' : 'Enviar solicitud'} <span>→</span></button>
      </form></section></div>}

    {history && <div className="modal-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget) setHistory(null); }}><section className="modal-card history-modal" role="dialog" aria-modal="true" aria-labelledby="history-title">
      <button className="modal-close" aria-label="Cerrar" onClick={() => setHistory(null)}>×</button><div className="eyebrow">AUDITORÍA</div><h2 id="history-title">Historial de solicitud</h2><p>Solicitud {history.id.slice(0, 8)}</p>
      <ol className="history-list">{history.entries.map((entry, index) => <li key={`${entry.event}-${index}`}><strong>{statusLabel(entry.event)}</strong><time>{formatDate(entry.occurredAt)}</time></li>)}</ol>
      {history.entries.length === 0 && <div className="empty-state">Aún no hay eventos.</div>}</section></div>}

    {unitDraft && <div className="modal-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget) setUnitDraft(null); }}><section className="modal-card" role="dialog" aria-modal="true" aria-labelledby="unit-title">
      <button className="modal-close" aria-label="Cerrar" onClick={() => setUnitDraft(null)}>×</button><div className="eyebrow">ADMINISTRACIÓN DEL CATÁLOGO</div><h2 id="unit-title">{unitDraft.id ? 'Editar unidad' : 'Agregar unidad'}</h2>
      <form onSubmit={saveUnit}><label>Nombre<input required maxLength={160} value={unitDraft.name} onChange={(event) => setUnitDraft({ ...unitDraft, name: event.target.value })} /></label>
        <label>Tipo<input required maxLength={100} value={unitDraft.type} onChange={(event) => setUnitDraft({ ...unitDraft, type: event.target.value })} /></label>
        <label>Descripción<textarea maxLength={2000} rows={3} value={unitDraft.description} onChange={(event) => setUnitDraft({ ...unitDraft, description: event.target.value })} /></label>
        <label>Estado operativo<select value={unitDraft.operationalStatus} onChange={(event) => setUnitDraft({ ...unitDraft, operationalStatus: event.target.value as UnitDraft['operationalStatus'] })}><option value="ACTIVE">Operativa</option><option value="OUT_OF_SERVICE">Fuera de servicio</option></select></label>
        {error && <div className="inline-error" role="alert">{error}</div>}<button className="primary-button" disabled={busy} type="submit">Guardar unidad</button></form>
    </section></div>}
  </div>;
}

function LoginPage(props: { username: string; setUsername: (value: string) => void; password: string;
  setPassword: (value: string) => void; onSubmit: (event: FormEvent<HTMLFormElement>) => void; error: string }) {
  return <main className="login-screen"><section className="login-card"><div className="brand login-brand"><span className="brand-mark">U</span><span>Lab<span className="brand-light">Share</span></span></div>
    <div className="eyebrow">LABORATORIO UNIVERSITARIO</div><h1>Inicia sesión</h1><p>Usa la cuenta sintética configurada para la demostración.</p>
    <form onSubmit={props.onSubmit}><label>Usuario<input autoComplete="username" value={props.username} onChange={(event) => props.setUsername(event.target.value)} required /></label>
      <label>Contraseña<input type="password" autoComplete="current-password" value={props.password} onChange={(event) => props.setPassword(event.target.value)} required /></label>
      {props.error && <div className="inline-error" role="alert">{props.error}</div>}<button className="primary-button" type="submit">Continuar <span>→</span></button></form>
    <div className="login-footnote">La sesión permanece en una cookie protegida; la aplicación no guarda la contraseña ni el token de sesión en el navegador.</div>
  </section></main>;
}

async function responseError(response: Response) {
  try { const body = await response.json(); return body.error ?? `Error ${response.status}.`; }
  catch { return `Error ${response.status}.`; }
}
function statusLabel(status: string) {
  return ({ PENDING: 'Pendiente', APPROVED: 'Aprobada', REJECTED: 'Rechazada', CANCELLED: 'Cancelada', DELIVERED: 'Entregada', RETURNED: 'Devuelta' } as Record<string, string>)[status] ?? status;
}
function formatDate(value: string) {
  return new Intl.DateTimeFormat('es', { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(value));
}
